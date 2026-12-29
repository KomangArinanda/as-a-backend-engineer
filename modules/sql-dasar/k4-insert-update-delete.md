# K4. INSERT, UPDATE, DELETE yang aman [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `INSERT` menambah baris, `UPDATE` mengubah nilai, `DELETE` menghapus baris. Agar aman, periksa dahulu baris sasaran dan kerjakan di dalam transaksi.
- **Mekanisme:** `UPDATE` dan `DELETE` berlaku pada semua baris yang lolos `WHERE`; tanpa `WHERE`, semua baris. `BEGIN` membuka transaksi, `COMMIT` menyimpan, `ROLLBACK` membatalkan. Sebelum `COMMIT`, sesi lain belum melihat perubahan. Angka pada `UPDATE 1` adalah jumlah baris terdampak.
- **Analogi:** Menulis konsep surat sebelum dikirim: masih bisa diperbaiki sampai dikirim. Analogi berhenti di sini: baris yang sedang diubah juga tertahan bagi orang lain sampai transaksi selesai.
- **Contoh konkret:** `SELECT` dengan `WHERE` yang sama, `BEGIN`, `UPDATE`, baca angkanya, periksa, `COMMIT`.
- **Salah kaprah umum:** (1) "Ada tombol undo sesudah perintah." Tanpa `BEGIN`, perubahan langsung tersimpan. (2) "`ROLLBACK` bisa dipakai sesudah `COMMIT`."
- **Pendalaman:** [S] Sesudah galat di dalam transaksi, prompt menjadi `idplab=!#` dan hanya `ROLLBACK` yang diterima.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Di dalam satu transaksi Anda menjalankan `UPDATE` pertama dengan benar (`UPDATE 1`), lalu `UPDATE` kedua yang keliru (`UPDATE 5`). Anda ingin menyimpan yang pertama saja. Apa yang terjadi bila Anda mengetik `ROLLBACK;`, dan apa langkah Anda?
- **Pertanyaan varian:** Anda mengetik `BEGIN;`, mengubah stok, lalu menutup `psql` tanpa `COMMIT`. Bagaimana data saat Anda masuk lagi, dan mengapa?
- **Kriteria tuntas:** `ROLLBACK` membatalkan seluruh transaksi, termasuk perubahan pertama; sesudahnya `BEGIN` lagi, ulangi yang pertama, perbaiki `WHERE` yang kedua, periksa, lalu `COMMIT`. Varian: perubahan batal karena tidak pernah di-`COMMIT`.
- **Jawaban keliru yang lazim:** "`ROLLBACK` hanya membatalkan perintah terakhir."

## Hands-on
Di dalam `psql` (lihat Persiapan di `index.md`).
- **Prediksi (pertanyaan ke mentee):** `UPDATE produk SET stok = stok + 5 WHERE kategori = 'Minuman';` mencetak angka berapa?
- **Perintah:**
  ```sql
  BEGIN;
  INSERT INTO produk (nama, kategori, harga, stok) VALUES ('Penggaris', 'Alat Tulis', 5000, 40);
  UPDATE produk SET stok = 35 WHERE nama = 'Penggaris';
  DELETE FROM produk WHERE nama = 'Penggaris';
  ROLLBACK;
  BEGIN;
  UPDATE produk SET harga = harga + 1000 WHERE nama LIKE 'Buku%';
  ROLLBACK;
  DELETE FROM produk WHERE id = 1;
  BEGIN;
  UPDATE produk SET stok = stok + 5 WHERE kategori = 'Minuman';
  ROLLBACK;
  ```
- **Hasil diharapkan:** `INSERT 0 1`, `UPDATE 1`, `DELETE 1`; lalu `UPDATE 2`; perintah terakhir ditolak (`violates foreign key constraint`) karena produk itu masih dipakai di `item_pesanan`; `UPDATE` terakhir mencetak `UPDATE 2`.
- **Gerbang 2:** Mentee membaca angka terdampak sebelum memutuskan `COMMIT` atau `ROLLBACK`.
