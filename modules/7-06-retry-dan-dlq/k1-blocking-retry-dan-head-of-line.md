# K1. Blocking retry dan head-of-line blocking [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kalau listener melempar exception, `DefaultErrorHandler` tidak melanjutkan ke record berikutnya. Ia
  mengembalikan posisi consumer (`seek`) ke record yang gagal dan mengirimnya lagi pada `poll()` berikutnya, sampai
  `BackOff` habis. Selama itu semua record di belakangnya di partisi yang sama menunggu, karena Kafka hanya memberi
  record per partisi berurutan. Ini **head-of-line blocking**: satu record buruk di depan menahan antrean. Bawaan
  Spring Boot (tanpa bean `CommonErrorHandler`) adalah `FixedBackOff(0, 9)`: sepuluh percobaan, lalu satu baris
  `ERROR ... exhausted`, lalu record dilewati dan offset maju.
- **Mekanisme:** Alur satu record gagal: (1) listener melempar, (2) handler mencatat percobaan ke-n dan menanyakan
  `BackOff` berapa lama menunggu, (3) handler `seek` ke offset record itu, (4) consumer `poll()` dan menerima record yang
  sama lagi, (5) setelah `BackOff` habis, `ConsumerRecordRecoverer` dipanggil. Recoverer bawaan hanya mencatat log, jadi
  record **hilang diam-diam** (K3 menggantinya). "Kurang lebih lima detik per record" di 7-04 dan 7-05 bukan jeda
  backoff (nilainya 0). Di lab, tiap percobaan makan kurang lebih 500 ms, dan sepuluh percobaan menjadi kurang lebih
  lima detik. Sebabnya `fetch.max.wait.ms` (bawaan 500 ms): sebelum `seek`, consumer sudah mengirim fetch untuk posisi
  berikutnya, dan broker menahannya sampai data ada atau 500 ms lewat. Log DEBUG menunjukkan `Seeking to offset` lalu
  500 ms diam sebelum fetch baru. Dengan `fetch-max-wait=100ms` jedanya turun jadi kurang lebih 100 ms. Itu kesimpulan
  dari log dan uji, bukan dari dokumentasi. Biaya head-of-line = jumlah jeda ditambah waktu proses tiap percobaan.
- **Fakta tambahan (studi kasus halaman):** Sesudah `exhausted` record **masih ada di topic** (offset 2 terbaca dengan
  consumer lain). Pemulihan: hentikan consumer, perbaiki penyebab, `--reset-offsets --to-offset 2 --execute`, nyalakan
  lagi. Terukur: `fulfillment` jadi 8, lima `DEDUP duplikat` (order 4 sampai 8), nol `ERROR`. Tujuh order sehat masuk
  satu kali dan event poison sepuluh kali (17 baris `MASUK`). Dengan `fetch-max-wait=100ms`, `telat` kurang lebih 1000 ms.
- **Analogi:** Kasir yang tidak bisa membaca satu kupon dan mencobanya berulang sebelum memanggil pelanggan berikutnya.
  Analogi ini berhenti di satu titik: kasir bisa menyingkirkan kupon itu sambil melayani, consumer dengan blocking retry
  tidak bisa, karena antreannya satu garis per partisi.
- **Contoh konkret:** Satu partisi, delapan order, `o-00003` selalu gagal. `o-00002` selesai pada detik 0. `o-00004`,
  yang sehat, selesai kurang lebih empat sampai lima detik kemudian (`telat o-00002 o-00004`). Di log: sepuluh baris
  `MASUK` untuk `eventId` yang sama dan satu `ERROR ... exhausted for lab-...-0@2`. Hasil di database: tujuh baris
  `fulfillment`, tanpa order 3.
- **Salah kaprah umum:** (1) "Retry itu murah, ulangi saja banyak kali." Tiap percobaan dan tiap jeda dibayar record
  sehat. (2) "Hanya record yang gagal yang tertunda." Semua record di belakangnya di partisi itu ikut. (3) "Lag nol
  berarti sehat." Setelah `exhausted` offset maju dan lag nol, padahal satu event hilang. (4) "Exception pasti
  muncul di dashboard." Satu baris `ERROR` per record hilang mudah terlewat.
- **Pendalaman:** [S] Backoff berjalan di thread container. Thread itu melayani semua partisi yang ia pegang, jadi
  dugaan saya head-of-line menjalar ke partisi lain di thread yang sama (tiap thread dari `concurrency` punya
  partisinya sendiri). Di lab tiga partisi, hanya record di partisi poison yang terukur tertunda, karena partisi lain
  sudah selesai sebelum poison diproses. `TODO(verify)`: uji dengan poison di partisi pertama batch. [B]
  `ContainerPausingBackOffHandler` menjeda partisi alih-alih tidur supaya `poll()` tetap jalan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Satu order selalu gagal di topik 1 partisi dan backoff-nya 1, 2, 4 detik. Order sehat di belakangnya
  datang 50 per detik. Berapa kurang lebih record sehat yang tertahan, dan apa yang terjadi di dashboard selama itu
  dan sesudahnya?
- **Pertanyaan varian:** Tim menaikkan backoff jadi 30 detik tiga kali "supaya gangguan database sempat pulih". Apa
  dampaknya ke record sehat, dan apa yang tidak terlihat kalau database memang sedang mati?
- **Kriteria tuntas:** Kurang lebih tujuh detik kali lima puluh, sekitar 350 record tertahan, karena partisi hanya bisa
  maju berurutan. Lag naik selama menunggu lalu turun cepat, dan setelah menyerah offset maju. Varian: 90 detik
  tertahan, dan kalau database mati semua record sehat juga gagal, jadi retry panjang menahan semuanya sia-sia.
  Harus menyebut: urutan per partisi, `seek` dan redelivery, dan record yang menyerah hilang tanpa recoverer.
- **Jawaban keliru yang lazim:** "Hanya order yang gagal yang terlambat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Satu partisi, delapan order, `o-00003` gagal selamanya, handler bawaan. Berapa
  milidetik antara `o-00002` dan `o-00004`? Berapa baris `fulfillment`, dan berapa baris `ERROR` di `app.log`?
- **Perintah:**
  ```
  cd ~/labs/spring/7-06
  kosong; buat lab-k1 1; nyala > /dev/null; kirim lab-k1 8; mati
  nyala --lab.konsumen=true --lab.topik=lab-k1 --lab.group=g-k1 --lab.gagal-order=o-00003 > /dev/null
  sleep 14; telat o-00002 o-00004; hasil
  grep -c ' ERROR ' app.log; grep -c 'MASUK.*924eb89c' app.log
  mati
  nyala --lab.konsumen=true --lab.topik=lab-k1 --lab.group=g-k1b --lab.gagal-order=o-00003 --spring.kafka.consumer.fetch-max-wait=100ms > /dev/null
  sleep 8; grep 'MASUK.*924eb89c' app.log | cut -c12-23 | head -4; mati
  ```
- **Hasil diharapkan:** `telat` kurang lebih `4000` sampai `5500` ms. `hasil`: `fulfillment=7 order_unik=7 dedup=7`. Satu `ERROR`
  dan sepuluh `MASUK` untuk event itu. Dengan `fetch-max-wait=100ms`, empat cap waktu pertama berjarak kurang lebih
  100 ms (percobaan pertama dan kedua bisa lebih rapat), bukan 500 ms.
- **Gerbang 2:** Kalau `telat` hanya puluhan ms: minta mentee memeriksa `lab.gagal-order` (nilai `o-00003` persis) dan
  apakah consumer sudah mulai dari awal topik. Kalau `ERROR` dua: dua aplikasi memakai group yang sama atau `nyala`
  di dalam pipa meninggalkan proses lama (`mati`, lalu periksa `ps`).
