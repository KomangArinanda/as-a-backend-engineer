# K1. Log, bukan antrean [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kafka menyimpan pesan sebagai **log append-only** di disk. Producer menambah di ujung.
  Consumer membaca dari posisi yang ia pilih, dan **membaca tidak menghapus apa pun**. Tiap
  consumer group mencatat posisinya sendiri (**offset**). Pesan hilang karena **retention**
  (waktu atau ukuran), bukan karena sudah dibaca. Antrean klasik seperti RabbitMQ bekerja
  sebaliknya: broker melacak status tiap pesan dan menghapusnya setelah di-ack.
- **Mekanisme:** Producer mengirim record, broker menambahkannya ke ujung log dan memberinya nomor
  urut (offset). Consumer menarik (pull) record dari offset tertentu. Offset terakhir yang
  di-commit group disimpan di topik internal `__consumer_offsets`. Retention bawaan topik: kebijakan
  `delete`, `retention.ms` kurang lebih tujuh hari (cek di hands-on). Akibatnya: banyak group
  membaca topik yang sama tanpa saling ganggu, group bisa **memutar ulang** dengan menggeser offset
  ke belakang, dan consumer yang punya bug bisa diulang setelah diperbaiki. Replay dilakukan dengan
  `kafka-consumer-groups.sh --reset-offsets` (`--dry-run` dulu, lalu `--execute`). Group harus tidak
  aktif: kalau consumernya masih jalan, perintah ditolak ("can only be reset if the group ... is
  inactive"). Group lain tidak terpengaruh. Efek samping yang sudah terjadi tidak ikut mundur.
  Consumer baru, tanpa offset tersimpan, memakai `auto.offset.reset` (bawaan `latest`).
- **Analogi:** Antrean itu nomor di loket: dipanggil, lalu hilang. Log itu buku catatan yang
  semua orang boleh baca dari halaman mana saja, dan halaman lama dibuang sesudah tujuh hari.
  Analogi ini berhenti di satu titik: buku catatan tidak punya urutan antar-bab (partisi, K2),
  dan tidak ada yang memberi tahu pembaca bahwa halaman baru tiba, ia harus menariknya sendiri.
- **Contoh konkret:** Hands-on: dua group membaca tiga pesan yang sama, group pertama membaca ulang
  dan tidak mendapat apa-apa, lalu kita geser offset-nya.
- **Salah kaprah umum:** (1) "Pesan hilang setelah dibaca." Tidak, hilang karena retention.
  (2) "Kafka itu RabbitMQ yang lebih cepat." Modelnya beda, jadi pertanyaan yang cocok juga beda
  (K5). (3) "Kalau satu group sudah membaca, group lain tidak kebagian." Tiap group punya offset
  sendiri. (4) "Kafka mengirim pesan ke consumer." Consumer yang menarik. Slide Week 6 menyebut
  "smart broker, dumb consumer" dan "jutaan pesan per detik". Anggap itu slogan, bukan hasil
  ukur: di lab ini satu node di laptop dan kita tidak mengukur throughput.
- **Pendalaman:** [S] `cleanup.policy=compact` menyimpan record terakhir per key, bukan semua
  record sampai retention. Dipakai untuk topik "keadaan terbaru".

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Topik `latihan-log` berisi lima pesan (offset 0 sampai 4). Kamu menjalankan consumer
  group `e`, yang belum pernah ada, **tanpa** `--from-beginning`. Sesudah ia bergabung, producer menulis
  `tujuh`. Apa yang `e` terima, dan kenapa pesan lama tidak ikut, padahal masih di disk?
- **Pertanyaan varian:** Tim ingin pesan yang lebih tua dari satu hari dibuang untuk menghemat disk.
  Apa yang diubah, dan apa dampaknya pada group yang tertinggal lebih dari sehari?
- **Kriteria tuntas:** `e` hanya menerima `tujuh` (offset 6). Group tanpa offset tersimpan memakai
  `auto.offset.reset`, bawaannya `latest`, jadi mulai dari ujung log. `--from-beginning` mengubahnya
  menjadi `earliest`, dan keduanya hanya berlaku bila group belum punya offset. Varian: perkecil
  `retention.ms` topik. Pesan yang sudah dibuang tidak bisa dibaca group yang tertinggal. Pesan itu
  terlewat, dan perilaku persisnya mengikuti `auto.offset.reset`.
- **Jawaban keliru yang lazim:** "`e` menerima semua pesan lama karena pesannya masih di disk."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kamu menulis tiga pesan ke topik 1 partisi. Group `a`
  membaca tiga pesan, lalu dijalankan sekali lagi. Group `b` membaca dari awal. Siapa menerima
  apa? Berapa lama pesan itu bertahan di disk kalau tidak ada yang membaca?
- **Perintah:**
  ```
  cd ~/labs/kafka-latihan
  kc kafka-topics.sh --create --topic latihan-log --partitions 1 --bootstrap-server kafka:9092
  printf 'satu\ndua\ntiga\n' | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic latihan-log
  kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic latihan-log --group a --from-beginning --max-messages 3 --formatter-property print.offset=true
  kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic latihan-log --group a --from-beginning --timeout-ms 6000 --formatter-property print.offset=true
  kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic latihan-log --group b --from-beginning --max-messages 3 --formatter-property print.offset=true
  kc kafka-dump-log.sh --print-data-log --files /tmp/kafka-logs/latihan-log-0/00000000000000000000.log | grep '^|'
  kc kafka-configs.sh --bootstrap-server kafka:9092 --describe --topic latihan-log --all | grep -E '^ +retention.ms'
  ```
- **Hasil diharapkan:** Group `a` pertama dan group `b`: `Offset:0 satu`, `Offset:1 dua`,
  `Offset:2 tiga`, lalu `Processed a total of 3 messages`. Group `a` kedua: `Processed a total of
  0 messages`, didahului `ERROR ... TimeoutException`. Itu hanya tanda tidak ada pesan baru dalam
  enam detik, bukan kegagalan. `kafka-dump-log` menampilkan tiga record `offset: 0`, `1`, `2`
  dengan payload `satu`, `dua`, `tiga`: pesan masih di disk setelah dua group membacanya.
  `retention.ms=604800000` (tujuh hari).
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menyebut offset terakhir yang di-commit
  group `a`, dan kenapa group `b` tidak mengubahnya (`kafka-consumer-groups.sh --describe`).
- **Studi kasus (halaman):** topik `order-events` 1 partisi, empat pesan JSON, group `stok` dan `notif`.
  `stok` dijalankan lagi dengan `--from-beginning`: 0 pesan, `describe` menunjukkan CURRENT-OFFSET 4,
  LOG-END-OFFSET 4, LAG 0. `kafka-get-offsets --time -2` memberi 0 dan `--time -1` memberi 4. Group baru
  `stok-cek` membaca keempatnya. `--reset-offsets --to-offset 2` ditolak saat group `Stable`, berhasil saat
  tidak aktif, lalu `stok` menerima offset 2 dan 3 sedangkan `notif` tetap di 4.
- **Retention:** `retention.ms` bisa diubah per topik dengan `kafka-configs.sh --alter --add-config`.
  `segment.ms` bawaan tujuh hari dan `segment.bytes` 1 GiB, jadi pembuangan terjadi per segmen tertutup,
  tidak per pesan. Dalam percobaan dengan retention 1 detik, pesan baru hilang kurang lebih 4 menit kemudian, karena broker memeriksa retention tiap 5 menit.
