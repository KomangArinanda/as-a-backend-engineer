# K1. `@Scheduled`: `fixedRate`, `fixedDelay`, `initialDelay` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `fixedRate` mengukur jarak **antar mulai**. `fixedDelay` mengukur jeda dari **selesai** ke
  mulai berikutnya. `initialDelay` menunda jalan pertama.
- **Mekanisme:** `@EnableScheduling` menyalakan fiturnya. Spring mencari method `@Scheduled` di bean dan
  mendaftarkannya ke scheduler. Method-nya tanpa parameter. Angka tanpa satuan berarti milidetik.
- **Analogi:** `fixedRate` seperti bus yang berangkat menurut jam. `fixedDelay` seperti "istirahat dulu,
  baru jalan lagi". Bedanya dengan bus: di satu job, "bus" berikutnya tidak berangkat selama yang ini
  belum pulang.
- **Contoh konkret:** Hands-on: job 2 detik dengan jarak 1 detik, pada kedua mode.
- **Satuan dan memori:** angka polos = milidetik (`fixedDelay = 5` berarti 5 ms). Satuan lain lewat `timeUnit`, atau
  `fixedDelayString` dengan `PT5M`. Jadwal disimpan di memori aplikasi; hitungannya mulai lagi tiap aplikasi nyala.
- **Salah kaprah umum:** (1) "`fixedRate` 1 detik berarti jalan tiap detik walau tugasnya 2 detik."
  Tidak. Jalan berikutnya menunggu, lalu langsung menyusul. (2) "Tanpa `@EnableScheduling` juga
  jalan." Tidak, anotasinya diam saja. (3) "`initialDelay` berlaku tiap putaran." Hanya yang pertama.
- **Pendalaman:** [S] Jadwal bisa dari properti: `fixedDelayString = "${app.jeda:2000}"`. [B] Jadwal
  yang berubah saat aplikasi jalan butuh `SchedulingConfigurer`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `@Scheduled(initialDelay = 10_000, fixedRate = 20_000)`. Putaran pertama butuh 50 detik, sisanya 1 detik.
  Di detik berapa saja (sejak aplikasi nyala) job mulai, sampai detik 90?
- **Pertanyaan varian:** Job `initialDelay` 10 menit, `fixedRate` 1 jam. Sepanjang sore aplikasi di-deploy ulang tiap 8 menit.
  Berapa kali job itu jalan?
- **Kriteria tuntas:** Kurang lebih 10, 60, 61, 70, 90: jadwal 30 dan 50 terlewat saat putaran pertama masih jalan, lalu disusul
  beruntun tanpa menimpa. Varian: tidak pernah; hitungan mulai dari nol tiap aplikasi nyala, dan 10 menit tidak
  pernah tercapai.
- **Jawaban keliru yang lazim:** "Jalan di 10, 30, 50 secara bersamaan", "yang terlewat dibuang", atau "jadwalnya melanjutkan sesudah deploy".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di detik berapa saja `rate`, `delay`, dan `awal` mulai?
- **Perintah:**
  ```
  cd ~/labs/spring/6-05 && L=src/main/java/lab/idp/jadwal/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-05 tidak ada, ulangi Persiapan"
  cat > $L/K1.java <<'EOF'
  package lab.idp.jadwal.latihan;

  import org.springframework.context.annotation.Configuration;
  import org.springframework.scheduling.annotation.EnableScheduling;
  import org.springframework.scheduling.annotation.Scheduled;

  @Configuration
  @EnableScheduling
  class K1 {
      private final long nol = System.currentTimeMillis();

      private void catat(String nama) {
          System.out.printf(">> %s mulai detik %d%n", nama, Math.round((System.currentTimeMillis() - nol) / 1000.0));
      }

      @Scheduled(fixedRate = 1000)
      void rate() throws InterruptedException { catat("rate"); Thread.sleep(2000); }

      @Scheduled(fixedDelay = 1000)
      void delay() throws InterruptedException { catat("delay"); Thread.sleep(2000); }

      @Scheduled(initialDelay = 5000, fixedRate = 60000)
      void awal() { catat("awal"); }
  }
  EOF
  jalan 7 --spring.task.scheduling.pool.size=4
  grep '^>>' app.log | sort -k2,2 -s
  rm $L/K1.java && rmdir $L
  ```
  Ukuran pool dinaikkan supaya ketiga job tidak saling menahan. Itu bahan K3.
- **Hasil diharapkan:** `awal` di detik 5. `delay` di 0, 3, 6. `rate` di 0, 2, 4, 6. Di detik terakhir bisa
  bertambah atau berkurang satu baris.
- **Gerbang 2:** Minta mentee menebak: kalau `initialDelay` di job `awal` dihapus, di detik berapa ia mulai?
