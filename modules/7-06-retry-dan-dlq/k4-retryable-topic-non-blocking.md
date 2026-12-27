# K4. @RetryableTopic dan retry non-blocking [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `@RetryableTopic` memindahkan percobaan ulang dari partisi utama ke **topik retry bertingkat**. Saat
  listener gagal, record dikirim ke topik retry pertama dan offset topik utama langsung maju. Consumer topik retry
  menunda pemrosesan sampai jeda lewat. Partisi utama tidak menunggu apa pun, jadi tidak ada head-of-line blocking.
  Harganya **urutan**: record yang gagal diproses setelah record yang datang sesudahnya. Kalau retry habis, record pergi
  ke topik dead letter (di lab `.DLQ`).
- **Mekanisme:** (import `BackOff` dari `org.springframework.kafka.annotation`, bukan `org.springframework.retry`.) `@RetryableTopic(attempts = "4", backOff = @BackOff(delay = 1000, multiplier = 2.0), dltTopicSuffix =
  ".DLQ", numPartitions = "...", exclude = DataTidakValidException.class)` di atas `@KafkaListener`. Spring membuat
  topik lewat `KafkaAdmin` saat aplikasi start. Di lab, `lab-k4-retry-1000`, `-retry-2000`, `-retry-4000`, dan
  `lab-k4.DLQ`: nama retry memuat jeda, karena tiap jeda berbeda (kalau jeda sama, namanya `-retry` atau `-retry-0`,
  `-retry-1`, `TODO(verify)`). Empat percobaan (satu awal, tiga ulang) dengan jeda 1, 2, 4 detik. Record dikirim ke
  **nomor partisi yang sama** dengan asal. Kalau topik retry punya partisi lebih sedikit, terukur di lab: WARN
  `non-existent partition` dan partisi dipilih Kafka. Jadi `numPartitions` harus sama dengan topik asal. Header di DLT:
  `kafka_exception-*`, `kafka_original-*`, dan `retry_topic-attempts` (awalan beda dari `kafka_dlt-` milik
  `DefaultErrorHandler`, jadi alat triage harus membaca keduanya). `@DltHandler` menerima record di DLT di dalam aplikasi.
  `exclude` bekerja seperti not-retryable: langsung ke DLT. Listener yang sama tetap bertemu idempotensi 7-05: transaksi
  gagal membatalkan catatan dedup, jadi percobaan ulang tidak dianggap duplikat. Temuan lab: nilai poison pill
  deserialisasi di DLT berupa string base64 (template JSON bawaan). `TODO(verify)`: perbaikan lewat atribut
  `kafkaTemplate` pada `@RetryableTopic` dengan template yang memetakan `byte[]`, belum diuji.
- **Fakta tambahan (studi kasus halaman):** Terukur: 30 order, database (`docker compose stop db`) mati kurang lebih 14 detik,
  `@RetryableTopic` bawaan lab (4 percobaan, total jeda kurang lebih 7 detik). Hasil bergantung waktu: tiga percobaan memberi
  3, 4, dan 12 record di DLQ, semuanya `CannotCreateTransactionException`, satu blok berurutan (order yang gagal paling awal).
  Sisanya pulih sendiri dari topik retry. Redrive empat record ke topik asal: `fulfillment` 26 jadi 30, nol `DEDUP duplikat`.
  Butuh `--spring.datasource.hikari.connection-timeout=250` supaya gagalnya cepat. Selisih `o-00002` ke `o-00004` kurang lebih
  350 ms, `o-00003` selesai kurang lebih 3,1 detik sesudah `o-00001`, DLT menerima kurang lebih 7,6 detik sesudah percobaan pertama.
- **Analogi:** Kasir yang menaruh kupon bermasalah di keranjang "dicek nanti" dan melayani pelanggan berikutnya. Kupon
  itu kembali diproses beberapa menit kemudian. Analogi ini berhenti di satu titik: urutan pelanggan sudah berubah, dan
  kalau kupon kedua bergantung pada kupon pertama, hasilnya salah.
- **Contoh konkret:** Satu partisi, delapan order, `o-00003` gagal dua kali lalu berhasil. Record sehat di belakangnya
  tertunda kurang lebih setengah detik (bukan tujuh detik seperti K1). `o-00003` selesai paling akhir, kurang lebih tiga
  detik kemudian. Urutan di `diproses.txt`: `o-00001, o-00002, o-00004 ... o-00008, o-00003`.
- **Salah kaprah umum:** (1) "Non-blocking berarti lebih baik." Ia melepas head-of-line dengan mengorbankan urutan,
  dan event yang saling bergantung (`OrderCreated` lalu `OrderPaid`) bisa terbalik. (2) "Topik retry tidak perlu
  dikelola." Ia topik sungguhan: retensi, partisi, dan lag-nya harus dipantau. (3) "Gangguan panjang aman karena
  tidak memblokir." Retry berlapis menumpuk antrean di topik retry. (4) "DLQ dan DLT beda hal." Itu satu konsep, hanya
  nama sufiks berbeda.
- **Pendalaman:** [S] Topik retry menunda dengan menjeda partisi sampai waktu jatuh tempo. Jeda lebih panjang dari
  `max.poll.interval.ms` aman karena consumer tetap memanggil `poll()`. `TODO(verify)`: mekanisme jeda, belum diukur. [B] `RetryTopicConfiguration` bean menggantikan
  anotasi untuk banyak listener sekaligus.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Event `OrderPaid` untuk order 42 gagal sementara di consumer dengan `@RetryableTopic`. Satu detik kemudian
  event `OrderShipped` untuk order 42 (key sama) tiba dan berhasil. Apa yang terjadi, dan kapan retry non-blocking
  tidak cocok?
- **Pertanyaan varian:** Topik asal punya 6 partisi dan kamu memakai `numPartitions` bawaan (satu). Apa gejalanya?
  Dan kenapa retry panjang (lima menit) lebih aman di sini daripada di blocking retry?
- **Kriteria tuntas:** `OrderShipped` diproses lebih dulu, `OrderPaid` datang belakangan: urutan per key rusak.
  Tidak cocok kalau urutan per key wajib dijaga (kerjakan blocking dengan backoff pendek, atau buat consumer
  toleran urutan). Varian: WARN partisi tidak ada, record mendarat di partisi lain, pemetaan partisi hilang. Retry
  lima menit tidak menahan partisi utama dan tidak bergantung `max.poll.interval.ms`.
- **Jawaban keliru yang lazim:** "Urutan Kafka dijamin, jadi event kedua menunggu yang pertama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Skenario K1 (satu partisi, delapan order, `o-00003` gagal) dengan
  `@RetryableTopic`, tetapi `o-00003` gagal dua kali lalu berhasil. Berapa lama `o-00004` tertunda, dan di urutan
  keberapa `o-00003` selesai?
- **Perintah:** Di `PemrosesPesananRetry` isi `TODO(lab)`: `@RetryableTopic` (empat percobaan, 1 detik dikali 2,
  `dltTopicSuffix = ".DLQ"`, `numPartitions` dari `${lab.partisi-retry:1}`, `exclude` untuk `DataTidakValidException`) dan
  `@DltHandler` yang mencatat `DLT menerima`.
  ```
  cd ~/labs/spring/7-06
  kosong; buat lab-k4 1; nyala > /dev/null; kirim lab-k4 8; mati
  nyala --lab.konsumen=true --lab.topik=lab-k4 --lab.group=g-k4 --lab.gagal-order=o-00003 --lab.gagal-sampai=2 --lab.retry=topik > /dev/null
  sleep 12; telat o-00002 o-00004; sort -k4 -n diproses.txt | cut -d' ' -f2 | tr '\n' ' '; echo; hasil; mati
  kc kafka-topics.sh --list --bootstrap-server kafka:9092 | grep '^lab-k4'
  kosong; buat lab-k4b 1; nyala > /dev/null; kirim lab-k4b 8; mati
  nyala --lab.konsumen=true --lab.topik=lab-k4b --lab.group=g-k4b --lab.gagal-order=o-00003 --lab.retry=topik > /dev/null
  sleep 16; grep 'DLT menerima' app.log | cut -c12-23,100-190; dlq lab-k4b.DLQ | cut -c1-100; mati
  ```
- **Hasil diharapkan:** `telat` kurang lebih `300` sampai `1000` ms (bukan ribuan). Urutan: `o-00003` terakhir. `hasil`:
  `fulfillment=8 order_unik=8 dedup=8`. Topik: `lab-k4`, `lab-k4-retry-1000`, `-retry-2000`, `-retry-4000`, `lab-k4.DLQ`. Run kedua:
  satu baris `DLT menerima ... orderId=o-00003` kurang lebih tujuh detik sesudah record pertama gagal, satu baris `/dlq`.
- **Gerbang 2:** Kalau `telat` masih tujuh detik: `lab.retry=topik` belum diberikan (consumer lama `PemrosesPesanan`
  yang jalan) atau anotasi belum menyala. Kalau topik retry tidak ada: aplikasi tidak bisa membuat topik (`KafkaAdmin`), cek
  `app.log` saat start.
