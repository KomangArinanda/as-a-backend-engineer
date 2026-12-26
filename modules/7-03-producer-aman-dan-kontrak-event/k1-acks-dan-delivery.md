# K1. `acks`, retry, dan delivery semantics sisi producer [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `send()` tidak menyimpan apa pun. Ia menaruh record di buffer producer dan mengembalikan
  `Future`. Yang dijanjikan ke aplikasi baru jelas saat callback selesai, dan isinya ditentukan
  `acks`: `0` (tidak menunggu broker), `1` (menunggu leader menulis), `all` (menunggu semua replika
  in-sync menulis). `acks=0` bisa melaporkan sukses untuk record yang tidak pernah tersimpan. Dua
  pilihan sisanya melaporkan sukses hanya setelah broker menjawab.
- **Mekanisme:** Tiga hal menentukan nasib sebuah record. (1) `acks`. (2) Retry: producer mengulang
  kirim kalau error-nya bisa dicoba lagi, dalam batas `delivery.timeout.ms` (bukan hitungan retry:
  `retries` bawaannya sangat besar). Habis waktu itu, callback menerima `TimeoutException`. (3) Ada atau
  tidaknya idempotence (K2). Dari sini lahir istilah semantics sisi producer. **At-most-once**: tanpa
  retry atau `acks=0`, record bisa hilang, tidak pernah ganda. **At-least-once**: `acks=all` dengan
  retry, tidak hilang selama broker menjawab, bisa ganda. **Exactly-once per partisi**: at-least-once
  ditambah idempotence (K2). Producer klien referensi sudah `acks=all` dan idempotence aktif secara
  bawaan: lihat blok `ProducerConfig values` di `app.log`. `min.insync.replicas` (di topik atau broker)
  menetapkan berapa replika in-sync yang wajib ada agar `acks=all` diterima. Di cluster tiga broker
  dengan replication factor 3, nilai 2 membuat penulisan ditolak kalau hanya satu replika hidup. **Di
  node tunggal setting ini tidak bisa diuji**: replication factor 2 ditolak saat membuat topik, dan
  `min.insync.replicas=2` pada replication factor 1 tidak menolak `acks=all` (hasil hands-on). Di node
  tunggal, `acks=1` dan `acks=all` memberi jaminan yang sama dan latensi yang kurang lebih sama.
- **Analogi:** Mengirim paket. `acks=0` menaruh paket di kotak surat tanpa resi. `acks=1` minta resi
  dari kantor pos pertama. `acks=all` minta resi setelah semua kantor cabang punya salinan. Analogi ini
  berhenti di satu titik: resi `acks=1` tidak menjamin salinan di cabang lain kalau kantor pertama
  terbakar sebelum menyalin, dan itu butuh lebih dari satu replika untuk terlihat.
- **Contoh konkret:** Hands-on: topik dengan `max.message.bytes=200` menolak semua amplop. Dengan
  `acks=0` aplikasi melaporkan `ok=1000 gagal=0` padahal topik kosong. Dengan `acks=all`: `ok=0
  gagal=1000` dan galat `RecordTooLargeException`. Lalu broker dimatikan 15 detik di tengah kiriman.
- **Salah kaprah umum:** (1) "`send()` kembali berarti terkirim." Ia hanya menaruh di buffer. (2) "Tanpa
  error di log berarti tidak ada yang hilang." `acks=0` tidak punya error untuk dilaporkan. (3) "`acks=all`
  pasti aman." Ia aman terhadap kehilangan setelah ack, bukan terhadap duplikasi (K2), dan `ok` di
  callback tidak sama dengan "event sudah diproses". (4) "`retries=0` berarti tidak ada retry." Sejak
  `delivery.timeout.ms` ada, ia menjadi batas waktu. (5) "Aplikasi yang mati tidak kehilangan apa pun."
  Record di buffer yang belum dikirim hilang kalau `flush()` tidak dipanggil. (6) "`try/catch` di sekitar `send()`
  menangkap kegagalan broker." Ia hanya menangkap kegagalan lokal (serializer, metadata). Penolakan broker
  datang lewat `Future`: `KafkaTemplate` hanya mencatat satu baris `ERROR ... LoggingProducerListener`.
- **Pendalaman:** [S] `unclean.leader.election.enable` dan alasan `acks=all` perlu
  `min.insync.replicas` di atas 1 untuk benar-benar tahan kehilangan satu broker. [B] Producer
  transaksional (`transactional.id`) untuk atomik lintas topik: tidak dibahas di Track ini.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim mengubah `acks=0` demi latensi. Dashboard menunjukkan 100% sukses, tetapi sehari
  kemudian 0,1% order tidak ada di layanan stok. Tidak ada error di log. Jelaskan kemungkinan
  penyebabnya dan apa yang kamu ubah.
- **Pertanyaan varian:** Dengan `acks=all` bawaan, broker mati 30 detik saat deploy. Apa yang
  dilihat aplikasi, dan kapan sebuah record dilaporkan gagal?
- **Kriteria tuntas:** Dengan `acks=0` sukses berarti "sudah ditulis ke socket", bukan "disimpan".
  Record yang ditolak broker atau hilang saat koneksi putus tidak pernah dilaporkan. Ubah ke `acks=all`
  (atau minimal `1`) dan perhatikan callback. Varian: producer menahan dan mengulang sampai
  `delivery.timeout.ms`. Kalau broker kembali sebelum itu, semua sukses (lebih lambat). Setelah itu,
  record di buffer yang kedaluwarsa dilaporkan `TimeoutException`. Aplikasi harus menangani kegagalan
  itu (jangan abaikan `Future`).
- **Jawaban keliru yang lazim:** "`acks=0` hanya beda performa."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Topik menolak semua record karena terlalu besar. Berapa `ok`
  dan `gagal` yang dilaporkan aplikasi untuk `acks=0` dan untuk `acks=all`, dan berapa record di topik?
- **Perintah:** (Kafka lab hidup, `A`, `kc`, `isi`, `nyala`, `api` terdefinisi)
  ```
  cd ~/labs/spring/7-03
  for a in 0 all; do kc kafka-topics.sh --create --topic latihan-kecil-$a --partitions 3 --replication-factor 1 --config max.message.bytes=200 --bootstrap-server kafka:9092; done
  nyala --spring.kafka.producer.acks=0
  api "/kirim?topik=latihan-kecil-0&jumlah=1000" -X POST; isi latihan-kecil-0
  nyala --spring.kafka.producer.acks=all
  api "/kirim?topik=latihan-kecil-all&jumlah=1000" -X POST; isi latihan-kecil-all
  nyala
  kc kafka-topics.sh --create --topic latihan-rf2 --partitions 1 --replication-factor 2 --bootstrap-server kafka:9092
  kc kafka-topics.sh --create --topic latihan-isr --partitions 3 --replication-factor 1 --config min.insync.replicas=2 --bootstrap-server kafka:9092
  api "/kirim?topik=latihan-isr&jumlah=100" -X POST
  grep -E '^\s+(acks|enable.idempotence|linger.ms|retries|delivery.timeout.ms) =' app.log | sort -u
  sh $A/broker-mati.sh latihan-mati 15
  ```
- **Hasil diharapkan:** Blok `grep` di log (producer dibuat saat `send()` pertama, jadi baru ada setelah ada kiriman) memuat `acks = -1`, `enable.idempotence = true`,
  `linger.ms = 5`, `retries = 2147483647`, dan `delivery.timeout.ms = 120000` (nilai bawaan klien
  referensi, bisa berbeda di versi lain). `acks=0`: `ok=1000 gagal=0 galat={}`, isi topik `0`.
  `acks=all`: `ok=0 gagal=1000 galat={RecordTooLargeException=1000}`, isi `0`. Membuat topik replication
  factor 2 gagal `InvalidReplicationFactorException` (hanya 1 broker). Topik `latihan-isr` dengan
  `acks=all` malah `ok=100 gagal=0`: `min.insync.replicas=2` tidak menolak di node tunggal.
  `broker-mati.sh` dengan konfigurasi bawaan: `ok=3000 gagal=0` dan `di_broker=3000`, `total_ms` kurang
  lebih 30000 (retry menunggu broker kembali).
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan kenapa `ok` pada `acks=0`
  sama dengan jumlah kirim padahal topik kosong, dan siapa yang tahu record itu ditolak.
- **Studi kasus (halaman):** kode `checkout` memanggil `send()` di `try/catch`, mencatat "terkirim", dan tidak
  membaca `Future`, dengan `acks=all` bawaan. Topik `max.message.bytes=200`: `terkirim=5`, lima baris log
  "terkirim ke Kafka", topik berisi 0, dan lima baris `ERROR LoggingProducerListener` (`RecordTooLargeException`)
  yang muncul kurang lebih 130 ms sesudah baris "terkirim". Perbaikan: `whenComplete` per record (log "tersimpan di
  partisi P offset N" atau "GAGAL disimpan"). Kode ini kode uji di luar `aset/`.
- **Broker mati (angka halaman, kurang lebih):** 3000 kirim dengan jeda 3 ms, broker mati 15 detik. Bawaan
  (`acks=all`): `ok=3000`, `di_broker=3000`, `total_ms` kurang lebih 30000, `latensi_maks_ms` kurang lebih 18000.
  `acks=0` dengan `max.block.ms=5000`, `delivery.timeout.ms=8000`, `request.timeout.ms=3000`: `ok` kurang lebih
  2960 dan `gagal` kurang lebih 36 (`TimeoutException`), tetapi `di_broker` kurang lebih 2958: beberapa record
  dilaporkan sukses padahal tidak ada di topik (selisih kurang lebih 6, bervariasi tiap run). `acks=all` dengan
  timeout yang sama: `ok` sama dengan `di_broker`.
