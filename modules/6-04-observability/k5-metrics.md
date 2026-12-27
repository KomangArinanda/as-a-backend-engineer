# K5. Metrics Micrometer: counter, timer, dan kardinalitas [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Log bercerita soal satu kejadian, metrik menghitung semua kejadian. **Counter** hanya
  naik, **timer** mencatat jumlah dan lama. Nilai tag harus terbatas.
- **Mekanisme:** `MeterRegistry` membuat satu deret angka untuk **tiap kombinasi** nama dan nilai
  tag. Tag `metode` dengan tiga nilai berarti tiga deret. Tag `userId` berarti satu deret per user,
  disimpan di memori aplikasi dan di server monitoring. Itu **kardinalitas**. Actuator sudah
  membuat timer `http.server.requests` dengan `uri` berbentuk pola, misalnya `/pesanan/{id}`.
  Lihat lewat `/actuator/metrics/<nama>`. `e.getMessage()` sebagai nilai tag sering memuat id,
  jadi pakai enum.
- **Analogi:** Turnstile menghitung orang lewat (counter). Satu turnstile per pintu masuk akal,
  satu turnstile per pengunjung tidak.
- **Contoh konkret:** Hands-on: 200 request, tag `metode` lawan tag `userId`.
- **Salah kaprah umum:** (1) "Makin banyak tag makin informatif." (2) Menaruh id, email, atau
  `traceId` sebagai tag. (3) Menganggap counter bertahan sesudah restart. Ia mulai dari nol.
- **Pendalaman:** [S] Persentil dan histogram. [B] Ekspor ke Prometheus dan `rate()`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Timer `sms.kirim` bertag `penyedia`. Deret penyedia A sejak start: `COUNT` 10.000,
  `TOTAL_TIME` 2.000 detik. Lima menit kemudian: `COUNT` 10.100, `TOTAL_TIME` 2.300 detik. Rekanmu
  membagi 2.300 dengan 10.100 lalu bilang "masih sekitar 0,2 detik, aman". Benarkah?
- **Pertanyaan varian:** Sebuah counter sudah punya tag `metode` (4 nilai) dan `hasil` (2 nilai).
  Tim ingin menambah `kota` (500 nilai). Berapa deret paling banyak, dan apa yang kamu tanyakan
  sebelum setuju?
- **Kriteria tuntas:** Tidak: dalam lima menit itu 100 kiriman makan 300 detik, rata-rata 3 detik,
  kurang lebih 15 kali lebih lambat; angka sejak start mengencerkannya, jadi hitung dari selisih dua
  bacaan. Varian: 4 x 2 x 500 = 4000 deret; tanya keputusan apa yang butuh angka per kota, apakah
  daftarnya benar terbatas, dan apakah cukup per wilayah atau lewat log.
- **Jawaban keliru yang lazim:** "Satu counter per user supaya bisa di-debug." Itu tugas log.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 200 request dengan `userId` berbeda dan tiga metode. Berapa
  nilai yang tersimpan untuk masing-masing tag?
- **Perintah:**
  ```
  cd ~/labs/spring/6-04 && L=src/main/java/lab/idp/pesanan/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-04 tidak ada, ulangi Persiapan"
  cat > $L/K5Controller.java <<'EOF'
  package lab.idp.pesanan.latihan;

  import io.micrometer.core.instrument.MeterRegistry;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class K5Controller {
      private final MeterRegistry metrik;

      K5Controller(MeterRegistry metrik) {
          this.metrik = metrik;
      }

      @GetMapping("/latihan/k5")
      void k5(@RequestParam int user) {
          metrik.counter("latihan.baik", "metode", new String[] {"qris", "kartu", "transfer"}[user % 3]).increment();
          metrik.counter("latihan.buruk", "userId", "u" + user).increment();
          metrik.timer("latihan.lama").record(() -> {
          });
      }
  }
  EOF
  nyala --management.endpoints.web.exposure.include=health,metrics
  for i in $(seq 200); do curl -s "localhost:58642/latihan/k5?user=$i"; done
  for m in baik buruk; do echo "$m: $(curl -s localhost:58642/actuator/metrics/latihan.$m | grep -o '"values":\[[^]]*\]' | tr ',' '\n' | wc -l | tr -d ' ') nilai tag"; done
  curl -s localhost:58642/actuator/metrics/latihan.lama | grep -o '"statistic":"[A-Z_]*"'
  mati; rm $L/K5Controller.java; rmdir $L; rm target/classes/lab/idp/pesanan/latihan/K5Controller*.class
  ```
- **Hasil diharapkan:** `baik: 3 nilai tag`, `buruk: 200 nilai tag`. Timer punya `COUNT`,
  `TOTAL_TIME`, dan `MAX`.
- **Gerbang 2:** Minta mentee memperkirakan jumlah deret kalau `buruk` juga diberi tag `metode`.
