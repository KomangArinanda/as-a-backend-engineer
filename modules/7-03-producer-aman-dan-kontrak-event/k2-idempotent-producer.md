# K2. Idempotent producer: retry tanpa duplikat [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Retry membuat `acks=all` aman dari kehilangan, tetapi bisa menggandakan record: broker
  sudah menulis, jawabannya terlambat atau hilang, producer mengira gagal dan mengirim lagi. Idempotent
  producer (`enable.idempotence=true`) menutup celah itu: broker menolak kirim ulang yang sudah
  ditulis. Efeknya exactly-once untuk satu producer ke satu partisi selama satu sesi producer.
- **Mekanisme:** Saat start, broker memberi producer sebuah `producer id` (PID). Tiap batch ke satu
  partisi membawa nomor urut. Broker mengingat nomor urut terakhir per PID dan partisi. Nomor yang sudah
  ada dijawab "sudah ada" (tanpa menulis ulang), nomor yang melompat ditolak. Dengan idempotence,
  urutan tetap terjaga walau beberapa request berjalan bersamaan (`max.in.flight.requests.per.connection`
  sampai 5) dan ada retry. Tanpanya, retry bisa membalik urutan batch. **Batasnya:** PID hidup selama
  sesi producer. Aplikasi yang restart mendapat PID baru, jadi event yang dikirim ulang oleh *logika
  aplikasi* (bukan retry internal) tetap masuk dua kali. Idempotence juga tidak menjaga lintas
  partisi atau lintas producer. Pengamanan terakhir ada di consumer: dedup lewat `eventId` (7-05).
- **Analogi:** Nomor resi di loket: kalau kamu mengirim ulang paket yang sama dengan nomor resi yang
  sama, loket menyatakan "sudah diterima". Analogi ini berhenti di satu titik: kalau kamu pindah loket
  (restart, PID baru) dan membuat resi baru untuk paket yang sama, loket tidak tahu itu paket yang sama.
- **Contoh konkret:** Hands-on memaksa timeout dengan `request.timeout.ms=3` pada `acks=all`. Semua
  1000 kirim dilaporkan sukses. Tanpa idempotence, topik berisi kurang lebih 2500 record (rata-rata
  dua sampai tiga kali tiap event). Dengan idempotence, tepat 1000.
- **Salah kaprah umum:** (1) "Idempotence berarti event tidak pernah ganda." Hanya terhadap retry
  internal dalam satu sesi. (2) "Perlu transaksi untuk menghindari duplikat." Untuk satu topik, tidak.
  (3) "Harus dinyalakan." Pada klien referensi sudah aktif. Tetapi mengisi `acks=1` atau `acks=0` saja
  (tanpa menyebut idempotence) **mematikannya tanpa peringatan**: `app.log` menampilkan
  `enable.idempotence = false`. (4) "Menyalakan idempotence memperlambat
  sangat." Biayanya kecil. (5) "Dengan idempotence consumer tidak perlu dedup." Consumer tetap
  perlu (7-05) karena at-least-once di sisi consumer dan kirim ulang dari aplikasi.
- **Pendalaman:** [S] Idempotence mensyaratkan `acks=all` dan `retries` di atas nol. Kalau kamu
  mengisi `acks=1` bersama `enable.idempotence=true` secara eksplisit, producer menolak dibuat
  (`ConfigException: Must set acks to all in order to use the idempotent producer`), dan baru terlihat
  saat `send()` pertama karena producer dibuat saat dibutuhkan. [B] Producer transaksional
  dan `read_committed` untuk atomik lintas partisi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Producer `acks=all` tanpa idempotence mengirim 1000 event. Semua dilaporkan sukses,
  tetapi topik berisi 2500 record. Apa yang terjadi, dan apa satu setting yang menutupnya?
- **Pertanyaan varian:** Producer idempotent mengirim batch ke satu partisi, dan retry membuat batch 1 datang
  ke broker sesudah batch 2. Kenapa urutan di partisi tetap benar dengan `max.in.flight.requests.per.connection=5`,
  dan kenapa tanpa idempotence urutannya bisa terbalik?
- **Kriteria tuntas:** Request ke broker kena timeout padahal sudah ditulis, producer mengirim ulang,
  jadi event masuk dua kali. `enable.idempotence=true` memberi nomor urut sehingga broker menolak yang
  sudah ada. Varian: broker mencatat nomor urut terakhir per PID dan partisi. Batch 2 yang datang
  lebih dulu dengan nomor urut melompat ditolak (`OutOfOrderSequenceException`, lalu dikirim ulang berurutan), jadi
  urutan terjaga. Tanpa nomor urut broker menulis apa pun yang datang lebih dulu, sehingga urutan bisa terbalik.
- **Jawaban keliru yang lazim:** "Idempotence membuat Kafka exactly-once end-to-end."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `request.timeout.ms=3` memaksa producer menyerah menunggu
  jawaban dan mengulang. Berapa `ok` dan berapa record di topik, tanpa dan dengan idempotence?
- **Perintah:** (aplikasi harus mati dulu oleh `nyala` berikutnya)
  ```
  cd ~/labs/spring/7-03
  P=--spring.kafka.producer.properties
  for idem in false true; do
    kc kafka-topics.sh --create --topic latihan-dup-$idem --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
    nyala --spring.kafka.producer.acks=all $P.enable.idempotence=$idem $P.request.timeout.ms=3 $P.retry.backoff.ms=50 $P.delivery.timeout.ms=30000 $P.linger.ms=0
    api "/kirim?topik=latihan-dup-$idem&jumlah=1000" -X POST | head -1; isi latihan-dup-$idem
  done
  nyala
  kc kafka-topics.sh --create --topic latihan-restart --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  api "/kirim?topik=latihan-restart&jumlah=3" -X POST | head -1
  nyala
  api "/kirim?topik=latihan-restart&jumlah=3" -X POST | head -1; isi latihan-restart
  baca latihan-restart 6 | cut -f4,5 | cut -c1-50 | sort
  ```
- **Hasil diharapkan:** Kedua putaran melaporkan `ok=1000 gagal=0`. Tanpa idempotence `isi` kurang
  lebih `2500` (angkanya berbeda tiap run, dan bisa lebih rendah di mesin cepat, tetapi di atas 1000). Dengan idempotence tepat `1000`.
  Restart: `isi latihan-restart` bernilai `6`, dan tiga `eventId` yang sama muncul dua kali: idempotence
  tidak mencegah kirim ulang dari aplikasi. Nilai `3` ms dipilih agar request sering kalah balapan,
  tidak mewakili kondisi produksi.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjukkan dari `baca` dua record dengan
  `eventId` sama, dan menjelaskan kenapa broker tidak menolaknya.
- **Studi kasus (halaman):** setelah deploy, tiga order yang sama masuk dua kali padahal idempotence aktif
  (bawaan). Topik 1 partisi `latihan-pid`, app dinyalakan, kirim 3 order (jeda 30 ms), app dinyalakan ulang, kirim 3
  order yang sama. `kafka-dump-log.sh --files .../latihan-pid-0/00000000000000000000.log | grep ^baseOffset` memuat
  `baseSequence: 0,1,2 producerId: P1` lalu `baseSequence: 0,1,2 producerId: P2` (P1 dan P2 berbeda, di lab
  kurang lebih 2003 dan 2004). `isi` = 6, dan enam record hanya tiga `eventId` (masing-masing dua salinan).
  Tanpa idempotence dump menunjukkan `producerId: -1 baseSequence: -1`. Dengan `request.timeout.ms=3`: tanpa idempotence
  tiap `eventId` punya 1 sampai 3 salinan (contoh run: 23 satu salinan, 223 dua, 754 tiga; total 2731), dengan
  idempotence 1000 `eventId` satu salinan. Penolakan `OutOfOrderSequenceException` belum diamati di lab: `TODO(verify)`.
