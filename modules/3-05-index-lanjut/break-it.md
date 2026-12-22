# Break-it

Hanya di lab (`~/labs/db`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil,
`transactions` hanya punya primary key, serta `pl` dan `ex` sudah didefinisikan
(lihat `index.md`). Jangan beri tahu mentee isi sabotase sebelum dia mencoba
mendiagnosis. Skenario 2 bekerja di tabel salinan `trx_copy`, jadi
`transactions` tidak disentuh.

## Skenario 1: Index sudah dibuat, laporan harian tetap lambat
- **Prasyarat:** tugas mandiri lolos review hasil, `transactions` hanya punya
  `transactions_pkey`.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  pl -c "CREATE INDEX idx_created ON transactions (created_at)" -c "VACUUM (ANALYZE) transactions"
  cat > sql/lap.sql <<'SQL'
  SELECT date(max(created_at)) - 1 AS hari FROM transactions \gset
  EXPLAIN (ANALYZE, BUFFERS) SELECT count(*) FROM transactions WHERE date(created_at) = :'hari';
  SQL
  pl -f /sql/lap.sql > /dev/null
  pl -f /sql/lap.sql | grep -E "Scan.*(on|using)|Filter|Rows Removed|Buffers: shared hit=[0-9]+( read=[0-9]+)?$|Execution Time"
  ```
  Beri tahu mentee: "Laporan jumlah transaksi kemarin lambat. Kemarin tim sudah
  membuat index di `created_at` untuk menolongnya, tapi laporannya masih sama
  lambatnya. Cari tahu kenapa, dan jangan langsung menambah index lain."
- **Gejala:** `Parallel Seq Scan on transactions` dengan `Filter:
  (date(created_at) = ...)`, `Rows Removed by Filter` kurang lebih 660 ribu per
  worker, `Buffers` puluhan ribu blok, kurang lebih 50 sampai 70 ms. Index ada,
  tetapi plan laporan tidak menyebutnya sama sekali.
- **Petunjuk 1 (penuntun):** Cari `Index Cond` di plan. Ada? Lalu lihat `Filter`:
  apa yang dibandingkan, nilai kolom atau hasil sebuah fungsi?
- **Petunjuk 2 (arah):** Apa yang disimpan index `idx_created`, dan bisakah ia
  menjawab "tanggalnya sama dengan X" tanpa membuka setiap baris?
- **Akar masalah:** Predikat `date(created_at) = hari` membungkus kolom dengan
  fungsi, jadi tidak sargable. Index menyimpan `created_at`, bukan hasil `date()`.
  Planner tidak salah, query-nya yang tidak bisa dicari.
- **Perbaikan benar:** Tulis ulang jadi rentang, bukan menambah index:
  ```
  cat > sql/lap2.sql <<'SQL'
  SELECT date(max(created_at)) - 1 AS hari FROM transactions \gset
  EXPLAIN (ANALYZE, BUFFERS) SELECT count(*) FROM transactions WHERE created_at >= :'hari' AND created_at < (:'hari'::date + 1);
  SQL
  pl -f /sql/lap2.sql > /dev/null
  pl -f /sql/lap2.sql | grep -E "Scan.*(on|using)|Index Cond|Heap Fetches|Buffers: shared hit=[0-9]+( read=[0-9]+)?$|Execution Time"
  pl -At -c "SELECT count(*) FROM transactions WHERE created_at >= (SELECT date(max(created_at)) - 1 FROM transactions) AND created_at < (SELECT date(max(created_at)) FROM transactions)"
  ```
  Plan menjadi `Index Only Scan using idx_created` dengan `Index Cond` dua batas,
  `Heap Fetches: 0`, kurang lebih 100 blok dan kurang lebih 1 sampai 2 ms.
  Hitungan barisnya sama dengan versi lama. Kalau query terlanjur dibuat ORM dan
  tidak bisa ditulis ulang, ada jalan lain: expression index
  `((created_at AT TIME ZONE 'UTC')::date)` dengan query yang memakai ekspresi
  **persis sama**. Di data ini ia 13 MB dan hanya sampai `Bitmap Heap Scan`
  kurang lebih 70 ms, jadi tidak sebaik rentang. Jangan: `CREATE INDEX ON
  transactions (date(created_at))` gagal (`functions in index expression must
  be marked IMMUTABLE`), dan menambah index kedua tidak mengubah apa pun.
- **Pemulihan lab:** `pl -c "DROP INDEX IF EXISTS idx_created"`, lalu
  `pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"`
  harus hanya menampilkan `transactions_pkey`.
- **Pertanyaan pencegahan:** "Bagaimana kamu menemukan query seperti ini sebelum
  pelanggan melapor?" (Cari `Filter:` dengan fungsi pada kolom di plan, ukur
  tiap laporan dengan `EXPLAIN` sebelum dan sesudah index dibuat, dan jadikan "kolom polos di sisi
  kiri" aturan code review.)

## Skenario 2: Index dibuat dengan CONCURRENTLY, gagal, dan tulis jadi lambat
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  pl -c "CREATE TABLE trx_copy AS SELECT * FROM transactions" -c "ANALYZE trx_copy"
  cat > sql/ins.sql <<'SQL'
  BEGIN;
  \timing on
  INSERT INTO trx_copy SELECT * FROM transactions WHERE id <= 300000;
  \timing off
  ROLLBACK;
  SQL
  ins() { pl -f /sql/ins.sql | grep "^Time"; }
  echo "-- tulis sebelum"; ins; ins
  ( pl -c "BEGIN ISOLATION LEVEL REPEATABLE READ" -c "SELECT 1" -c "SELECT pg_sleep(12)" -c "COMMIT" > /dev/null 2>&1 & )
  sleep 1
  pl -c "SET statement_timeout = '4s'" -c "CREATE INDEX CONCURRENTLY idx_t ON trx_copy (user_id, created_at)"
  echo "-- tulis sesudah"; ins; ins
  ex "SELECT id FROM trx_copy WHERE user_id = 12345 ORDER BY created_at DESC LIMIT 20"
  sleep 8
  ```
  Beri tahu mentee: "Semalam seorang engineer menjalankan `CREATE INDEX
  CONCURRENTLY` di jam kerja untuk mempercepat riwayat user. Ada error, tapi ia
  bilang 'indexnya sudah dibuat'. Pagi ini riwayat user masih lambat dan
  penulisan terasa lebih berat. Cari tahu kenapa."
- **Gejala:** Perintah gagal dengan `ERROR: canceling statement due to statement
  timeout` (transaksi lama menahan build sampai batas waktu habis). `INSERT`
  300.000 baris naik dari kurang lebih 130 sampai 200 ms menjadi kurang lebih
  0,8 sampai 1 detik. Plan riwayat user tetap `Parallel Seq Scan`. `\d trx_copy`
  menampilkan `idx_t` dengan tanda `INVALID`.
- **Petunjuk 1 (penuntun):** `SELECT indexrelid::regclass, indisvalid, indisready
  FROM pg_index WHERE indrelid = 'trx_copy'::regclass`. Apa yang dikatakan
  kolom-kolomnya, dan berapa ukuran index itu?
- **Petunjuk 2 (arah):** Index yang ditandai tidak valid dipakai planner? Dirawat
  saat tulis? Siapa yang akan membuangnya kalau tidak kamu?
- **Akar masalah:** Build `CONCURRENTLY` gagal di tengah (dibatalkan
  `statement_timeout` sambil menunggu transaksi lama) dan tidak membersihkan
  dirinya. Index tertinggal `indisvalid = f` dan `indisready = t`: planner
  mengabaikannya, tetapi setiap `INSERT` tetap menulis ke index itu. Ukurannya
  puluhan MB dan terus tumbuh walau tulisnya di-`ROLLBACK`, semuanya sia-sia.
- **Perbaikan benar:** Deteksi, buang, lalu buat ulang di waktu yang tepat:
  ```
  pl -c "SELECT indexrelid::regclass AS idx, indisvalid, indisready, pg_size_pretty(pg_relation_size(indexrelid)) AS ukuran FROM pg_index WHERE NOT indisvalid"
  pl -c "DROP INDEX CONCURRENTLY idx_t"
  echo "-- tulis sesudah dibuang"; ins; ins
  pl -c "CREATE INDEX CONCURRENTLY idx_t ON trx_copy (user_id, created_at)" -c "ANALYZE trx_copy"
  pl -At -c "SELECT indexrelid::regclass, indisvalid FROM pg_index WHERE indrelid = 'trx_copy'::regclass"
  ex "SELECT id FROM trx_copy WHERE user_id = 12345 ORDER BY created_at DESC LIMIT 20"
  ```
  Index tidak valid hilang (`ukuran` puluhan sampai seratusan MB) dan tulis
  kembali ke kurang lebih 130 sampai 210 ms.
  Build ulang selesai (kurang lebih 1 detik tanpa transaksi lama), `indisvalid`
  `t`, dan riwayat user memakai `Index Scan` kurang dari 1 ms. Cari juga **sebab
  tunggu**: transaksi lama yang menggantung (`pg_stat_activity`). Jangan
  memperbaikinya dengan `REINDEX` atau menghapus tabel, dan jangan hanya
  menjalankan build lagi dengan nama sama (ditolak: `already exists`).
- **Pemulihan lab:** `pl -c "DROP TABLE trx_copy"`, lalu `pl -At -c "SELECT
  count(*) FROM pg_index WHERE NOT indisvalid"` harus `0`, dan `pl -At -c "SELECT
  indexname FROM pg_indexes WHERE tablename = 'transactions'"` hanya
  `transactions_pkey`. `transactions` tidak pernah diubah di skenario ini.
- **Pertanyaan pencegahan:** "Bagaimana memastikan build `CONCURRENTLY` benar-benar
  sukses, dan apa yang kamu pantau supaya tidak ada index tidak valid yang
  menumpuk?" (Cek `indisvalid` setelah build sebagai bagian langkah deploy,
  alert untuk `NOT indisvalid`, pastikan tidak ada transaksi panjang sebelum
  mulai, dan atur `statement_timeout` dengan sadar.)
