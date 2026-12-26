# K4. Covering index, Index Only Scan, dan visibility map [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Index biasa menunjuk ke baris, jadi untuk kolom lain PostgreSQL
  tetap membuka tabel (heap). **Covering index** menyimpan kolom tambahan di
  dalam index lewat `INCLUDE`, supaya query yang hanya butuh kolom-kolom itu
  selesai dari index saja: **Index Only Scan**. Kolom di `INCLUDE` tidak ikut
  pengurutan dan tidak bisa dipakai mencari. Mereka hanya "ikut dibawa".
- **Mekanisme:** Syaratnya dua. (1) Semua kolom yang disebut query (di `SELECT`,
  `WHERE`, `GROUP BY`) ada di index. (2) Blok heap yang dikunjungi bertanda
  **all-visible** di **visibility map**, yaitu peta kecil per blok: "semua
  baris di blok ini terlihat oleh semua transaksi". Kalau tidak, PostgreSQL
  harus membuka heap untuk memeriksa visibilitas baris, dan node mencatatnya
  sebagai `Heap Fetches`. `VACUUM` yang mengisi visibility map. `UPDATE` dan
  `DELETE` menandai blok itu tidak all-visible lagi, jadi `Heap Fetches` naik
  sampai `VACUUM` berikutnya. **Autovacuum** menjalankan `VACUUM` otomatis kalau
  perubahan melewati ambang (bawaan kurang lebih 20 persen tabel), jadi tabel
  yang sering berubah sedikit demi sedikit bisa tertinggal. `VACUUM (ANALYZE)`
  juga memperbarui statistik. Planner membaca perkiraan dari `pg_class.relallvisible`:
  kalau nol, ia tidak memilih Index Only Scan sama sekali. Kalau angkanya masih
  tinggi padahal blok sudah kotor oleh `UPDATE`, ia tetap memilihnya, dan
  query bisa lebih lambat daripada tanpa covering index (Break-it 2).
- **Analogi:** Menu restoran yang mencantumkan harga: pelanggan memutuskan
  tanpa memanggil dapur. Tapi pelayan perlu tahu menu masih berlaku
  (visibility map). Kalau menu dicoret-coret terus tanpa dicetak ulang
  (`VACUUM`), pelayan tetap harus ke dapur tiap kali. Analogi berhenti di
  sini: index yang lebih lebar juga lebih berat ditulis, dan ukurannya bertambah.
- **Contoh konkret:** Laporan 7 hari terakhir: `status = 'COMPLETED'`, kelompokkan
  per `payment_method`, jumlahkan `amount`. Dengan `(status, created_at) INCLUDE
  (payment_method, amount)` seluruh query selesai dari index: kurang lebih 8
  ms dibanding kurang lebih 33 ms tanpa index. Ukuran index naik ke kurang
  lebih 114 MB. Urutan kolom: slide menyarankan `(created_at, status) INCLUDE
  (...)`. Hasil ukur di lab ini (rata-rata beberapa jalan, mesinmu berbeda):
  kedua urutan jadi Index Only Scan dan untuk laporan 7 hari `COMPLETED` hasilnya
  sama dalam batas derau, kurang lebih 8 sampai 10 ms. `(created_at, status)`
  lebih kecil (102 MB berbanding 114 MB). Selisih nyata muncul di query lain:
  untuk `status = 'PENDING'` selama 7 hari, `(status, created_at)` kurang lebih
  1 ms dan `(created_at, status)` kurang lebih 4 ms, karena yang kedua membaca
  seluruh rentang waktu semua status. Di `l3`, `COMPLETED` kurang lebih 85
  persen baris, jadi `status` hampir tidak menyaring dan urutan tidak terasa.
  Pegangan: equality dulu menang kapan pun `status` selektif (K3), dan seri
  kalau tidak. Sebaliknya `(created_at, ...)` unggul untuk filter `created_at`
  tunggal tanpa mengandalkan skip scan.
- **Salah kaprah umum:** (1) "Index Only Scan berarti nol baca heap." Hanya
  kalau `Heap Fetches` bernilai 0. (2) "Taruh semua kolom di `INCLUDE`."
  Index melebar, tulis melambat, dan satu kolom yang sering di-`UPDATE` membuat
  `UPDATE` tidak bisa memakai jalur HOT. (3) "`VACUUM` hanya membuang baris
  mati." Ia juga mengisi visibility map, dan itu yang dibutuhkan covering index.
- **Pendalaman:** [S] `INCLUDE` versus kolom tambahan sebagai key: kolom key
  ikut mengurutkan dan bisa mencari, `INCLUDE` tidak dan lebih ringan. [B]
  Parameter autovacuum per tabel (`autovacuum_vacuum_scale_factor`).

## Fakta tambahan di halaman (hasil percobaan)
- Index `(merchant_id, created_at) INCLUDE (amount)`: menambah `trx_code` di `SELECT`
  mengubah Index Only Scan menjadi Index Scan (8 blok menjadi 27).
- Index `(merchant_id)` 13 MB; dengan `INCLUDE (amount)` 77 MB (deduplikasi B-tree
  tidak berlaku untuk index ber-`INCLUDE`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tabel catatan hanya pernah diisi `INSERT`. Semalam masuk jutaan
  baris baru dan autovacuum belum lewat. Pagi ini Index Only Scan untuk data
  bulan lalu `Heap Fetches` 0, untuk data semalam sangat tinggi. Jelaskan dan
  sebutkan tindakanmu.
- **Pertanyaan varian:** `SELECT a, b FROM t WHERE c = 7 ORDER BY a`. Pilih antara
  `(c) INCLUDE (a, b)`, `(c, a) INCLUDE (b)`, dan `(c, a, b)`. Kenapa?
- **Kriteria tuntas:** Tanda all-visible dicatat per blok dan diberikan oleh `VACUUM`.
  Blok lama sudah bertanda, blok berisi baris semalam belum, jadi entrinya harus
  dicek ke heap. Tindakan: `VACUUM (ANALYZE)` setelah pemuatan, pantau
  autovacuum. Varian: `(c, a) INCLUDE (b)`: `a` sebagai key memberi urutan,
  `b` cukup dibawa. Pilihan pertama masih perlu `Sort`; pilihan ketiga jalan,
  tetapi mengurutkan `b` tanpa manfaat.
- **Jawaban keliru yang lazim:** "Index-nya rusak untuk data baru." "`INCLUDE (a)` sudah
  cukup untuk `ORDER BY a`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Setelah covering index dibuat, apakah
  `Heap Fetches` nol? Di tabel salinan yang belum pernah di-`VACUUM`, node apa
  yang dipakai planner? Setelah `UPDATE` sebagian baris, berapa `Heap Fetches`?
- **Perintah:**
  ```
  cat > sql/l3.sql <<'SQL'
  SELECT max(created_at) - interval '7 days' AS batas FROM transactions \gset
  EXPLAIN (ANALYZE, BUFFERS) SELECT payment_method, count(*), sum(amount) FROM transactions WHERE status = 'COMPLETED' AND created_at >= :'batas' GROUP BY payment_method ORDER BY payment_method;
  SQL
  pl -f /sql/l3.sql | grep -E "Scan (on|using)|Execution Time"
  pl -c "CREATE INDEX idx_cov ON transactions (status, created_at) INCLUDE (payment_method, amount)" -c "VACUUM (ANALYZE) transactions"
  pl -f /sql/l3.sql > /dev/null
  pl -f /sql/l3.sql | grep -E "Scan (on|using)|Heap Fetches|Execution Time"
  pl -At -c "SELECT pg_size_pretty(pg_relation_size('idx_cov')), relallvisible, relpages FROM pg_class WHERE relname = 'transactions'"
  pl -c "DROP INDEX idx_cov"
  pl -c "CREATE TABLE trx_copy WITH (autovacuum_enabled = false) AS SELECT * FROM transactions" -c "CREATE INDEX idx_copy ON trx_copy (status, created_at) INCLUDE (payment_method, amount)" -c "ANALYZE trx_copy"
  sed 's/transactions/trx_copy/g' sql/l3.sql > sql/l3c.sql
  echo "-- belum pernah VACUUM"; pl -f /sql/l3c.sql | grep -E "Scan (on|using)|Heap Fetches|Execution Time"
  pl -c "VACUUM (ANALYZE) trx_copy"
  echo "-- sesudah VACUUM"; pl -f /sql/l3c.sql | grep -E "Scan (on|using)|Heap Fetches|Execution Time"
  pl <<'SQL'
  SELECT max(created_at) - interval '7 days' AS batas FROM trx_copy \gset
  UPDATE trx_copy SET amount = amount WHERE created_at >= :'batas';
  SQL
  echo "-- sesudah UPDATE"; pl -f /sql/l3c.sql | grep -E "Scan (on|using)|Heap Fetches|Execution Time"
  pl -c "VACUUM (ANALYZE) trx_copy"
  echo "-- sesudah VACUUM kedua"; pl -f /sql/l3c.sql > /dev/null; pl -f /sql/l3c.sql | grep -E "Scan (on|using)|Heap Fetches|Execution Time"
  pl -c "DROP TABLE trx_copy"
  ```
- **Hasil diharapkan:** Tanpa index: `Parallel Seq Scan`, kurang lebih 33 ms.
  Sesudah covering index: `Parallel Index Only Scan using idx_cov` dengan
  `Heap Fetches: 0`, kurang lebih 8 ms (turun kurang lebih empat kali lipat,
  bukan seratus kali). `idx_cov` kurang lebih 114 MB, `relallvisible` sama
  dengan `relpages` karena autovacuum biasanya sudah lewat. Di `trx_copy`
  sebelum `VACUUM`: `Bitmap Heap Scan` (planner tidak memilih Index Only
  Scan), kurang lebih 35 sampai 60 ms. Sesudah `VACUUM`: Index Only Scan,
  `Heap Fetches: 0`. Sesudah `UPDATE` (kurang lebih 156 ribu baris): tetap
  Index Only Scan tetapi `Heap Fetches` kurang lebih 265 ribu (dua kali baris
  COMPLETED yang cocok, karena versi lama dan baru masih ada di index) dan
  `Execution Time` kurang lebih 100 ms, lebih lambat dari tanpa index. Sesudah
  `VACUUM` kedua: `Heap Fetches: 0`, kurang lebih 8 ms setelah jalan kedua
  (jalan pertama bisa lebih lambat karena cache).
- **Gerbang 2:** Kalau mentee menyebut `Heap Fetches` besar sebagai "bug
  PostgreSQL": minta ia menunjuk `UPDATE` yang membuat blok kotor, dan
  `relallvisible` sebelum dan sesudah `VACUUM`.
