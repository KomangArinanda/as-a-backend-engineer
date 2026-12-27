# K6. Graceful shutdown: server dan executor [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Saat menerima `SIGTERM`, aplikasi punya dua hal yang harus diselesaikan: request yang sedang
  jalan, dan tugas di executor (jalan **dan** antre). Server web di versi referensi sudah
  graceful. Executor buatanmu **belum** menunggu antreannya.
- **Mekanisme:** Di executor pasang `setWaitForTasksToCompleteOnShutdown(true)` (antrean tidak dibuang) **dan**
  `setAwaitTerminationSeconds(n)` (aplikasi benar-benar menunggu). Butuh keduanya. Batas waktu
  habis berarti sisa tugas bisa hilang, dengan log `Timed out while waiting for executor`. Server:
  `server.shutdown` (bawaan `graceful`). Executor bawaan Boot diatur lewat
  `spring.task.execution.shutdown.*`. TODO(verify): properti itu. Spring juga memberi tugas yang
  jalan sedikit waktu saat stop (`spring.lifecycle.timeout-per-shutdown-phase`). Dengan beberapa
  thread, antrean bisa ikut terkuras. Itu kebetulan, bukan jaminan.
- **Fakta tambahan (dicoba):** 4 tugas 1 detik, 1 thread: hanya "tunggu" 0 selesai, hanya batas 1,
  keduanya 4. `SIGKILL` sebelum antrean habis memotong tugas tanpa log `Timed out`.
- **Analogi:** Restoran tutup: tidak terima tamu baru, tetapi pesanan yang sudah dicatat tetap dimasak sampai
  jam tertentu. Lewat jam itu, lampu dimatikan.
- **Contoh konkret:** Hands-on: enam tugas antre di satu thread, lalu `SIGTERM`.
- **Salah kaprah umum:** (1) "Graceful shutdown server sudah mencakup executor buatan sendiri." (2) "`SIGKILL` juga
  ditunggu." Tidak ada kode yang jalan. (3) Batas tunggu lebih panjang daripada batas platform
  (Compose, systemd, orchestrator), lalu proses tetap dibunuh. TODO(verify): batas bawaan tiap
  platform.
- **Pendalaman:** [S] Antrean di memori hilang saat crash; yang tidak boleh hilang disimpan di database (outbox,
  Track 7). [B] `@Scheduled` (6-05).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Executor satu thread, dua setelan shutdown terpasang, batas 20 detik. Tugas pertama
  memanggil API tanpa timeout dan menggantung; 10 tugas antre. Apa yang terjadi saat `SIGTERM`?
- **Pertanyaan varian:** Dua setelan terpasang, batas 20 detik, grace period platform 60 detik. Antrean 100
  tugas, tiap 0,5 detik, satu thread. Apa yang hilang, dan angka mana yang kamu ubah?
- **Kriteria tuntas:** Menunggu sampai batas habis, log `Timed out while waiting`, proses keluar; tugas
  menggantung dan 10 yang antre hilang. Beri timeout pada panggilannya; menaikkan batas saja tidak cukup.
  Varian: butuh sekitar 50 detik, dalam 20 detik kira-kira 40 selesai dan 60 hilang. Naikkan batas di atas 50
  tetapi di bawah 60 dengan ruang cadangan, atau tambah thread / pendekkan antrean.
- **Jawaban keliru yang lazim:** "Platform memberi 60 detik, jadi aman."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dari enam tugas, berapa selesai dengan bawaan, dan berapa dengan dua setelan tadi?
- **Perintah:**
  ```
  cd ~/labs/spring/6-02 && L=src/main/java/lab/idp/notif/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-02 tidak ada, ulangi Persiapan"
  cat > $L/K6.java <<'EOF'
  package lab.idp.notif.latihan;

  import org.springframework.beans.factory.annotation.Value;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
  import org.springframework.web.bind.annotation.*;

  @Configuration
  class K6Config {
      @Bean
      ThreadPoolTaskExecutor k6Executor(@Value("${k6.tunggu:false}") boolean tunggu,
                                        @Value("${k6.batas:0}") int batas) {
          ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
          e.setThreadNamePrefix("k6-");
          e.setWaitForTasksToCompleteOnShutdown(tunggu);
          e.setAwaitTerminationSeconds(batas);
          return e;
      }
  }

  @RestController
  class K6Controller {
      private final ThreadPoolTaskExecutor e;
      K6Controller(ThreadPoolTaskExecutor k6Executor) { e = k6Executor; }

      @GetMapping("/latihan/k6")
      String antre() {
          for (int i = 1; i <= 6; i++) {
              int n = i;
              e.execute(() -> {
                  try { Thread.sleep(1000); System.out.println(">> selesai " + n); }
                  catch (InterruptedException x) { System.out.println(">> putus " + n); }
              });
          }
          return "antre";
      }

      @GetMapping("/latihan/lambat")
      String lambat() throws InterruptedException {
          Thread.sleep(3000);
          return "tuntas";
      }
  }
  EOF
  coba() { nyala "$@" && api /latihan/k6 && mati; echo "selesai=$(grep -c '>> selesai' app.log) timeout=$(grep -c 'Timed out while waiting' app.log)"; }
  coba
  coba --k6.tunggu=true --k6.batas=30
  coba --k6.tunggu=true --k6.batas=2
  potong() { nyala "$@" || return; curl -s -m 10 -w ' status %{http_code}\n' localhost:$APP_PORT/latihan/lambat > lambat.txt & C=$!; sleep 1; mati; wait $C; cat lambat.txt; }
  potong
  potong --server.shutdown=immediate
  rm -r $L
  ```
- **Hasil diharapkan:** Bawaan: `selesai` kurang dari 6 (di satu mesin terukur 3; yang sedang jalan bisa sempat tuntas), `timeout=0`.
  Dengan `tunggu` dan 30: `selesai=6`. Dengan batas 2: `selesai` kurang dari 6 dan `timeout=1`.
  Request lambat: `tuntas status 200` secara bawaan, `status 000` dengan `immediate`.
- **Gerbang 2:** Minta mentee menjelaskan kenapa batas 2 detik tetap kehilangan tugas.
