# K3. Batching: `linger.ms`, `batch.size`, kompresi, dan harga latensinya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Producer tidak mengirim satu request per record. Ia mengumpulkan record per partisi
  menjadi batch dan mengirim satu request per batch. `linger.ms` adalah berapa lama producer boleh
  menunggu supaya batch lebih penuh. `batch.size` adalah batas ukuran satu batch dalam byte. Batch
  lebih besar berarti lebih sedikit request, throughput lebih tinggi, dan (dengan kompresi) lebih sedikit
  byte di jaringan dan disk. Harganya: latensi tiap record naik sebesar waktu tunggu.
- **Mekanisme:** Sebuah batch dikirim saat salah satu terpenuhi: penuh (`batch.size`), sudah menunggu
  `linger.ms`, atau producer sedang `flush()`. Pada lalu lintas deras batch cepat penuh, jadi
  `linger.ms` hampir tidak berpengaruh. Pada lalu lintas jarang, `linger.ms` menambah latensi sebesar
  nilainya dan batch tetap kecil. `batch.size` bukan waktu tunggu: batch tidak menunggu sampai
  sebesar itu. `compression.type` (`gzip`, `snappy`, `lz4`, `zstd`) memampatkan seluruh batch, jadi
  makin besar batch makin efektif. Metrik producer yang membuktikannya: `records-per-request-avg`,
  `batch-size-avg`, `compression-rate-avg` (rasio setelah dibanding sebelum). Aplikasi lab
  melaporkannya di akhir respons `/kirim`. Bawaan klien referensi `linger.ms=5` (bukan `0`), terlihat
  di `ProducerConfig values`. Batch juga memengaruhi retry: satu batch yang gagal diulang utuh, dan
  semua record di dalamnya ikut ganda (K2) atau ikut kedaluwarsa (K1).
- **Analogi:** Bus kota yang menunggu penumpang di halte. `linger.ms` adalah berapa lama sopir mau
  menunggu sebelum berangkat, `batch.size` kapasitas bus. Analogi ini berhenti di satu titik: bus
  yang sudah penuh langsung berangkat tanpa menghitung waktu tunggu.
- **Contoh konkret:** Hands-on mengirim 3000 event dengan jeda 1 ms (kurang lebih 1000 event per
  detik). Dengan `linger.ms=0` tiap request membawa kurang lebih satu record. Dengan `5`, kurang
  lebih empat. Dengan `50`, kurang lebih tiga puluh lima, dan latensi tengah (p50) naik ke kurang
  lebih 30 ms.
- **Salah kaprah umum:** (1) "`batch.size` besar pasti lebih cepat." Pada lalu lintas jarang batch
  tidak pernah terisi, yang ada hanya memori terpakai. (2) "`linger.ms` hanya soal throughput." Ia
  langsung menambah latensi tiap record. (3) "Kompresi selalu menghemat 90%." Angka lab ini berasal
  dari payload berulang (`xxxx`). JSON nyata biasanya mengecil jauh lebih sedikit. (4) "Benchmark satu
  kali cukup." Run pertama JVM masih hangat-hangatan (JIT, metadata), jadi ulangi dan bandingkan
  tren, bukan angka mentah. (5) "Latensi kecil dari callback berarti pelanggan melihat cepat." Itu
  hanya sisi producer.
- **Pendalaman:** [S] `buffer.memory` dan `max.block.ms`: kalau broker lebih lambat dari producer,
  buffer penuh dan `send()` memblokir sampai `max.block.ms`, lalu melempar. Itu bentuk backpressure.
  [B] `max.in.flight.requests.per.connection` dan batch per partisi pada key yang miring (7-02).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Checkout mengirim kurang lebih 20 event per detik. Tim menaikkan `linger.ms` ke 100
  "supaya lebih efisien". Apa yang berubah pada throughput, latensi, dan jumlah request?
- **Pertanyaan varian:** Pada 20.000 event per detik, apa yang berubah bila `linger.ms` dinaikkan dari 5
  ke 100? Setting mana yang kemudian menjadi pembatas?
- **Kriteria tuntas:** Pada 20 event per detik batch hampir kosong: throughput tidak berubah (beban
  rendah), tiap event menunggu sampai 100 ms, dan request tetap sedikit-sedikit. Hasilnya hanya latensi
  yang naik. Varian: batch cepat penuh, jadi `linger.ms` nyaris tidak berpengaruh dan `batch.size`
  (serta kompresi) yang menentukan. Menaikkan `linger.ms` hanya berguna kalau batch belum penuh.
- **Jawaban keliru yang lazim:** "`linger.ms` lebih besar selalu lebih baik untuk Kafka."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiga run dengan `linger.ms` `0`, `5`, dan `50` pada kecepatan
  kurang lebih 1000 event per detik. Tebak `records-per-request-avg` dan latensi p50 tiap run.
  Lalu: kompresi apa yang paling kecil rasionya pada payload berulang?
- **Perintah:**
  ```
  cd ~/labs/spring/7-03
  kc kafka-topics.sh --create --topic latihan-bench --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  P=--spring.kafka.producer.properties
  for l in 0 5 50; do nyala $P.linger.ms=$l; echo "linger=$l"; api "/kirim?topik=latihan-bench&jumlah=3000&jeda=1" -X POST | sed -n 2,3p; done
  for c in none lz4 zstd; do nyala $P.compression.type=$c; echo "kompresi=$c"; api "/kirim?topik=latihan-bench&jumlah=20000&padding=500" -X POST >/dev/null; api "/kirim?topik=latihan-bench&jumlah=20000&padding=500" -X POST | sed -n 2,3p; done
  nyala
  ```
- **Hasil diharapkan:** `total_ms` kurang lebih 5000 di ketiga run (dibatasi jeda, bukan Kafka).
  `linger=0`: `records_per_request_avg` kurang lebih `1`, `latensi_p50_ms` kurang lebih `0`. `linger=5`:
  kurang lebih `4`, p50 kurang lebih `5`. `linger=50`: kurang lebih `35`, p50 kurang lebih `30` dan p95
  kurang lebih `55`. Kompresi (payload `padding`): `none` rasio `1.00` dan batch kurang lebih 15 KB,
  `lz4` rasio kurang lebih `0.1`, `zstd` kurang lebih `0.06` (batch lebih kecil dan isi record per
  request lebih banyak). Angka persisnya berbeda di mesinmu. Yang harus sama adalah arah: `linger`
  naik, record per request naik, latensi naik. Run kompresi pertama (tanpa dibuang) bisa lebih lambat
  karena JVM belum hangat: itu sebabnya ada pemanasan.
  Tambahan di lab: dengan `linger.ms=50`, `batch.size=1024` membatasi batch (kurang lebih 6 record, p50
  kurang lebih 9 ms), sedangkan `16384` dan `65536` sama saja karena batch tidak pernah penuh.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menghitung dari `records_per_request_avg`
  berapa request per detik yang dikirim pada tiap `linger.ms`, dan menyebut kapan `linger=50` layak dipakai.
- **Studi kasus (halaman):** tim menaikkan `batch.size` dari 16384 ke 1048576 "supaya lebih cepat". Pada kurang lebih
  1000 event per detik (`jumlah=3000&jeda=1`, `linger.ms=5` bawaan): `records_per_request_avg` kurang lebih 3,9 dan 3,7,
  p50 kurang lebih 5 dan 6 ms: tidak ada beda. Pada burst 20.000 event tanpa jeda: kurang lebih 154 dan 278 record per
  request (batch memang bisa lebih besar), tetapi p50 dan `total_ms` tidak lebih baik (angka burst naik-turun, ukur
  ulang). Bagian "kurang lebih 20 event per detik" (`jumlah=100&jeda=50`): `linger.ms=5` memberi p50 kurang
  lebih 10 ms dan `records_per_request_avg` kurang lebih 1, `linger.ms=100` memberi p50 kurang lebih 85 ms dan
  kurang lebih 2. Metrik producer berupa rata-rata berjendela: ukur satu run per aplikasi yang baru dinyalakan,
  jangan mencampur dengan run pemanasan lain. Kompresi (`padding=500`, satu run kecil dulu): `none` rasio 1,00,
  `lz4` kurang lebih 0,11, `zstd` kurang lebih 0,06.
