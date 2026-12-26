# K1. Duplikasi di at-least-once dan efek ganda [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Consumer yang commit offset sesudah memproses (7-04 K3) menjamin **at-least-once**: record tidak
  hilang, tetapi bisa datang lagi. Kalau efeknya menambah sesuatu (baris, saldo, stok, pengiriman), pengiriman
  kedua menambahnya dua kali. Duplikat bukan bug Kafka. Itu harga dari tidak menghilangkan record.
  **Idempotent** berarti memproses pesan yang sama sekali atau sepuluh kali menghasilkan keadaan akhir yang sama.
- **Mekanisme:** Empat sumber duplikat. (1) Crash atau `kill` di antara selesai proses dan commit offset, yang
  kamu lihat di 7-04. (2) Rebalance: consumer lama kehilangan partisi (`lost`, 7-04 K4) padahal masih memproses,
  consumer baru membaca ulang dari offset terakhir yang ter-commit. (3) Producer mengirim event dua kali: retry
  tanpa `enable.idempotence` (7-03), dua pemanggil, atau job yang di-replay. Salinan bisa mendarat di partisi
  berbeda, jadi dua consumer memprosesnya bersamaan (K4). (4) Operator mengulang dari awal
  (`--reset-offsets`) atau me-redrive event dari DLQ (7-06). `acknowledge()` tidak menolong: ia hanya memperkecil
  jendelanya. Jendela itu tetap ada selama commit ke database dan commit ke Kafka adalah dua langkah terpisah.
- **Analogi:** Kasir mencatat pembayaran di buku, lalu mencoret daftar antrean. Listrik mati di antara dua langkah
  itu. Kasir baru melihat antrean masih berisi nama itu dan mencatat pembayaran sekali lagi. Analogi ini berhenti
  di satu titik: buku kasir tidak punya cara menolak baris kedua kecuali kita membuatnya (K2).
- **Contoh konkret:** 20 order, mati paksa pada order ke-7 sesudah commit database, sebelum `acknowledge()`.
  Offset ter-commit 6. Restart: order ke-7 diproses lagi. Tabel `fulfillment` berisi 21 baris untuk 20 order,
  `total_amount=427000` padahal seharusnya `410000`. Selisih `17000` adalah uang order ke-7 yang dihitung dua kali.
- **Salah kaprah umum:** (1) "Kafka exactly-once, jadi consumer tidak perlu apa-apa." Jaminan exactly-once
  Kafka berlaku di dalam Kafka (read-process-write antar topik lewat transaksi). Database-mu di luar itu. (2) "Ack
  manual menghilangkan duplikat." Ia mengecilkan jendela. (3) "Duplikat cuma muncul saat crash." Rebalance, producer
  ganda, dan replay operator juga menghasilkannya. (4) "Kalau jarang terjadi, abaikan." Pada pembayaran, satu
  kejadian per bulan tetap uang pelanggan.
- **Pendalaman:** [S] Exactly-once di Kafka (`transactional.id`, `isolation.level=read_committed`) berguna untuk
  topik ke topik. Sisi database tetap butuh dedup. [B] Mengapa `enable.idempotence` di producer tidak menggantikan
  dedup di consumer: ia hanya mencegah duplikat akibat retry satu sesi producer ke satu partisi (7-03).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Consumer `fulfillment` menulis satu baris per order lalu `acknowledge()`. Finance menemukan 3 order
  dengan 2 baris setelah rolling deploy, dan tidak ada error di log. Dari mana duplikat itu datang, dan kenapa
  `acknowledge()` sesudah commit tidak mencegahnya?
- **Pertanyaan varian:** Tim memindahkan `acknowledge()` ke sebelum proses "supaya tidak ada duplikat". Apa yang
  berubah pada duplikat, dan apa yang diganti dengannya?
- **Kriteria tuntas:** Pod dimatikan di antara commit database dan commit offset (atau rebalance mencabut partisi
  pada saat itu), jadi offset lama dibaca ulang. `acknowledge()` hanya mengecilkan jendela, karena dua commit
  tidak bisa atomik. Varian: duplikat hilang tetapi diganti kehilangan record (at-most-once, 7-04 K3), yang untuk
  uang lebih buruk. Jalan keluarnya membuat pemrosesan idempotent (K2).
- **Jawaban keliru yang lazim:** "Naikkan `ack-mode` ke `RECORD` supaya tidak ada duplikat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Consumer tanpa dedup (`--lab.dedup=tanpa`) dimatikan paksa pada record ke-7
  dari 20, sesudah commit database. Berapa baris `fulfillment` dan berapa `total_amount` setelah restart? Lalu
  bagaimana kalau matinya sebelum commit database (`--lab.crash-titik=sebelum`)? Dan kalau 5 order dikirim 2 kali?
- **Perintah:** (tiap `crash.sh` kurang lebih 40 detik)
  ```
  cd ~/labs/spring/7-05
  nyala > /dev/null; mati    # kompilasi
  sh $A/crash.sh k1 --lab.dedup=tanpa
  sh $A/crash.sh k1b --lab.dedup=tanpa --lab.crash-titik=sebelum
  buat lab-k1c 1; nyala > /dev/null; kosong; ganda lab-k1c 5 2; mati
  nyala --lab.konsumen=true --lab.topik=lab-k1c --lab.group=g-k1c --lab.dedup=tanpa > /dev/null; sleep 8; hasil; mati
  ```
- **Hasil diharapkan:** Run pertama: `ganda=1`, `fulfillment=21 order_unik=20 total_amount=427000`. Run kedua:
  `ganda=0`, `fulfillment=20 total_amount=410000` (transaksi database ikut dibatalkan, jadi tidak ada efek setengah).
  Run ketiga: `dikirim=10`, `fulfillment=10 order_unik=5`. Kolom `ganda` dari `hitung` menghitung pengiriman yang
  selesai, bukan efek. Efek yang sebenarnya dibaca dari database.
- **Gerbang 2:** Kalau mentee memprediksi 20 baris pada run pertama: minta ia membaca `offset ter-commit` dan
  menjelaskan ke mana order ketujuh pergi setelah restart. Kalau ia mengira `sebelum` juga menggandakan: minta ia
  menjelaskan apa yang terjadi pada baris `fulfillment` yang sudah ditulis di dalam transaksi yang belum commit.
