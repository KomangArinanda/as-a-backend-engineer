# K2. `ThreadPoolTaskExecutor`: core, max, queue [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Pool tumbuh dengan urutan yang sering ditebak salah: isi **core** dulu, lalu **antrean**, baru
  thread tambahan sampai **max**, lalu tolak. `max` tidak berguna selama antrean belum penuh.
- **Mekanisme:** Tugas baru datang. Kalau thread kurang dari core: buat thread. Kalau tidak: masukkan antrean.
  Antrean penuh dan thread kurang dari max: buat thread. Selain itu: rejection handler (K3).
  Lihat juga 2-04 (thread pool). Titik awal ukuran: konkurensi = laju tugas per detik dikali lama
  satu tugas dalam detik. 20 email per detik kali 0,5 detik = 10 thread. Lalu **ukur**.
- **Fakta tambahan (dicoba):** Thread tambahan langsung mengerjakan tugas yang memicunya, mendahului isi
  antrean. Pekerjaan berbeda di satu executor berbagi antrean FIFO: tugas cepat menunggu tugas berat.
- **Analogi:** Warung dengan dua kasir tetap. Pelanggan lebih banyak? Antre dulu. Kasir cadangan baru dipanggil
  setelah antrean penuh sampai pintu. Analogi berhenti di sini: manajer warung sungguhan tidak
  akan menunggu selama itu.
- **Contoh konkret:** Hands-on: core 2, max 4, queue 3, delapan tugas yang sengaja tidak selesai.
- **Salah kaprah umum:** (1) "Core 10, max 50, queue 1000 berarti bisa 50 paralel." Thread ke-11 baru dibuat setelah 1000
  tugas antre. (2) "Queue besar itu aman." Ia menyimpan memori dan menambah waktu tunggu.
  (3) Lupa bahwa default `queueCapacity` tanpa batas.
- **Pendalaman:** [S] Thread di atas core mati setelah menganggur (`keepAliveSeconds`). [B] Tugas menunggu I/O
  butuh lebih banyak thread daripada tugas CPU.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Core 4, max 12. 30 tugas panjang masuk hampir bersamaan. Kamu ingin 12 tugas jalan
  sekaligus dan tidak ada yang ditolak. Berapa `queueCapacity` yang memenuhi? Jelaskan.
- **Pertanyaan varian:** Core 4, max 16, antrean 50. Tugas datang terus 40 per detik, tiap tugas 0,2 detik.
  Apa yang terjadi pada jumlah thread dan antrean dari detik ke detik, dan apa yang kamu ubah?
- **Kriteria tuntas:** 18: paling banyak 30 - 12 = 18 supaya antrean penuh dan memicu 8 thread tambahan, dan
  paling sedikit 30 - 12 = 18 supaya tidak ada yang ditolak. Varian: 4 thread hanya 20 per detik, antrean
  naik kira-kira 20 per detik sampai penuh (kurang lebih 2,5 detik), baru pool tumbuh ke sekitar 8. Antrean
  tetap hampir penuh, jadi tiap tugas menunggu sekitar 1 detik lebih. Naikkan core ke 8 atau lebih.
- **Jawaban keliru yang lazim:** "Max 16, jadi langsung pakai 8 thread."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Isi tabel dulu: setelah tugas ke-1 sampai ke-8, berapa `pool` dan `antre`?
- **Perintah:**
  ```
  cd ~/labs/spring/6-02 && L=src/main/java/lab/idp/notif/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-02 tidak ada, ulangi Persiapan"
  cat > $L/K2Controller.java <<'EOF'
  package lab.idp.notif.latihan;

  import java.util.concurrent.CountDownLatch;
  import org.springframework.core.task.TaskRejectedException;
  import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class K2Controller {
      @GetMapping("/latihan/k2")
      String k2(@RequestParam int core, @RequestParam int max,
                @RequestParam int queue, @RequestParam int tugas) {
          ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
          e.setCorePoolSize(core);
          e.setMaxPoolSize(max);
          e.setQueueCapacity(queue);
          e.initialize();
          CountDownLatch tahan = new CountDownLatch(1);
          StringBuilder hasil = new StringBuilder();
          for (int i = 1; i <= tugas; i++) {
              try {
                  e.execute(() -> {
                      try { tahan.await(); } catch (InterruptedException x) { Thread.currentThread().interrupt(); }
                  });
                  hasil.append("tugas " + i + " pool=" + e.getPoolSize() + " antre=" + e.getQueueSize() + "\n");
              } catch (TaskRejectedException x) {
                  hasil.append("tugas " + i + " ditolak\n");
              }
          }
          tahan.countDown();
          e.shutdown();
          return hasil.toString();
      }
  }
  EOF
  nyala; api '/latihan/k2?core=2&max=4&queue=3&tugas=8'
  api '/latihan/k2?core=2&max=4&queue=1000&tugas=8'
  mati; rm -r $L
  ```
- **Hasil diharapkan:** Panggilan pertama: tugas 1-2 `pool=1`, `pool=2`; tugas 3-5 `pool=2` dengan `antre` 1, 2, 3;
  tugas 6-7 `pool=3`, `pool=4` dengan `antre=3`; tugas 8 `ditolak`. Panggilan kedua: `pool`
  berhenti di 2, `antre` naik sampai 6.
- **Gerbang 2:** Minta mentee menjelaskan kenapa tugas 6 membuat thread, sedangkan tugas 3 tidak.
