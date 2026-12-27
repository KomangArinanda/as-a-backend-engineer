# K5. Membawa `traceId` lewat `TaskDecorator` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** MDC menempel pada **thread**. Tugas async jalan di thread lain, jadi `traceId` hilang.
  `TaskDecorator` membungkus tugas: salin MDC di thread pemanggil, pasang di worker, lalu
  **kembalikan** keadaan lama.
- **Mekanisme:** `decorate()` dipanggil saat submit, di thread pemanggil: di situ kamu salin. `Runnable` hasilnya
  jalan di worker: pasang salinan, jalankan, di `finally` pulihkan MDC lama. Jangan sekadar
  `MDC.clear()`: dengan `CallerRunsPolicy`, worker-nya adalah thread request.
- **Fakta tambahan (dicoba):** Tugas dari thread tanpa MDC memberi salinan `null`. Kalau worker tidak
  dipulihkan, tugas itu mencetak `traceId` sisa tugas sebelumnya.
- **Analogi:** Stiker nomor antrean menempel di rompi petugas, bukan di berkasnya. Pindah petugas, tempel
  stiker yang sama, dan lepas lagi sesudahnya, kembalikan stiker lamanya.
- **Contoh konkret:** Hands-on: tiga dekorator, satu worker yang sibuk supaya tugas kedua jalan di pemanggil.
- **Salah kaprah umum:** (1) "MDC otomatis turun ke thread pool." Tidak. (2) Lupa membersihkan: `traceId` request lama
  menempel di log request lain. (3) Membaca MDC di dalam `Runnable` sebelum memasang salinan.
- **Pendalaman:** [S] Konteks lain (misalnya security context) punya masalah yang sama. [B] Micrometer Context
  Propagation. TODO(verify): cara pakainya pada versi referensi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu memanggil `MDC.getCopyOfContextMap()` di constructor dekorator, menyimpannya di
  field, lalu memasang field itu di tiap tugas. Apa yang muncul di log worker, dan kenapa?
- **Pertanyaan varian:** Dekoratormu sudah benar. Controller memanggil method async, lalu baru menulis
  `MDC.put("userId", ...)`. Worker belum mulai saat itu. Apakah log worker memuat `userId`?
- **Kriteria tuntas:** Isi saat aplikasi start (biasanya kosong) untuk semua tugas, karena constructor jalan
  sekali di thread lain; salinan harus diambil tiap `decorate()`. Varian: tidak, salinan sudah diambil saat
  tugas diserahkan. Tulis MDC sebelum memanggil.
- **Jawaban keliru yang lazim:** "Pakai `InheritableThreadLocal` saja." Thread pool dibuat sekali.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk `tanpa`, `hapus`, `pulihkan`: apa isi `traceId` di worker dan di pemanggil sesudahnya?
- **Perintah:**
  ```
  cd ~/labs/spring/6-02 && L=src/main/java/lab/idp/notif/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-02 tidak ada, ulangi Persiapan"
  cat > $L/K5Controller.java <<'EOF'
  package lab.idp.notif.latihan;

  import java.util.Map;
  import java.util.concurrent.CountDownLatch;
  import java.util.concurrent.ThreadPoolExecutor;
  import org.slf4j.MDC;
  import org.springframework.core.task.TaskDecorator;
  import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class K5Controller {
      @GetMapping("/latihan/k5")
      String k5(@RequestParam String dekorator) throws InterruptedException {
          ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
          e.setMaxPoolSize(1);
          e.setQueueCapacity(0);
          e.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
          if (!dekorator.equals("tanpa")) e.setTaskDecorator(salin(dekorator.equals("pulihkan")));
          e.initialize();
          CountDownLatch dicatat = new CountDownLatch(1), tahan = new CountDownLatch(1);
          String[] lihat = new String[2];
          e.execute(() -> {
              lihat[0] = MDC.get("traceId");
              dicatat.countDown();
              try { tahan.await(); } catch (InterruptedException x) { Thread.currentThread().interrupt(); }
          });
          dicatat.await();
          e.execute(() -> lihat[1] = MDC.get("traceId"));
          String sesudah = MDC.get("traceId");
          tahan.countDown();
          e.shutdown();
          return "worker=" + lihat[0] + " pemanggil-saat-tugas=" + lihat[1] + " pemanggil-sesudah=" + sesudah;
      }

      private TaskDecorator salin(boolean pulihkan) {
          return tugas -> {
              Map<String, String> asal = MDC.getCopyOfContextMap();
              return () -> {
                  Map<String, String> lama = MDC.getCopyOfContextMap();
                  MDC.setContextMap(asal);
                  try {
                      tugas.run();
                  } finally {
                      if (pulihkan) MDC.setContextMap(lama == null ? Map.of() : lama);
                      else MDC.clear();
                  }
              };
          };
      }
  }
  EOF
  nyala
  for d in tanpa hapus pulihkan; do api "/latihan/k5?dekorator=$d" -H 'X-Trace-Id: jejak1'; done
  mati; rm -r $L
  ```
- **Hasil diharapkan:** `tanpa`: `worker=null`, dua lainnya `jejak1`. `hapus`: `worker=jejak1`,
  `pemanggil-saat-tugas=jejak1`, `pemanggil-sesudah=null`. `pulihkan`: ketiganya `jejak1`.
- **Gerbang 2:** Minta mentee menunjuk baris yang jalan di thread pemanggil dan yang jalan di worker.
