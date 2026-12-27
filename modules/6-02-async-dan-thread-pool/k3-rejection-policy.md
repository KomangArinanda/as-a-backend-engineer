# K3. Rejection policy dan `CallerRunsPolicy` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Saat antrean dan max penuh, executor harus memutuskan. Bawaannya `AbortPolicy`: lempar
  exception. `CallerRunsPolicy`: thread **pemanggil** mengerjakan tugasnya sendiri. Ia melambat,
  jadi laju kiriman ikut turun (backpressure). `DiscardPolicy`: buang diam-diam.
- **Mekanisme:** Spring membungkus penolakan jadi `TaskRejectedException`. Dengan `CallerRunsPolicy`, pemanggil
  dari controller adalah thread request: response melambat selama tugas dikerjakan. Executor yang
  sudah shutdown membuang tugas itu **tanpa** menjalankan dan tanpa error.
- **Fakta tambahan (dicoba):** Handler dijalankan di dalam `execute()`, di thread pengirim.
  `DiscardOldestPolicy` membuang tugas tertua di antrean tanpa error. `TaskRejectedException` yang lolos
  dari controller menjadi `500`, padahal pekerjaan sebelumnya sudah tersimpan.
- **Analogi:** Loket penuh. `Abort`: "maaf, tutup". `CallerRuns`: "isi sendiri formulirnya di sini". Kamu jadi
  lama di loket, orang di belakangmu ikut tertahan. Itu memang tujuannya.
- **Contoh konkret:** Hands-on: satu thread, tanpa antrean, tugas kedua pasti ditolak.
- **Salah kaprah umum:** (1) "`CallerRunsPolicy` tidak pernah kehilangan tugas." Saat shutdown ia membuang. (2) "Ini
  gratis." Thread request yang habis membuat endpoint lain ikut macet. (3) Memasang `Discard`
  untuk hal yang harus sampai.
- **Pendalaman:** [S] Handler sendiri bisa mencatat log dan metrik lalu menolak. [B] Untuk pekerjaan yang tidak
  boleh hilang, antrean di memori bukan tempatnya (Track 7).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu membuat handler sendiri yang isinya hanya `log.warn("penuh")`. Saat executor
  penuh, apa yang dirasakan kode yang memanggil `execute()`, dan apa nasib tugasnya?
- **Pertanyaan varian:** Pengirim tugas adalah satu-satunya thread jadwal yang juga memeriksa pembayaran
  masuk tiap detik. Executornya `CallerRunsPolicy`, satu tugas bisa 30 detik. Apa akibatnya saat penuh?
- **Kriteria tuntas:** `execute()` kembali normal tanpa exception, tugas tidak pernah jalan; pemanggil tidak
  bisa menebus, hanya ada baris log. Kalau pemanggil harus tahu, handler melempar. Varian: thread jadwal
  mengerjakan tugas itu sendiri, jadi pemeriksaan pembayaran berhenti selama itu. Pakai `Abort` lalu
  tangani, atau pisahkan thread pengirimnya.
- **Jawaban keliru yang lazim:** "Kalau handler tidak melempar, tugasnya dicoba lagi."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk tiap kebijakan: tugas kedua jalan di mana, dan berapa lama submit-nya?
- **Perintah:**
  ```
  cd ~/labs/spring/6-02 && L=src/main/java/lab/idp/notif/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-02 tidak ada, ulangi Persiapan"
  cat > $L/K3Controller.java <<'EOF'
  package lab.idp.notif.latihan;

  import java.util.concurrent.CountDownLatch;
  import java.util.concurrent.ThreadPoolExecutor;
  import java.util.concurrent.atomic.AtomicReference;
  import org.springframework.core.task.TaskRejectedException;
  import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class K3Controller {
      @GetMapping("/latihan/k3")
      String k3(@RequestParam String kebijakan) {
          ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
          e.setMaxPoolSize(1);
          e.setQueueCapacity(0);
          e.setRejectedExecutionHandler(switch (kebijakan) {
              case "caller", "caller-mati" -> new ThreadPoolExecutor.CallerRunsPolicy();
              case "buang" -> new ThreadPoolExecutor.DiscardPolicy();
              default -> new ThreadPoolExecutor.AbortPolicy();
          });
          e.initialize();
          CountDownLatch tahan = new CountDownLatch(1);
          e.execute(() -> {
              try { tahan.await(); } catch (InterruptedException x) { Thread.currentThread().interrupt(); }
          });
          if (kebijakan.equals("caller-mati")) e.shutdown();
          AtomicReference<String> di = new AtomicReference<>("tidak jalan");
          long mulai = System.currentTimeMillis();
          try {
              e.execute(() -> {
                  di.set(Thread.currentThread().getName());
                  try { Thread.sleep(1000); } catch (InterruptedException x) { Thread.currentThread().interrupt(); }
              });
          } catch (TaskRejectedException x) {
              di.set("ditolak " + x.getClass().getSimpleName());
          }
          long ms = System.currentTimeMillis() - mulai;
          tahan.countDown();
          e.shutdown();
          return "tugas-2: " + di.get() + " (submit " + ms + " ms)";
      }
  }
  EOF
  nyala
  for k in abort caller buang caller-mati; do api "/latihan/k3?kebijakan=$k"; done
  mati; rm -r $L
  ```
- **Hasil diharapkan:** `abort`: `ditolak TaskRejectedException`, submit hampir nol. `caller`: nama thread request,
  submit kurang lebih 1000 ms. `buang`: `tidak jalan`, tanpa error. `caller-mati` (executor
  sudah shutdown, `CallerRunsPolicy`): `tidak jalan`, tanpa error.
- **Gerbang 2:** Minta mentee menyebut satu pekerjaan di aplikasinya yang cocok untuk tiap kebijakan.
