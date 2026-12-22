# Break-it

Hanya di lab (`~/labs/db`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil,
`transactions` hanya punya primary key, dan `pl` sudah didefinisikan. Jangan
beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis. Skenario 2
bekerja di tabel salinan `trx_copy`, jadi `transactions` tidak disentuh.

## Skenario 1: Index sudah dibuat, query tetap lambat
- **Prasyarat:** tugas mandiri lolos review hasil, `transactions` hanya punya
  `transactions_pkey`.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  cat > sql/u.sql <<'SQL'
  SELECT max(created_at) - interval '60 days' AS batas FROM transactions \gset
  EXPLAIN (ANALYZE, BUFFERS) SELECT count(*), sum(amount) FROM transactions WHERE user_id = 12345 AND created_at >= :'batas';
  SQL
  pl -c "CREATE INDEX idx_bad ON transactions (created_at, user_id)" -c "ANALYZE transactions"
  pl -f /sql/u.sql > /dev/null
  pl -f /sql/u.sql | grep -E "Scan (on|using)|Index Cond|Buffers: shared hit=[0-9]+( read=[0-9]+)?$|Execution Time"
  ```
  Beri tahu mentee: "Halaman riwayat transaksi satu pengguna lambat. Tim sudah
  menambah index `(created_at, user_id)` kemarin, tapi tetap terasa lambat.
  Cari tahu kenapa, dan jangan langsung menambah index lain."
- **Gejala:** Plan memakai `Index Scan using idx_bad` dengan `Index Cond` yang
  memuat `created_at` dan `user_id`, `rows=31`, tetapi `Buffers` kurang lebih
  5.000 blok dan `Execution Time` kurang lebih 13 sampai 40 ms. Itu tidak lebih
  baik dari tanpa index (`Seq Scan`, kurang lebih 30 ms, 25.000 blok). Hanya
  31 baris yang cocok, dibaca lewat ribuan blok.
- **Petunjuk 1 (penuntun):** Berapa persen tabel yang masuk rentang `created_at`
  60 hari? Berapa persen yang punya `user_id = 12345`? Mana yang lebih selektif?
- **Petunjuk 2 (arah):** Index terurut menurut kolom pertama dulu. Kalau kolom
  pertama adalah rentang yang mengambil dua pertiga tabel, berapa entri
  yang harus dilewati sebelum `user_id` bisa dicocokkan?
- **Akar masalah:** Urutan kolom terbalik. Range di depan, equality di belakang:
  index membaca hampir seluruh rentang 60 hari (kurang lebih dua pertiga dari
  index) dan baru menyaring `user_id` di tiap entri. Equality yang sangat
  selektif (satu pengguna dari 50.000) harus di depan.
- **Perbaikan benar:** Ukur dulu, jangan menambah index lain tanpa berpikir.
  ```
  pl -At -c "SELECT count(DISTINCT user_id), round(100.0 * count(*) FILTER (WHERE user_id = 12345) / count(*), 4) AS persen_user FROM transactions"
  pl -c "DROP INDEX idx_bad" -c "CREATE INDEX idx_user ON transactions (user_id, created_at)" -c "ANALYZE transactions"
  pl -f /sql/u.sql > /dev/null
  pl -f /sql/u.sql | grep -E "Scan (on|using)|Index Cond|Buffers: shared hit=[0-9]+( read=[0-9]+)?$|Execution Time"
  ```
  Hasilnya: `50000` nilai `user_id` berbeda dan kurang lebih 0,0025
  persen baris untuk satu pengguna. Plan menjadi `Bitmap Heap Scan` dengan
  `Index Cond: ((user_id = 12345) AND (created_at >= ...))`, kurang lebih 40
  blok (`shared hit=37` di seed contoh) dan kurang dari 1 ms. Satu index yang diatur ulang, bukan dua index.
- **Pemulihan lab:** `pl -c "DROP INDEX IF EXISTS idx_bad, idx_user"`, lalu
  `pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"`
  harus hanya menampilkan `transactions_pkey`.
- **Pertanyaan pencegahan:** "Bagaimana kamu mendeteksi urutan terbalik
  sebelum index dibuat?" (Hitung selektivitas tiap kolom, tulis query nyata
  sebagai `WHERE equality AND range`, dan uji index di salinan atau staging
  dengan `EXPLAIN (ANALYZE, BUFFERS)`.)

## Skenario 2: Index Only Scan, tetapi Heap Fetches tinggi
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  pl -c "CREATE TABLE trx_copy WITH (autovacuum_enabled = false) AS SELECT * FROM transactions"
  pl -c "CREATE INDEX idx_copy ON trx_copy (status, created_at) INCLUDE (payment_method, amount)" -c "VACUUM (ANALYZE) trx_copy"
  cat > sql/lc.sql <<'SQL'
  SELECT max(created_at) - interval '7 days' AS batas FROM trx_copy \gset
  EXPLAIN (ANALYZE, BUFFERS) SELECT payment_method, count(*), sum(amount) FROM trx_copy WHERE status = 'COMPLETED' AND created_at >= :'batas' GROUP BY payment_method ORDER BY payment_method;
  SQL
  pl -f /sql/lc.sql > /dev/null
  echo "-- sebelum job"; pl -f /sql/lc.sql | grep -E "Scan (on|using)|Heap Fetches|Execution Time"
  pl <<'SQL'
  SELECT max(created_at) - interval '7 days' AS batas FROM trx_copy \gset
  UPDATE trx_copy SET amount = amount WHERE created_at >= :'batas';
  SQL
  echo "-- sesudah job"; pl -f /sql/lc.sql | grep -E "Scan (on|using)|Heap Fetches|Execution Time"
  ```
  Beri tahu mentee: "Laporan ini cepat sampai kemarin. Semalam ada job koreksi
  yang meng-update sebagian transaksi, dan pagi ini laporan lebih lambat dari
  sebelum kita membuat covering index. Planner masih memakai index yang sama.
  Cari tahu kenapa. Jangan buang index-nya dulu."
- **Gejala:** Sebelum job: `Parallel Index Only Scan`, `Heap Fetches: 0`, kurang
  lebih 8 sampai 10 ms. Sesudah job: node yang sama, tetapi `Heap Fetches` kurang
  lebih 265.000 dan `Execution Time` kurang lebih 100 ms. Lebih lambat dari
  `Seq Scan` tanpa index (kurang lebih 33 ms).
- **Petunjuk 1 (penuntun):** Apa arti angka `Heap Fetches` di plan ini, dan
  berapa nilainya sebelum job?
- **Petunjuk 2 (arah):** Apa yang dilakukan `UPDATE` pada visibility map,
  dan perintah apa yang mengisinya lagi? Cek `relallvisible` di `pg_class` dan
  `n_dead_tup` di `pg_stat_user_tables`.
- **Akar masalah:** `UPDATE` membuat versi baris baru dan menandai blok tidak
  all-visible. Index Only Scan terpaksa membuka heap untuk tiap entri (versi lama
  dan baru masih ada di index), dan `VACUUM` belum jalan. Di `trx_copy`
  autovacuum sengaja dimatikan supaya masalahnya terlihat. Di tabel sungguhan,
  autovacuum yang tertinggal (ambang belum terlewati, atau tidak sempat
  mengejar) bisa menghasilkan gejala yang sama.
- **Perbaikan benar:** `VACUUM (ANALYZE)`, bukan membuang covering index:
  ```
  pl -c "SELECT relpages, relallvisible, n_dead_tup FROM pg_class c JOIN pg_stat_user_tables s ON s.relid = c.oid WHERE c.relname = 'trx_copy'"
  pl -c "VACUUM (ANALYZE) trx_copy"
  pl -f /sql/lc.sql > /dev/null
  pl -f /sql/lc.sql | grep -E "Scan (on|using)|Heap Fetches|Execution Time"
  ```
  Sesudah `VACUUM`, `Heap Fetches: 0` dan waktu kembali kurang lebih 8 sampai
  10 ms. Untuk jangka panjang: biarkan autovacuum menyala (jangan mematikannya
  seperti di lab ini) dan, kalau tabel sering berubah, atur ambangnya per
  tabel (`autovacuum_vacuum_scale_factor`). Autovacuum menjalankan `VACUUM`
  otomatis kalau jumlah baris mati melewati ambang (bawaan kurang lebih 20
  persen tabel). Tabel besar yang 5 persennya berubah tiap malam bisa tidak
  pernah tersentuh.
- **Pemulihan lab:** `pl -c "DROP TABLE trx_copy"`, lalu `pl -At -c "SELECT
  to_regclass('public.trx_copy') IS NULL"` harus `t`. `transactions` tidak
  pernah diubah di skenario ini.
- **Pertanyaan pencegahan:** "Bagaimana kamu memantau ini sebelum pelanggan
  melapor?" (Pantau `n_dead_tup` dan `last_autovacuum` di `pg_stat_user_tables`,
  dan jadikan `Heap Fetches` bagian dari pengecekan plan laporan penting.)
