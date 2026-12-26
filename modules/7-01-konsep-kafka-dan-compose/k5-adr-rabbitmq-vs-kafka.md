# K5. ADR: memilih RabbitMQ atau Kafka [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Memilih broker adalah keputusan arsitektur yang mahal diubah. Catat dengan **ADR**
  (Architecture Decision Record): satu halaman berisi konteks, keputusan, alternatif yang ditolak,
  dan konsekuensi. Keputusan yang baik bergantung pada kebutuhan, bukan pada merek. Kafka tidak
  "lebih baik" dari RabbitMQ. Keduanya menjawab pertanyaan yang berbeda.
- **Mekanisme:** Bandingkan pada enam dimensi, dengan bukti dari lab bila ada:

  | Dimensi | RabbitMQ (queue) | Kafka (commit log) |
  |---|---|---|
  | Model pesan | broker menghapus pesan setelah di-ack | pesan tetap sampai retention (K1) |
  | Replay | tidak bawaan untuk queue biasa | geser offset group (hands-on) |
  | Urutan | per queue dengan satu consumer | per partisi, lewat key (K2) |
  | Konsumsi | broker mendorong ke consumer, ada routing, prioritas, TTL per pesan | consumer menarik, banyak group independen |
  | Skala | tambah consumer pada queue. `TODO(verify)`: batas pada beban sangat besar | tambah partisi dan consumer. `TODO(verify)`: angka throughput perlu diukur |
  | Operasional | sederhana untuk satu node | lebih banyak konsep (partisi, offset, KRaft), tim wajib memahaminya |

  `TODO(verify)`: RabbitMQ juga punya tipe Streams yang berbentuk log. ADR tim sebaiknya
  menyebutnya bila relevan. Lab ini tidak menjalankan RabbitMQ: isi kolomnya
  berasal dari dokumentasi, bukan dari ukuran kita. Tandai begitu di ADR-mu.
- **Analogi:** Memilih broker itu seperti memilih antara kotak surat dan arsip kantor. Kotak surat
  mengantar lalu kosong. Arsip menyimpan dan boleh dibaca ulang siapa pun. Analogi ini berhenti di
  kerumitan: arsip butuh petugas yang paham sistem pengarsipannya, dan tim kecil sering kehabisan
  waktu untuk itu.
- **Contoh konkret:** Hands-on: replay lewat reset offset. Lab: ADR untuk event checkout.
- **Salah kaprah umum:** (1) "Kafka itu lebih modern, jadi pilih Kafka." Tanpa kebutuhan replay,
  fan-out, atau volume, biayanya tidak terbayar. (2) "ADR itu dokumen setelah semuanya jadi."
  ADR ditulis **sebelum** membangun, dan diubah statusnya kalau keputusan berganti. (3) "ADR
  harus menang debat." ADR mencatat alasan dan batas kapan keputusan itu menjadi salah.
  (4) "Cukup tulis pro dan kontra." Tanpa konteks (volume, tim, SLA), daftar itu tidak bisa
  dipakai memutuskan.
- **Pendalaman:** [S] Kombinasi: sebagian tim memakai keduanya (queue untuk tugas, log untuk
  event). [B] Pulsar, NATS, dan layanan terkelola cloud.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Event `OrderCreated` dibaca oleh tiga service (pembayaran, stok, notifikasi).
  Setelah rilis, bug di service stok baru ketahuan tiga jam kemudian. Mana dari dua broker yang
  memberimu jalan memperbaiki datanya tanpa meminta checkout mengirim ulang, dan kenapa?
- **Pertanyaan varian:** Aplikasi lain mengirim 50 job email per detik, tiap job butuh TTL
  sendiri dan sebagian berprioritas tinggi. Kafka atau RabbitMQ, dan apa alasannya?
- **Kriteria tuntas:** Kafka: record masih ada, geser offset group stok ke sebelum rilis dan
  proses ulang (dengan catatan: consumer harus idempoten, 7-05, dan retention belum lewat). Varian:
  cenderung RabbitMQ karena routing, prioritas, dan TTL per pesan adalah fitur queue, sedangkan
  replay tidak dibutuhkan. Jawaban lain boleh asal beralasan dan menyebut apa yang dikorbankan.
- **Jawaban keliru yang lazim:** "Kafka karena lebih cepat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Group `a` sudah membaca tiga pesan di `latihan-log`
  (K1). Apa yang kamu ubah supaya group itu membacanya lagi, dan apa yang terjadi pada group
  `b`?
- **Perintah:**
  ```
  cd ~/labs/kafka-latihan
  kc kafka-topics.sh --create --topic latihan-log --partitions 1 --bootstrap-server kafka:9092
  printf 'satu\ndua\ntiga\n' | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic latihan-log
  kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic latihan-log --group a --from-beginning --max-messages 3
  kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic latihan-log --group b --from-beginning --max-messages 3
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group a
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --group a --topic latihan-log --reset-offsets --to-earliest --dry-run
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --group a --topic latihan-log --reset-offsets --to-earliest --execute
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group a
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group b
  ```
  Empat baris pertama menyiapkan data. Lewati kalau `latihan-log` dan group `a`, `b` dari K1 masih
  ada (belum `down`).
- **Hasil diharapkan:** Sebelum reset: `LAG 0`, `CURRENT-OFFSET 3`. `--dry-run` hanya mencetak
  `NEW-OFFSET 0` tanpa mengubah apa pun. Sesudah `--execute`: `CURRENT-OFFSET 0`, `LAG 3`. Group
  `b` tetap `CURRENT-OFFSET 3`. Reset hanya jalan saat group tidak punya consumer aktif, kalau tidak:
  `Assignments can only be reset if the group 'a' is inactive`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menulis satu kalimat ADR yang memakai
  hasil ini sebagai alasan, beserta syarat yang harus dipenuhi consumer-nya.
- **Studi kasus (halaman):** topic `order-events-ret` dengan `retention.ms=1000` dan `segment.ms=1000`
  (percepatan lab). Enam record (offset 0-5) hilang kurang lebih empat menit setelah batas
  (`log.retention.check.interval.ms=300000`): `get-offsets --time -2` dan `-1` sama-sama `6`. Group `stok`
  (offset 4, LAG 2 yang menyesatkan): `--reset-offsets --to-earliest --dry-run` memberi `NEW-OFFSET 6`, group baru
  dari awal menerima 0 record, dan group `stok` yang dijalankan lagi melompat ke 7 (latest) tanpa error.
  Syarat replay masuk ke ADR bagian "Kapan keputusan ini salah". Waktu hilang persis tetap "kurang lebih".
