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
- **Salah kaprah umum:** (1) "`fixedRate` 1 detik berarti jalan tiap detik walau tugasnya 2 detik."
  Tidak. Jalan berikutnya menunggu, lalu langsung menyusul. (2) "Tanpa `@EnableScheduling` juga
  jalan." Tidak, anotasinya diam saja. (3) "`initialDelay` berlaku tiap putaran." Hanya yang pertama.
- **Pendalaman:** [S] Jadwal bisa dari properti: `fixedDelayString = "${app.jeda:2000}"`. [B] Jadwal
  yang berubah saat aplikasi jalan butuh `SchedulingConfigurer`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Job butuh 40 detik, jadwalnya `fixedDelay` 60 detik. Berapa kali ia mulai dalam
  5 menit sejak aplikasi nyala?
- **Pertanyaan varian:** Sama, tetapi `fixedRate` 60 detik dan sekali-sekali tugasnya 150 detik. Apa
  yang terjadi sesudah putaran lambat itu?
- **Kriteria tuntas:** Siklusnya 100 detik: mulai di 0, 100, 200 (dan 300 di tepi). Varian: tidak
  tumpang tindih; putaran yang tertinggal dikejar beruntun begitu yang lambat selesai.
- **Jawaban keliru yang lazim:** "Yang tertinggal dibuang" atau "jalan bersamaan".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di detik berapa saja `rate`, `delay`, dan `awal` mulai?
- **Perintah:**
  ```
  cd ~/labs/spring/6-05 && L=src/main/java/lab/idp/jadwal/latihan; mkdir -p $L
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
  jalan 10 --spring.task.scheduling.pool.size=4
  grep '^>>' app.log | sort -k2,2 -s
  rm $L/K1.java && rmdir $L
  ```
  Ukuran pool dinaikkan supaya ketiga job tidak saling menahan. Itu bahan K3.
- **Hasil diharapkan:** `awal` di detik 5. `delay` di 0, 3, 6. `rate` di 0, 2, 4, 6. Detik terakhir bisa
  bertambah satu baris, tergantung lama startup.
- **Gerbang 2:** Minta mentee menghitung ulang untuk tugas 500 ms: kedua mode jadi berapa detik sekali?
