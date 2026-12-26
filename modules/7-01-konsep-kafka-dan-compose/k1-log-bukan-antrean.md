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
  ke belakang, dan consumer yang punya bug bisa diulang setelah diperbaiki.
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
- **Pertanyaan:** Tiga pesan sudah dibaca group `a`. Group `a` menjalankan consumer lagi dengan
  `--from-beginning`. Apa yang ia terima, dan kenapa? Lalu group `b` yang baru?
- **Pertanyaan varian:** Consumer di production punya bug dan salah memproses pesan kemarin sore.
  Bug sudah diperbaiki. Apa yang membuat Kafka bisa memperbaiki data itu, dan apa batasnya?
- **Kriteria tuntas:** Group `a` tidak menerima apa pun karena offset-nya sudah di akhir
  (`--from-beginning` hanya berlaku bila group belum punya offset). Group `b` menerima ketiganya,
  karena pesan tidak dihapus dan offset dicatat per group. Varian: geser offset group ke awal atau
  ke waktu tertentu (replay). Batasnya retention: pesan yang sudah dibuang tidak bisa diputar
  ulang, dan efek samping yang sudah terjadi (email terkirim) tidak ikut mundur.
- **Jawaban keliru yang lazim:** "Group `a` menerima semuanya lagi karena `--from-beginning`."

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
