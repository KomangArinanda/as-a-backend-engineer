# K4. Exception dan job yang lambat atau tumpang tindih [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Exception membatalkan **putaran itu saja**: Spring mencatatnya, jadwal jalan terus. Sisa
  pekerjaan di putaran itu tidak dikerjakan. Satu job `@Scheduled` tidak menimpa dirinya sendiri,
  kecuali kamu memindahkannya ke `@Async`.
- **Mekanisme:** Penangan error scheduler menulis `Unexpected error occurred in scheduled task`. Putaran
  berikutnya baru dijadwalkan sesudah yang sekarang selesai. Dengan `@Async`, method langsung kembali,
  jadi scheduler mengira sudah selesai.
- **Analogi:** Satu tukang pos: kalau satu surat bikin ia pulang, surat sisanya menunggu besok. `@Async`
  seperti menyuruh orang baru tiap jam tanpa mengecek yang lama sudah pulang.
- **Contoh konkret:** Hands-on: job yang gagal di putaran kedua, dan job lambat dengan `@Async`.
- **Salah kaprah umum:** (1) "Sekali gagal, job berhenti selamanya." Tidak di `@Scheduled`. (2) "Error di
  log sudah cukup." Kalau tidak ada yang membaca, job bisa gagal berminggu-minggu; pasang metrik atau
  alert (6-04). (3) "`fixedRate` membuat putaran bertumpuk." Tidak tanpa `@Async`.
- **Pendalaman:** [S] Tangkap error **per item** supaya satu data rusak tidak menahan sisanya. [B] Cron
  yang terlewat selama job berjalan tidak dikejar. TODO(verify): perilaku persisnya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Job memproses 1.000 order urut id dalam satu loop. Order ke-10 datanya rusak. Apa yang
  terjadi tiap putaran?
- **Pertanyaan varian:** Kamu bungkus seluruh loop dengan `try/catch` dan log. Lebih baik?
- **Kriteria tuntas:** Sembilan terproses, sisanya tidak pernah, karena tiap putaran mentok di order yang
  sama. Varian: tidak; tangkap di dalam loop per order, catat id-nya, dan pastikan yang gagal terlihat.
- **Jawaban keliru yang lazim:** "Putaran berikutnya melanjutkan dari order ke-11."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah putaran 2 gagal, apakah putaran 3 ada? Berapa `bersamaan`
  tertinggi untuk job lambat, dengan dan tanpa `@Async`?
- **Perintah:**
  ```
  cd ~/labs/spring/6-05 && L=src/main/java/lab/idp/jadwal/latihan; mkdir -p $L
  cat > $L/K4.java <<'EOF'
  package lab.idp.jadwal.latihan;

  import java.util.concurrent.atomic.AtomicInteger;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.scheduling.annotation.*;

  @Configuration
  @EnableScheduling
  @EnableAsync
  class K4 {
      private final AtomicInteger putaran = new AtomicInteger();
      private final AtomicInteger jalan = new AtomicInteger();

      @Scheduled(fixedRate = 1000)
      void rapuh() {
          int n = putaran.incrementAndGet();
          System.out.println(">> rapuh putaran " + n);
          if (n == 2) throw new IllegalStateException("data rusak");
      }

      // ASYNC
      @Scheduled(fixedRate = 1000)
      void lambat() throws InterruptedException {
          System.out.println(">> bersamaan=" + jalan.incrementAndGet());
          Thread.sleep(3000);
          jalan.decrementAndGet();
      }
  }
  EOF
  jalan 8 --spring.task.scheduling.pool.size=4
  grep -E '^>> rapuh|Unexpected error' app.log | head -6 | sed 's/.*Unexpected error/Unexpected error/'
  echo "tanpa @Async: $(grep -o 'bersamaan=[0-9]*' app.log | sort -t= -k2 -n | tail -1)"
  sed -i.bak 's|// ASYNC|@Async|' $L/K4.java && rm $L/K4.java.bak
  jalan 8 --spring.task.scheduling.pool.size=4
  echo "dengan @Async: $(grep -o 'bersamaan=[0-9]*' app.log | sort -t= -k2 -n | tail -1)"
  rm $L/K4.java && rmdir $L
  ```
- **Hasil diharapkan:** `rapuh putaran 1`, `2`, lalu `Unexpected error ...`, lalu `putaran 3` dan
  seterusnya. `tanpa @Async: bersamaan=1`. `dengan @Async: bersamaan=3` atau `4`.
- **Gerbang 2:** Tanyakan: saat job ini memotong stok, apa arti `bersamaan=3`?
