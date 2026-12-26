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
- **Studi kasus (halaman):** tabel efek dibaca dengan `GROUP BY order_id HAVING count(*) > 1`: hanya `o-00007` punya
  dua baris (masing-masing 17000, jumlah 34000). `crash.sh` mencetak `diproses=7`, `offset ter-commit: 6 dari 20`,
  dan `total=21 unik=20 ganda=1`. Pengiriman ganda satu itu tetap ada dengan `--lab.dedup=unique` (`ganda=1`),
  tetapi `fulfillment=20 total_amount=410000 dedup=20`. Tanpa `ERROR` di log pada semua percobaan.
- **Salah kaprah umum:** (1) "Kafka exactly-once, jadi consumer tidak perlu apa-apa." Jaminan exactly-once
  Kafka berlaku di dalam Kafka (read-process-write antar topik lewat transaksi). Database-mu di luar itu. (2) "Ack
  manual menghilangkan duplikat." Ia mengecilkan jendela. (3) "Duplikat cuma muncul saat crash." Rebalance, producer
  ganda, dan replay operator juga menghasilkannya. (4) "Kalau jarang terjadi, abaikan." Pada pembayaran, satu
  kejadian per bulan tetap uang pelanggan.
- **Pendalaman:** [S] Exactly-once di Kafka (`transactional.id`, `isolation.level=read_committed`) berguna untuk
  topik ke topik. Sisi database tetap butuh dedup. [B] Mengapa `enable.idempotence` di producer tidak menggantikan
  dedup di consumer: ia hanya mencegah duplikat akibat retry satu sesi producer ke satu partisi (7-03).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim menyalakan `enable.idempotence` di producer dan menyimpulkan consumer tidak perlu dedup.
  Sebulan kemudian, sesudah operator me-reset offset group untuk memperbaiki laporan, 40 order punya dua baris
  `fulfillment`. Tidak ada crash dan tidak ada `ERROR`. Dari mana duplikat itu datang, kenapa `enable.idempotence`
  tidak mencegahnya, dan sebutkan dua sumber duplikat lain yang juga tidak tertutup olehnya?
- **Pertanyaan varian:** `ack-mode` diubah dari `manual_immediate` ke `batch` (offset di-commit sekali per
  `poll`, 10 record). Pod mati sesudah commit database untuk record ke-8. Berapa record yang kembali, dan apa
  bedanya dengan ack per record? `TODO(verify)`: belum dijalankan di lab.
- **Kriteria tuntas:** Reset offset membuat consumer membaca ulang record yang sudah pernah diproses. Idempotence
  producer hanya mencegah duplikat dari retry satu sesi producer ke satu partisi, jadi tidak menyentuh pembacaan
  ulang di sisi consumer. Dua sumber lain: crash di antara commit database dan commit offset, rebalance
  (`lost`), atau redrive DLQ. Jalan keluarnya membuat pemrosesan idempotent (K2), bukan memindah ack (itu
  menukar duplikat dengan kehilangan, 7-04 K3). Varian: delapan record yang sudah commit kembali (offset
  baru maju sesudah seluruh batch), per record hanya satu: jendela melebar menjadi satu `poll`, duplikat tetap ada.
- **Jawaban keliru yang lazim:** "Naikkan `ack-mode` ke `RECORD` supaya tidak ada duplikat." Atau: "`enable.idempotence` membuat seluruh pipeline exactly-once."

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
