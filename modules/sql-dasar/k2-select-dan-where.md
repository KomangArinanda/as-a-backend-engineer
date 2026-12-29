# K2. SELECT dan WHERE [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `SELECT` memilih kolom yang ditampilkan dari sebuah tabel; `WHERE` memilih baris yang ditampilkan. Keduanya tidak mengubah data.
- **Mekanisme:** `FROM` menentukan tabel, `WHERE` menguji syarat pada setiap baris, lalu `SELECT` menampilkan kolom dari baris yang lolos. Teks ditulis dengan tanda kutip tunggal. `AND` mensyaratkan keduanya, `OR` salah satu, dan `AND` dikerjakan lebih dulu kecuali diberi kurung.
- **Analogi:** Meminta petugas arsip mengambil berkas dengan ciri tertentu, lalu hanya membacakan bagian yang Anda minta. Analogi berhenti di sini: database tidak menebak maksud Anda dari ejaan yang mirip.
- **Contoh konkret:** `SELECT nama, harga FROM produk WHERE harga < 10000;` menampilkan 4 baris.
- **Salah kaprah umum:** (1) "Huruf besar tidak penting." Di dalam teks, `'alat tulis'` berbeda dari `'Alat Tulis'`. (2) "Kutip ganda sama dengan kutip tunggal." Kutip ganda menunjuk nama kolom.
- **Pendalaman:** [S] `LIKE 'Buku%'` cocok dengan teks berawalan `Buku`; `%` berarti teks apa pun.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Pembeli mencari produk berharga di antara 5000 dan 10000. Rekan Anda menulis `WHERE harga > 5000 OR harga < 10000` dan semua produk muncul. Mengapa?
- **Pertanyaan varian:** Query `WHERE kategori = 'Minuman' AND kategori = 'Pakaian'` tidak menghasilkan apa pun, padahal keduanya ada. Mengapa?
- **Kriteria tuntas:** `OR` cukup dengan salah satu syarat benar, dan setiap harga memenuhi salah satunya; yang dimaksud `AND`. Varian: syarat diuji per baris, satu baris hanya punya satu kategori; yang dimaksud `OR`.
- **Jawaban keliru yang lazim:** "`OR` dan `AND` sama saja dengan bahasa sehari-hari."

## Hands-on
Di dalam `psql` (lihat Persiapan di `index.md`).
- **Prediksi (pertanyaan ke mentee):** `WHERE harga <= 4000` menghasilkan produk mana saja?
- **Perintah:**
  ```sql
  SELECT * FROM produk;
  SELECT nama, harga FROM produk WHERE harga < 10000;
  SELECT nama, stok FROM produk WHERE kategori = 'Minuman' AND stok > 100;
  SELECT nama FROM produk WHERE nama LIKE 'Buku%';
  SELECT nama FROM produk WHERE kategori = 'alat tulis';
  SELECT nama, harga FROM produk WHERE harga <= 4000;
  ```
- **Hasil diharapkan:** 8 baris; lalu Pulpen, Buku Gambar, Air Mineral, Stiker Kampus; lalu Air Mineral (200); lalu Buku Catatan dan Buku Gambar; lalu `(0 rows)`; terakhir Pulpen, Air Mineral, Stiker Kampus.
- **Gerbang 2:** Mentee menjelaskan bahwa `0 rows` bukan galat: tidak ada baris yang memenuhi syarat.
