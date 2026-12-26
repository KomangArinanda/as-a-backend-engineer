# K2. ADR kesiapan event-driven: apa yang dijamin, apa yang tidak, dan rencana pulih [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** ADR kesiapan menjawab satu pertanyaan sebelum sistem event-driven dipercaya di produksi: **dalam keadaan
  gagal, apa yang pasti, apa yang mungkin, dan apa yang kamu lakukan bila salah**. Ini bukan ringkasan fitur. Tiap
  jaminan harus punya bukti yang bisa dijalankan ulang, dan tiap hal yang tidak dijamin ditulis terang-terangan. Kafka
  tidak memberi "sekali saja" ke efek bisnismu. Jaminan itu hasil susunan beberapa bagian, dan ADR mencatat susunannya.
- **Mekanisme:** Enam bagian, dalam urutan ini. (1) **Konteks dan ruang lingkup:** alur mana yang dinilai. (2) **Dijamin,
  dengan bukti:** pernyataan sempit, mis. "event untuk order yang commit terbit minimal sekali (outbox, 7-09)", "efek
  bisnis terjadi sekali dalam retensi dedup (7-05)", "urutan per order terjaga selama jumlah partisi tetap (7-02)",
  masing-masing dengan perintah buktinya. (3) **Tidak dijamin:** duplikat di topik, urutan lintas order, urutan setelah
  partisi bertambah, efek non-database (HTTP, email), replay lebih tua dari retensi dedup. (4) **Batas at-least-once:**
  jendela duplikat (commit sampai ack, kegagalan menandai outbox, replay) dan kenapa jendela itu aman karena dedup
  dengan `UNIQUE` dalam satu transaksi. (5) **Rencana rollback dan replay:** langkah berurutan (hentikan group,
  `--reset-offsets --dry-run`, `--execute`, nyalakan; broker **menolak** reset, `--dry-run` sekalipun, selama group tidak
  `Empty`: `Error: Assignments can only be reset if the group 'g-cp' is inactive`), batasnya (retensi topik, retensi dedup), cara menangani DLQ
  (triase, redrive). (6) **Observabilitas dan risiko yang diterima:** metrik, ambang alert lag dengan hitungannya, siapa
  dipanggil, dan daftar utang (perbaikan yang ditunda, alasan, tenggat). Tambahkan **alternatif ditolak** (mis. exactly-once
  transaksional Kafka) dan **konsekuensi**.
- **Analogi:** Surat jaminan kualitas pada sebuah produk: ia tidak bilang "tidak akan rusak", ia bilang rusak dalam
  kondisi apa yang diganti dan bagaimana klaimnya. Analogi ini berhenti di satu titik: jaminan produk bisa diklaim
  setelah rusak, sedangkan jaminan event harus dibuktikan **sebelum** rusak dengan mematikan sesuatu sengaja.
- **Contoh konkret:** Satu baris tabel "Dijamin" yang baik: `Efek fulfillment untuk satu eventId terjadi paling banyak
  satu kali dalam 7 hari | bukti: kirim dua salinan eventId sama (/kirim-ganda), hitung baris fulfillment = 1 | batas:
  replay lebih tua dari retensi dedup`. Baris yang buruk: "Sistem exactly-once."
- **Salah kaprah umum:** (1) "ADR dinilai dari panjangnya." Yang dinilai: tiap klaim punya bukti dan batas. (2) "Kalau
  at-least-once, berarti tidak ada duplikat." Justru duplikat itu yang dijamin mungkin ada. (3) "Rollback itu deploy ulang
  versi lama." Event yang sudah diproses tidak ikut mundur: butuh rencana untuk efek dan offset. (4) "Bug yang ditunda
  tidak perlu ditulis." Utang tanpa catatan menjadi insiden berikutnya. (5) "Exactly-once Kafka menggantikan dedup."
  Ia menjamin dalam ruang lingkup transaksi Kafka (`TODO(verify)`), bukan ke database dan layanan luar.
- **Pendalaman:** [S] Tambah bagian "uji kesiapan" berisi skrip yang menjalankan ulang semua bukti (seperti `uji.sh`).
  [B] Tinjau ADR setiap kuartal atau tiap perubahan key, jumlah partisi, atau consumer group.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu menulis di ADR: "Layanan checkout exactly-once karena memakai Kafka dan transaksi database."
  Sebutkan tiga hal yang salah atau tidak terbukti pada kalimat itu, dan tulis ulang sebagai tiga klaim sempit yang
  masing-masing punya bukti.
- **Pertanyaan varian:** Tim ingin me-replay event tiga hari terakhir setelah bug perhitungan diperbaiki. Retensi topik
  tujuh hari, retensi dedup dua hari. Apa yang terjadi, dan di bagian ADR mana batas ini seharusnya ditulis?
- **Kriteria tuntas:** Tiga yang salah: (1) Kafka memberi at-least-once ke consumer, bukan exactly-once ke efek bisnis.
  (2) Transaksi database tidak mencakup Kafka: dual-write tanpa outbox bisa hilang atau bohong (7-09). (3) Tanpa dedup
  `UNIQUE` dalam transaksi yang sama dan ack sesudah commit, duplikat menjadi efek ganda (7-05). Klaim sempit: event
  terbit minimal sekali (outbox, bukti: crash sesudah commit), efek sekali dalam retensi dedup (bukti: dua salinan,
  satu baris), urutan per order selama partisi tetap (bukti: partisi per order). Varian: event yang lebih tua dari dua
  hari efeknya terjadi **dua kali** karena dedup sudah melupakannya (7-05 K5, 7-06 K6). Batas itu masuk bagian "Tidak
  dijamin" dan "Rencana replay": replay dibatasi dua hari, atau retensi dedup dinaikkan dulu.
- **Jawaban keliru yang lazim:** "Aman, karena dedup ada." Tanpa menyebut retensinya.

## Hands-on
Mengumpulkan fakta yang akan masuk ADR dari sistem yang berjalan (bukan dari ingatan). Aplikasi awal, belum diperbaiki.
- **Prediksi (pertanyaan ke mentee):** Berapa retensi topik `lab-cp-orders` dan `min.insync.replicas`? Apa yang dicetak
  `--reset-offsets --dry-run` pada group yang tidak aktif, dan apakah ia mengubah sesuatu?
- **Perintah:**
  ```
  . $A/bantu.sh
  ulang; nyala > /dev/null
  for i in 1 2 3; do api "/pesan?id=k-$i" -X POST > /dev/null; done
  sleep 4; mati
  kc kafka-topics.sh --describe --topic lab-cp-orders --bootstrap-server kafka:9092 | head -1
  kc kafka-configs.sh --describe --topic lab-cp-orders --all --bootstrap-server kafka:9092 | grep -E '^  (retention.ms|min.insync.replicas)=' | cut -d' ' -f3
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group g-cp --state
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --group g-cp --topic lab-cp-orders --reset-offsets --to-earliest --dry-run
  ```
- **Hasil diharapkan:** `PartitionCount: 3 ReplicationFactor: 1`, `min.insync.replicas=1`, `retention.ms=604800000` (tujuh
  hari, nilai bawaan broker, bisa berbeda di brokermu). Group `g-cp` berstatus `Empty` dengan `0` anggota. `--dry-run`
  mencetak tabel `NEW-OFFSET` `0` untuk tiap partisi dan **tidak mengubah apa pun** (cek dengan `lag`: `CURRENT-OFFSET`
  tetap). Dengan aplikasi hidup, `--reset-offsets` (`--dry-run` maupun `--execute`) ditolak dan offset tidak berubah. Sesudah aplikasi
  mati, `--execute` menaikkan lag kembali ke jumlah record (3 order: lag 1 per partisi). Satu catatan: replikasi `1` berarti tidak ada kegagalan broker yang bisa dijamin di lab ini. Tulis itu di ADR
  sebagai batas lingkungan, bukan sebagai jaminan produksi.
- **Gerbang 2:** Kalau mentee menyimpulkan "replay aman karena `--dry-run` tidak mengubah apa pun": minta ia membedakan
  perintah itu dengan `--execute`, dan menjelaskan apa yang melindungi efek bisnis saat consumer menyala lagi.
