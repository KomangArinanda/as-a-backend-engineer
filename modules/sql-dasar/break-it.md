# Break-it

Jalankan skill `preflight` (kategori Break-it) dulu. Hanya di database latihan modul ini. Pastikan tugas
mandiri sudah lolos review hasil. Jangan minta mentee membaca berkas SQL skenario sebelum gejalanya terlihat.

## Skenario 1: "Harga semua barang jadi sama"
- **Prasyarat:** database menyala, mentee berada di `~/labs/db/sql-dasar`.
- **Sabotase (perintah):** di terminal:
  ```
  cp <path-repo>/modules/sql-dasar/aset/tugas-rekan.sql sql/
  ```
  Lalu di `psql` (sesi A), ceritakan: "Rekan Anda diminta mengubah harga Pulpen menjadi 5000 dan menitipkan
  skripnya."
  ```
  \i /sql/tugas-rekan.sql
  SELECT id, nama, harga FROM produk ORDER BY id;
  ```
- **Gejala:** seluruh 8 produk berharga 5000.
- **Petunjuk 1 (penuntun):** Baca baris keluaran sesudah `BEGIN`. Berapa baris yang berubah?
- **Petunjuk 2 (arah):** Lihat prompt Anda. Buka terminal kedua, masuk `psql` (sesi B), dan lihat harga di
  sana. Apa beda kedua sesi?
- **Akar masalah:** `UPDATE` tanpa `WHERE` mengenai semua baris. Perubahan masih di dalam transaksi yang
  terbuka (prompt `idplab=*#`), sehingga sesi lain masih melihat harga lama.
- **Perbaikan benar:** di sesi A ketik `ROLLBACK;` dan periksa. Lalu ubah hanya Pulpen:
  ```
  BEGIN;
  UPDATE produk SET harga = 5000 WHERE id = 1;
  SELECT id, nama, harga FROM produk ORDER BY id;
  ```
  Harus `UPDATE 1` dan hanya Pulpen yang berubah. **Bukan perbaikan:** `COMMIT`, lalu mengetik ulang harga
  satu per satu dari ingatan.
- **Pemulihan lab:** `ROLLBACK;` (contoh perbaikan tidak disimpan agar data tetap sama dengan hasil lab).
- **Pengamatan tambahan:** sebelum `ROLLBACK` pertama, di sesi B jalankan `SET lock_timeout = '2s';` lalu
  `UPDATE produk SET stok = stok WHERE id = 1;`. Hasilnya `canceling statement due to lock timeout`:
  baris itu masih ditahan sesi A.
- **Pertanyaan pencegahan:** "Langkah apa yang Anda lakukan sebelum dan sesudah setiap `UPDATE`?"

## Skenario 2: "Laporan penjualan terlalu besar"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):** di terminal:
  ```
  cp <path-repo>/modules/sql-dasar/aset/laporan.sql sql/
  ```
  Di `psql`:
  ```
  \i /sql/laporan.sql
  ```
  Ceritakan: "Bendahara bilang uang yang benar-benar diterima tidak sebanyak angka ini."
- **Gejala:** `total_penjualan` bernilai `299000`; query tidak galat.
- **Petunjuk 1 (penuntun):** Hitung total barang untuk pesanan lunas **tanpa** tabel pembayaran. Sama?
- **Petunjuk 2 (arah):** Ganti `sum(...)` dengan `SELECT p.id, i.id, b.id, ...` untuk pesanan 2 saja. Berapa
  baris, dan apa yang berulang?
- **Akar masalah:** satu pesanan bisa punya beberapa baris item dan beberapa baris pembayaran. `JOIN` ke
  keduanya memasangkan setiap item dengan setiap pembayaran, sehingga subtotal item dihitung berulang.
- **Perbaikan benar:** jangan gabungkan `pembayaran` hanya untuk menyaring, dan jumlahkan dari satu jenis
  baris saja:
  ```sql
  SELECT sum(i.jumlah * i.harga_satuan) AS total_penjualan
  FROM pesanan p
  JOIN item_pesanan i ON i.pesanan_id = p.id
  WHERE p.status = 'lunas'
    AND p.id IN (SELECT pesanan_id FROM pembayaran);
  ```
  `IN (SELECT ...)` berarti "`id`-nya ada di daftar hasil query di dalam kurung". Hasil `190000`, sama
  dengan `sum(nominal)` pembayaran pesanan lunas. Menjumlahkan `nominal` juga sah bila yang ditanyakan uang
  diterima. **Bukan perbaikan:** `DISTINCT` di dalam `sum` (dua subtotal yang kebetulan sama akan hilang),
  atau membagi angka.
- **Pemulihan lab:** tidak ada data yang berubah. Boleh `rm sql/tugas-rekan.sql sql/laporan.sql`.
- **Pertanyaan pencegahan:** "Bagaimana Anda memeriksa bahwa sebuah `JOIN` tidak menambah baris yang
  dijumlahkan?"
