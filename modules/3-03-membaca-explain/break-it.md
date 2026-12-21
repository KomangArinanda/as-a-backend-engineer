# Break-it

Hanya di lab (`~/labs/db`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil,
`transactions` berisi 2.000.000 baris, dan `pl` sudah didefinisikan. Jangan beri
tahu mentee isi sabotase sebelum dia mencoba mendiagnosis. Skenario 1 memakai
`sql/seed.sql` milik mentee dari 3-01 untuk memulihkan data.

## Skenario 1: "Cuma melihat plan", tapi barisnya hilang
- **Prasyarat:** tugas mandiri lolos review hasil, database `healthy`.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  pl -c "EXPLAIN ANALYZE DELETE FROM transactions WHERE status = 'REFUNDED'" | tail -3
  pl -At -c "SELECT count(*) FROM transactions"
  ```
  Beri tahu mentee: "Rekan ingin melihat plan sebuah `DELETE` sebelum
  menjalankannya. Dia mengetik `EXPLAIN ANALYZE` di depannya. Sorenya, laporan
  refund kosong dan tim finance bertanya ke mana baris REFUNDED pergi.
  Cari tahu kenapa."
- **Gejala:** Tidak ada error. `EXPLAIN ANALYZE` mencetak `Delete on
  transactions`, `Rows Removed by Filter` kurang lebih 1,96 juta, dan
  `Execution Time`. Sesudahnya `count(*)` turun dari 2.000.000 menjadi kurang
  lebih 1,96 juta, dan `SELECT count(*) FROM transactions WHERE status =
  'REFUNDED'` menjadi `0`. `n_tup_del` di `pg_stat_user_tables` untuk tabel itu
  naik sebesar jumlah baris yang hilang.
- **Petunjuk 1 (penuntun):** Baca nama node paling atas di plan. Apakah itu
  node yang hanya "membaca"?
- **Petunjuk 2 (arah):** Apa yang dilakukan kata `ANALYZE` di dalam `EXPLAIN
  ANALYZE` terhadap query yang menyertainya?
- **Akar masalah:** `EXPLAIN ANALYZE` menjalankan query sungguhan. Untuk
  `DELETE`, ia menghapus baris dan perubahannya permanen (autocommit).
- **Perbaikan benar:** Pulihkan data dari seed (lab: `pl -f /sql/seed.sql`, yang
  idempoten), lalu cek hitungan kembali 2.000.000. Cara yang benar untuk melihat
  plan: `EXPLAIN DELETE ...` (tanpa `ANALYZE`) atau `BEGIN; EXPLAIN ANALYZE
  DELETE ...; ROLLBACK;`. Verifikasi bahwa keduanya tidak mengubah hitungan:
  ```
  pl <<'SQL'
  BEGIN;
  EXPLAIN ANALYZE DELETE FROM transactions WHERE status = 'REFUNDED';
  ROLLBACK;
  SELECT count(*) FROM transactions;
  EXPLAIN DELETE FROM transactions WHERE status = 'REFUNDED';
  SELECT count(*) FROM transactions;
  SQL
  ```
  Kedua `count` mencetak `2000000`. Di produksi, pemulihan memakai backup atau
  point-in-time recovery, bukan seed, jadi aturan ini jauh lebih murah dipatuhi
  daripada dilanggar. Jangan "memperbaiki" dengan `INSERT` manual dari ingatan.
- **Pemulihan lab:** `pl -f /sql/seed.sql`, lalu `pl -At -c "SELECT count(*)
  FROM transactions"` harus `2000000`. (`created_at` bergeser sedikit karena
  seed memakai `now()`, jumlah dan sebaran tidak berubah.)
- **Pertanyaan pencegahan:** "Aturan apa yang kamu pasang di tim untuk
  `EXPLAIN ANALYZE` pada perintah yang mengubah data?" (Selalu di dalam
  `BEGIN ... ROLLBACK`, atau pakai replika/staging. Dan akses tulis produksi
  tidak dipakai untuk tujuan "cuma melihat".)

## Skenario 2: Query tiba-tiba belasan detik setelah bulk load
- **Prasyarat:** skenario 1 sudah dipulihkan. Skenario ini membuat tabel
  salinan `trx_copy` dan `merchants`, tanpa menyentuh `transactions`.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  cat > sql/stale.sql <<'EOF2'
  DROP TABLE IF EXISTS trx_copy, merchants;
  CREATE TABLE trx_copy AS SELECT * FROM transactions;
  ALTER TABLE trx_copy SET (autovacuum_enabled = false);
  ANALYZE trx_copy;
  CREATE TABLE merchants AS SELECT g AS id, 'Merchant ' || g AS nama, g % 5 AS wilayah FROM generate_series(1, 500) g;
  ANALYZE merchants;
  INSERT INTO trx_copy (id, trx_code, user_id, merchant_id, payment_method, amount, status, created_at)
  SELECT id + 2000000, trx_code, user_id, merchant_id, payment_method, amount, 'ARCHIVED', created_at
  FROM transactions WHERE id <= 1000000;
  EOF2
  cat > sql/laporan.sql <<'EOF2'
  SELECT m.wilayah, count(*) FROM trx_copy t JOIN merchants m ON m.id = t.merchant_id WHERE t.status = 'ARCHIVED' GROUP BY m.wilayah;
  EOF2
  pl -f /sql/stale.sql
  pl -c "SET statement_timeout = '120s'" -c "\timing on" -f /sql/laporan.sql
  ```
  (Kalau `EOF2` membingungkan: itu hanya penutup heredoc dengan nama lain,
  jadi tidak bentrok dengan blok di atasnya. Di terminal, ketik tanpa indentasi.)
  Beri tahu mentee: "Job arsip memasukkan sejuta baris tadi malam. Laporan per
  wilayah yang biasanya sekejap sekarang tidak selesai-selesai. Dan seseorang
  sudah menulis tiket 'tambah index di status'. Cari sebabnya sebelum kita
  menyentuh skema."
- **Gejala:** Laporan butuh sepuluh detik atau lebih (di mesin
  pengujian modul: kurang lebih 10 sampai 15 detik, bisa lebih lama di mesinmu),
  padahal setelah perbaikan hanya puluhan sampai ratusan milidetik. `EXPLAIN` biasa (tanpa
  `ANALYZE`, tidak menjalankan query) menunjukkan `Nested Loop` dengan
  `Seq Scan on merchants` sebagai sisi dalam, dan estimasi `rows=1` di scan
  `trx_copy`. `EXPLAIN (ANALYZE)` menunjukkan `rows=1000000` nyata dan `Rows
  Removed by Join Filter` ratusan juta. Sebelum ke diagnosis, mentee bisa
  memakai `EXPLAIN` tanpa `ANALYZE` dulu, supaya tidak menunggu.
- **Petunjuk 1 (penuntun):** Bandingkan `rows=` estimasi dan `actual rows` di
  node paling dalam. Berapa selisihnya?
- **Petunjuk 2 (arah):** Cek `last_analyze` dan `last_autoanalyze` tabel itu
  di `pg_stat_user_tables`, dan apa yang terjadi pada tabel itu sejak
  `ANALYZE` terakhir.
- **Akar masalah:** Statistik `status` dibuat sebelum nilai `ARCHIVED` ada.
  Planner mengira kira-kira satu baris, jadi memilih `Nested Loop` dengan
  tabel kecil sebagai sisi dalam (murah untuk sedikit baris). Kenyataannya
  sejuta baris, sehingga `merchants` dibaca ulang sejuta kali. Bulk load
  terjadi lebih cepat daripada autovacuum menjalankan `ANALYZE` (di lab ini
  autovacuum dimatikan untuk tabel itu supaya hasilnya pasti).
- **Perbaikan benar:**
  ```
  pl -c "ANALYZE trx_copy"
  pl -c "\timing on" -f /sql/laporan.sql
  pl -c "EXPLAIN (ANALYZE, COSTS OFF, TIMING OFF) $(cat sql/laporan.sql)" | grep -E "Join|Execution"
  ```
  Plan berganti ke `Hash Join`, waktu turun ke ratusan milidetik atau kurang.
  Jangan menambah index di `status`: itu tidak memperbaiki tebakan yang
  salah, menambah biaya tulis, dan menutupi penyebab. Jangan memakai `SET
  enable_nestloop = off` sebagai solusi permanen: itu menyembunyikan
  gejala. Pencegahan jangka panjang: `ANALYZE` di akhir job bulk load.
- **Pemulihan lab:** `pl -c "DROP TABLE IF EXISTS trx_copy, merchants"` lalu
  `rm -f sql/stale.sql sql/laporan.sql`. Pastikan `transactions` masih
  2.000.000 baris.
- **Pertanyaan pencegahan:** "Apa yang kamu tambahkan di akhir job bulk load,
  dan di mana kamu melihat bahwa statistik tabel sudah segar?" (Langkah
  `ANALYZE` setelah muat besar, dan `pg_stat_user_tables.last_analyze` serta
  `last_autoanalyze`.)
