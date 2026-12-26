# K1. EXPLAIN vs EXPLAIN ANALYZE: tebakan vs kenyataan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Sebelum menjalankan query, PostgreSQL membuat **plan**: urutan
  langkah yang ia pilih. `EXPLAIN` hanya menampilkan plan itu beserta
  **estimasi** (perkiraan biaya dan jumlah baris), tanpa menjalankan query.
  `EXPLAIN ANALYZE` **benar-benar menjalankan** query, lalu menambahkan angka
  nyata di samping estimasi. Karena itu `ANALYZE` di sini bukan perintah
  `ANALYZE` biasa (K5). Ini opsi `EXPLAIN` yang artinya "jalankan sungguhan".
- **Mekanisme:** `EXPLAIN` cepat dan aman, tetapi semua angkanya tebakan.
  `EXPLAIN (ANALYZE, BUFFERS)` menjalankan query, mengukur waktu per node,
  dan menghitung blok yang dibaca (K4). Untuk `SELECT`, itu aman: hasilnya
  dibuang, tidak ada yang berubah. Untuk `INSERT`, `UPDATE`, `DELETE`, query
  **ikut berubah menjadi kenyataan**: baris terhapus, kolom terubah, dan
  perubahannya permanen begitu kamu tidak membungkusnya. Cara aman: buka
  transaksi, jalankan, lalu batalkan: `BEGIN; EXPLAIN ANALYZE ...; ROLLBACK;`.
  Atau pakai `EXPLAIN` tanpa `ANALYZE` kalau cukup melihat plan. Query yang
  lambat tetap lambat saat di-`ANALYZE`: kamu menunggu selama query itu
  berjalan. Rollback pun tidak membatalkan efek di luar database (email
  terkirim, panggilan ke layanan lain), jadi jangan pernah `ANALYZE` fungsi
  yang punya efek samping seperti itu. Kebiasaan yang baik: ketik `EXPLAIN`
  dulu, baca plan, baru putuskan perlu `ANALYZE` atau tidak.
- **Analogi:** `EXPLAIN` seperti aplikasi peta yang menampilkan rute dan
  perkiraan waktu sebelum kamu berangkat. `EXPLAIN ANALYZE` seperti benar-benar
  menyetir lalu membaca catatan perjalanan. Analogi ini berhenti di satu titik:
  menyetir tidak mengubah jalan, sedangkan meng-`ANALYZE` sebuah `DELETE`
  mengubah isi tabel.
- **Salah kaprah umum:** (1) "`EXPLAIN ANALYZE` hanya menganalisis, tidak
  menjalankan." Menjalankan, dan `DELETE`-nya benar-benar menghapus. (2)
  "`ROLLBACK` membatalkan semuanya." Hanya perubahan data di database.
  (3) "Angka `cost` itu milidetik." Bukan. Itu satuan abstrak biaya, hanya untuk
  membandingkan plan. Waktu nyata ada di `actual time`.
- **Pendalaman:** [S] `EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON)` untuk
  dibaca alat visual. [B] Opsi `SETTINGS`, `WAL`, dan `auto_explain`.

## Fakta tambahan (dipakai halaman)
- Studi kasus halaman: nomor invoice loncat. `EXPLAIN ANALYZE INSERT` dua kali di
  dalam `BEGIN ... ROLLBACK` memakai dua nomor sequence (invoice berikutnya `6`,
  bukan `4`). `EXPLAIN` biasa tidak memakai nomor.
- Transaksi yang masih terbuka menahan kunci baris yang diubah.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan ingin tahu berapa lama pembuatan tabel arsip di staging.
  Ia menjalankan `EXPLAIN ANALYZE CREATE TABLE arsip AS SELECT * FROM
  transactions WHERE id <= 100;`. Sesudahnya, apa yang ada di database, kenapa,
  dan bagaimana ia mengukur tanpa meninggalkan tabel itu?
- **Pertanyaan varian:** Fungsi `catat_akses()` menulis satu baris ke tabel log
  tiap dipanggil. Rekan bilang `EXPLAIN ANALYZE SELECT catat_akses() FROM
  transactions WHERE id <= 5;` aman karena "cuma SELECT". Berapa baris log
  bertambah, dan apa bedanya kalau dibungkus `BEGIN ... ROLLBACK`?
- **Kriteria tuntas:** Tabel `arsip` benar-benar terbuat berisi 100 baris, karena
  `ANALYZE` menjalankan perintahnya. Cara: `BEGIN; EXPLAIN ANALYZE CREATE TABLE
  ...; ROLLBACK;`. Varian: 5 baris bertambah, karena fungsi ikut dijalankan untuk
  tiap baris. Di dalam transaksi yang dibatalkan, baris log itu ikut batal
  (kecuali fungsinya punya efek di luar database).
- **Jawaban keliru yang lazim:** "`EXPLAIN` tidak membuat apa pun." "`SELECT`
  selalu aman." "`ROLLBACK` sesudahnya cukup, tanpa `BEGIN`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa bedanya keluaran `EXPLAIN` dan
  `EXPLAIN ANALYZE` untuk satu query? Dari tabel kecil berisi 1.000 baris, kamu
  `EXPLAIN ANALYZE DELETE` 500 baris tanpa `BEGIN`. Berapa baris tersisa? Dan
  kalau di dalam `BEGIN ... ROLLBACK`? Kalau cuma `EXPLAIN DELETE`?
- **Perintah:** (di `~/labs/db`, fungsi `pl` dari index)
  ```
  pl -c "EXPLAIN SELECT * FROM transactions WHERE id = 1234567"
  pl -c "EXPLAIN ANALYZE SELECT * FROM transactions WHERE id = 1234567"
  pl <<'SQL'
  CREATE TABLE lat_hapus AS SELECT * FROM transactions WHERE id <= 1000;
  EXPLAIN ANALYZE DELETE FROM lat_hapus WHERE id <= 500;
  SELECT count(*) AS sisa_setelah_explain_analyze FROM lat_hapus;
  BEGIN;
  EXPLAIN ANALYZE DELETE FROM lat_hapus WHERE id <= 800;
  ROLLBACK;
  SELECT count(*) AS sisa_setelah_rollback FROM lat_hapus;
  EXPLAIN DELETE FROM lat_hapus WHERE id > 800;
  SELECT count(*) AS sisa_setelah_explain_biasa FROM lat_hapus;
  DROP TABLE lat_hapus;
  SQL
  ```
  Latihan memakai tabel salinan `lat_hapus`, bukan `transactions`.
- **Hasil diharapkan:** `EXPLAIN` pertama hanya dua baris isi: `Index Scan
  using transactions_pkey on transactions (cost=0.43..8.45 rows=1 width=69)`
  dan `Index Cond: (id = 1234567)`. Tidak ada `actual`. `EXPLAIN ANALYZE`
  menambah `(actual time=... rows=1.00 loops=1)`, `Buffers:`, `Planning Time` dan
  `Execution Time` (kurang lebih satu milidetik atau kurang). Angka `cost`
  bisa sedikit berbeda di mesinmu. `Delete on lat_hapus` muncul dengan
  `Execution Time`. `sisa_setelah_explain_analyze` bernilai `500` (500 baris
  **benar-benar terhapus**). `sisa_setelah_rollback` tetap `500` (800 tadi
  dibatalkan). `sisa_setelah_explain_biasa` tetap `500`.
- **Gerbang 2:** Kalau mentee menjawab bahwa `sisa_setelah_explain_analyze`
  seharusnya `1000`: minta ia membaca baris `Delete on lat_hapus` dan
  menjelaskan kenapa node itu punya `actual time`.
