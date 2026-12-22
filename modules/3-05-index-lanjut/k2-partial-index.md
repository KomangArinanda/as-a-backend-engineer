# K2. Partial index: indeks hanya untuk baris yang kamu cari [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Partial index** adalah index yang hanya memuat baris yang memenuhi
  kondisi `WHERE` pada `CREATE INDEX`. Kalau yang kamu cari selalu segelintir
  baris (status `PENDING` yang menunggu diproses, `REFUNDED` untuk laporan
  refund), index penuh membuang tempat dan waktu tulis untuk 90 persen baris
  yang tidak pernah kamu cari. Partial index sama cepatnya, jauh lebih kecil,
  dan hanya dirawat saat baris masuk atau keluar dari kondisi itu.
- **Mekanisme:** `CREATE INDEX idx_pending ON transactions (created_at) WHERE
  status = 'PENDING'`. Isinya hanya `created_at` dari baris `PENDING`
  (kurang lebih 8 persen dari tabel). Job yang mengambil "100 `PENDING` tertua"
  (`WHERE status = 'PENDING' ORDER BY created_at LIMIT 100`) membaca 100 entri
  pertama index itu. Index penuh `(status, created_at)` membaca hal yang
  sama dengan kecepatan hampir sama, tetapi ukurannya kurang lebih dua puluh
  kali lipat. Jadi keuntungan utamanya **ukuran dan biaya tulis**, bukan
  kecepatan baca. **Syarat pemakaian:** planner harus bisa **membuktikan**
  bahwa kondisi query mengimplikasikan kondisi index. `status = 'PENDING'`
  membuktikan `status = 'PENDING'`. `status IN ('PENDING')` juga (planner
  menyederhanakannya). Tetapi `status IN ('PENDING', 'FAILED')`, `status <>
  'COMPLETED'`, atau query tanpa kondisi `status` **tidak** terbukti, jadi
  index diabaikan. Jebakan besar: **parameter**. Kalau aplikasi mengirim
  `status = $1` lewat prepared statement, dan planner memakai **generic plan**
  (bentuk plan yang dipakai ulang, tanpa tahu nilainya), ia tidak bisa
  membuktikan `$1 = 'PENDING'`, dan partial index tidak dipakai. Dengan
  **custom plan** (nilai diketahui saat merencanakan) index dipakai. Kondisi
  yang dibuktikan hanya bisa berupa ekspresi sederhana dengan konstanta.
  Partial index juga bisa memuat `INCLUDE` supaya jadi covering (K4 di 3-04):
  `(created_at) INCLUDE (amount) WHERE status = 'REFUNDED'` melayani laporan
  refund lewat Index Only Scan, dan hanya kurang lebih 1,6 MB. Satu catatan
  biaya: baris yang berubah dari `PENDING` ke `COMPLETED` **keluar** dari
  index, jadi index tetap kecil sendiri, tetapi tiap perpindahan status tetap
  menulis ke index (K5).
- **Analogi:** Buku tamu khusus untuk tamu VIP. Satpam hanya perlu membuka buku
  itu saat ada tamu VIP, tipis dan cepat dicari. Analogi berhenti di sini:
  satpam bisa melihat sendiri bahwa tamu ini VIP. Planner hanya menerima
  bukti yang bisa ia baca dari teks query. Kalau statusnya baru diketahui
  nanti (parameter), ia tidak berani memakai buku VIP.
- **Salah kaprah umum:** (1) "Partial index membuat query lebih cepat dari index
  penuh." Biasanya sama. Yang berubah adalah ukuran dan biaya tulis. (2) "Kalau
  kondisinya mirip, pasti dipakai." Harus terbukti, `<>` dan `IN` dengan
  nilai tambahan tidak. (3) "Partial index tidak berguna untuk status yang
  sering." Pilih status yang **minoritas**. Kalau 85 persen baris `COMPLETED`,
  partial index untuk `COMPLETED` hampir sebesar index penuh.
- **Pendalaman:** [S] `UNIQUE` partial index (`UNIQUE (email) WHERE deleted_at IS
  NULL`) untuk unik di antara baris aktif. [B] Perilaku `plan_cache_mode`
  dan `prepareThreshold` di driver aplikasi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tabel punya 2 juta baris, 8 persen `PENDING`. Job mengambil 100
  `PENDING` tertua tiap menit. Tim memasang index penuh `(status, created_at)`
  (75 MB) dan juga ingin menambah satu untuk `REFUNDED` (2 persen). Apa yang
  kamu usulkan, dan kapan usulanmu tidak dipakai planner?
- **Pertanyaan varian:** Job yang sama lambat di aplikasi (47 ms), tetapi cepat
  (kurang dari 1 ms) saat dijalankan di `psql` dengan nilai yang sama. Index
  partial-nya ada. Apa dugaan pertamamu?
- **Kriteria tuntas:** Satu partial index per status minoritas yang diburu:
  `(created_at) WHERE status = 'PENDING'` dan, kalau perlu, satu lagi untuk
  `REFUNDED`. Ukurannya beberapa MB, bukan 75 MB, dengan kecepatan baca yang
  sama. Tidak dipakai kalau predikat tidak terbukti: `IN` dengan status lain,
  `<>`, tanpa kondisi `status`, atau `status = $1` pada generic plan.
  Varian: aplikasi memakai prepared statement dan planner memilih generic plan,
  sehingga `status = $1` tidak terbukti. Bukti: `EXPLAIN` dengan
  `plan_cache_mode = force_generic_plan` menunjukkan `Seq Scan`. Perbaikan:
  tulis nilai tetap di query job (`status = 'PENDING'`), atau pastikan
  custom plan dipakai.
- **Jawaban keliru yang lazim:** "Index-nya rusak, `REINDEX`." "Buat index
  penuh saja supaya aman." "Tambah `OR` supaya mencakup semua status."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa ukuran partial index untuk
  `PENDING` dibanding `(status, created_at)`? Apakah waktu job-nya berbeda?
  Query mana dari `status IN ('PENDING', 'FAILED')`, `status <> 'COMPLETED'`,
  dan `status = $1` (generic plan) yang masih memakai partial index?
- **Perintah:** (di `~/labs/db`; `pl` dan `ex` dari `index.md`)
  ```
  J="SELECT id, trx_code, created_at FROM transactions WHERE status = 'PENDING' ORDER BY created_at LIMIT 100"
  pl -At -c "SELECT status, count(*) FROM transactions GROUP BY status ORDER BY status"
  echo "== tanpa index"; ex "$J" > /dev/null; ex "$J"
  pl -c "CREATE INDEX idx_full ON transactions (status, created_at)" -c "ANALYZE transactions"
  echo "== index penuh"; ex "$J" > /dev/null; ex "$J"
  pl -c "CREATE INDEX idx_pend ON transactions (created_at) WHERE status = 'PENDING'" -c "ANALYZE transactions"
  pl -c "SELECT indexrelname, pg_size_pretty(pg_relation_size(indexrelid)) AS ukuran FROM pg_stat_user_indexes WHERE relname = 'transactions' ORDER BY indexrelname"
  pl -c "DROP INDEX idx_full"
  echo "== partial saja"; ex "$J" > /dev/null; ex "$J"
  ```
  Uji syarat "terbukti". Semua memakai kolom yang sama, hanya predikatnya
  berbeda:
  ```
  O="ORDER BY created_at LIMIT 100"
  ex "SELECT id FROM transactions WHERE status IN ('PENDING') $O"
  ex "SELECT id FROM transactions WHERE status IN ('PENDING', 'FAILED') $O"
  ex "SELECT id FROM transactions WHERE status <> 'COMPLETED' $O"
  pl <<'SQL' | grep -E "Scan.*(on|using)|Filter|Execution Time"
  PREPARE job(text) AS SELECT id FROM transactions WHERE status = $1 ORDER BY created_at LIMIT 100;
  SET plan_cache_mode = force_generic_plan;
  EXPLAIN (ANALYZE, COSTS OFF) EXECUTE job('PENDING');
  SET plan_cache_mode = force_custom_plan;
  EXPLAIN (ANALYZE, COSTS OFF) EXECUTE job('PENDING');
  SQL
  ```
  Terakhir, status langka dengan laporan covering:
  ```
  cat > sql/r.sql <<'SQL'
  SELECT max(created_at) - interval '30 days' AS batas FROM transactions \gset
  EXPLAIN (ANALYZE) SELECT count(*), sum(amount) FROM transactions WHERE status = 'REFUNDED' AND created_at >= :'batas';
  SQL
  pl -f /sql/r.sql > /dev/null
  echo "== REFUNDED tanpa index"; pl -f /sql/r.sql | grep -E "Scan.*(on|using)|Heap Fetches|Execution Time"
  pl -c "DROP INDEX idx_pend" -c "CREATE INDEX idx_ref ON transactions (created_at) INCLUDE (amount) WHERE status = 'REFUNDED'" -c "VACUUM (ANALYZE) transactions"
  pl -At -c "SELECT pg_size_pretty(pg_relation_size('idx_ref'))"
  echo "== REFUNDED dengan partial covering"; pl -f /sql/r.sql > /dev/null; pl -f /sql/r.sql | grep -E "Scan.*(on|using)|Heap Fetches|Execution Time"
  pl -c "DROP INDEX idx_ref"
  ```
- **Hasil diharapkan:** Distribusi tepat: `COMPLETED 1699843`, `FAILED 100170`,
  `PENDING 160022`, `REFUNDED 39965` (seed 3-01). Tanpa index: `Parallel Seq
  Scan` dengan `Sort` top-N, kurang lebih 30 sampai 55 ms. Index penuh dan
  partial: `Index Scan` tanpa `Sort`, kurang lebih 0,2 sampai 0,4 ms keduanya.
  Ukuran: `idx_full` 75 MB, `idx_pend` kurang lebih 3,5 MB. `IN ('PENDING')`
  masih `Index Scan using idx_pend`. `IN ('PENDING', 'FAILED')` dan `<>
  'COMPLETED'`: `Seq Scan` dan kurang lebih 30 sampai 55 ms. `PREPARE` dengan
  generic plan: `Seq Scan` dengan `Filter: (status)::text = $1`, kurang lebih
  35 ms. Dengan custom plan: `Index Scan using idx_pend`, kurang dari 1 ms.
  `REFUNDED` tanpa index: `Seq Scan` kurang lebih 25 sampai 45 ms. Dengan partial
  covering: `Index Only Scan using idx_ref`, `Heap Fetches: 0`, kurang lebih 1
  ms, dan `idx_ref` kurang lebih 1,6 MB.
- **Gerbang 2:** Kalau mentee menyimpulkan "partial index lebih cepat": minta ia
  membandingkan `Execution Time` index penuh dan partial, lalu menyebut apa yang
  sebenarnya ia hemat (ukuran, tulis).
