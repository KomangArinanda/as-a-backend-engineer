# K3. Composite index: urutan kolom, leftmost prefix, dan skip scan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Composite index** punya lebih dari satu kolom, `(a, b)`. Isinya
  terurut menurut `a`, dan di dalam tiap nilai `a` terurut menurut `b`, seperti
  buku telepon yang terurut nama belakang lalu nama depan. Urutan kolom
  menentukan query mana yang terbantu. Aturan praktis: kolom **equality**
  (`=`) dulu, kolom **range** (`>`, `BETWEEN`) sesudahnya.
- **Mekanisme:** Index `(a, b)` mencari cepat lewat `a`, atau `a` dan `b`
  bersama. Aturan klasik **leftmost prefix**: query yang hanya menyebut `b`
  tidak bisa melompat ke tempat yang tepat, karena `b` hanya terurut di dalam
  tiap `a`. Pada versi yang lebih lama, planner lalu memilih `Seq Scan`, atau
  membaca seluruh index. Versi referensi punya **skip scan**: kalau `a` hanya
  punya sedikit nilai berbeda, planner mencari `b` di tiap nilai `a` satu per
  satu (di plan: `Index Searches` kurang lebih jumlah nilai berbeda + 1). Skip
  scan menolong hanya saat kolom pertama **kardinalitas rendah**. Untuk
  kolom pertama dengan puluhan ribu nilai (mis. `user_id`), ongkosnya terlalu
  besar dan planner kembali ke `Seq Scan`. Aturan urutan tetap berlaku:
  `(status, created_at)` untuk `status = X AND created_at >= T` membaca
  satu rentang yang rapat. `(created_at, status)` membaca seluruh rentang waktu
  semua status, lalu menyaring `status` di dalam index.
- **Analogi:** Buku telepon (nama belakang, nama depan). Mencari "Susanto, Budi"
  mudah. Mencari semua "Budi" tanpa tahu nama belakangnya berarti menelusuri
  tiap bagian nama belakang. Kalau nama belakang cuma ada empat, itu masih
  murah (skip scan). Kalau ada 50.000 nama belakang, lebih baik baca semua.
  Analogi berhenti di sini: skip scan dipilih planner atas dasar hitungan biaya
  dan statistik, bukan karena kamu memintanya.
- **Contoh konkret:** Dengan hanya `(status, created_at)` dan filter hanya
  `created_at` untuk 1 jam terakhir, versi referensi memakai index itu (`Index
  Searches: 5`, karena 4 nilai `status`), dan versi yang lebih lama
  memakai `Seq Scan`. Dengan `(user_id, created_at)` dan filter yang sama,
  keduanya memakai `Seq Scan`.
- **Salah kaprah umum:** (1) "Leftmost prefix berarti index `(status,
  created_at)` tidak pernah dipakai untuk `created_at` saja." Itu benar di versi
  yang lebih lama dan tidak lagi pasti di versi referensi, tergantung
  kardinalitas kolom pertama. Uji di versimu, jangan menghafal. (2) "Skip scan
  membuat urutan kolom tidak penting." Tetap penting: skip scan lebih lambat
  daripada index yang kolom pertamanya cocok. (3) "Makin banyak kolom, makin
  bagus." Tiap kolom menambah ukuran dan beban tulis.
- **Pendalaman:** [S] Kolom `ORDER BY` bisa ikut diurutkan oleh index:
  `(status, created_at)` melayani `WHERE status = X ORDER BY created_at`.
  [B] Index pada ekspresi dan kolom `DESC`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tabel punya index `(status, created_at)`. Query A:
  `WHERE status = 'PENDING' AND created_at >= T`. Query B: `WHERE created_at >= T`.
  Apa yang terjadi di versi yang lebih lama, apa yang bisa terjadi di versi
  referensi, dan kenapa hasilnya beda kalau indexnya `(user_id, created_at)`?
- **Pertanyaan varian:** Kamu harus memilih `(status, created_at)` atau
  `(created_at, status)` untuk Query A. Mana, dan kenapa selisihnya bisa
  kecil kalau `status` yang dicari adalah `COMPLETED`?
- **Kriteria tuntas:** Query A memakai index penuh di kedua versi (equality
  lalu range, satu rentang rapat). Query B: versi lama tidak bisa memakainya
  efektif (leftmost prefix), jadi `Seq Scan`. Versi referensi bisa memakai skip
  scan karena `status` hanya punya sedikit nilai. Untuk `user_id` (puluhan ribu
  nilai) skip scan terlalu mahal, jadi tetap `Seq Scan`. Varian: `(status,
  created_at)`: equality dulu, range sesudahnya. Untuk `COMPLETED` (kurang
  lebih 85 persen baris), `status` hampir tidak menyaring, jadi dua urutan
  membaca hampir sama banyak entri.
- **Jawaban keliru yang lazim:** "Urutan kolom tidak berpengaruh, index kan
  berisi kolom yang sama." "Skip scan menghapus aturan leftmost prefix."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan hanya `(status, created_at)`,
  apakah query 1 jam terakhir yang hanya memfilter `created_at` memakai index? Dan
  dengan hanya `(user_id, created_at)`? Untuk `status = 'PENDING'` 7 hari,
  mana yang tercepat: `(created_at)`, `(status, created_at)`, atau
  `(created_at, status)`?
- **Perintah:**
  ```
  cat > sql/l1.sql <<'SQL'
  SELECT max(created_at) - interval '1 hour' AS batas FROM transactions \gset
  EXPLAIN (ANALYZE, BUFFERS) SELECT count(*), sum(amount) FROM transactions WHERE created_at >= :'batas';
  SQL
  cat > sql/l2.sql <<'SQL'
  SELECT max(created_at) - interval '7 days' AS batas FROM transactions \gset
  EXPLAIN (ANALYZE, BUFFERS) SELECT count(*), sum(amount) FROM transactions WHERE status = 'PENDING' AND created_at >= :'batas';
  SQL
  pl -c "DROP INDEX IF EXISTS idx_created"
  pl -c "CREATE INDEX idx_sc ON transactions (status, created_at)" -c "ANALYZE transactions"
  pl -f /sql/l1.sql | grep -E "Scan (on|using)|Index Searches|Execution Time"
  pl -c "DROP INDEX idx_sc" -c "CREATE INDEX idx_uc ON transactions (user_id, created_at)" -c "ANALYZE transactions"
  pl -f /sql/l1.sql | grep -E "Scan (on|using)|Execution Time"
  pl <<'SQL' | grep -E "Scan (on|using)|Index Searches|Buffers: shared hit=[0-9]+( read=[0-9]+)?$|Execution Time" | head -5
  SET enable_seqscan = off;
  SET enable_bitmapscan = off;
  \i /sql/l1.sql
  SQL
  pl -c "DROP INDEX idx_uc"
  for ix in "idx_c (created_at)" "idx_sc (status, created_at)" "idx_cs (created_at, status)"; do
    n=${ix%% *}; d=${ix#* }
    pl -c "CREATE INDEX $n ON transactions $d" -c "ANALYZE transactions" > /dev/null
    echo "== $n $(pl -At -c "SELECT pg_size_pretty(pg_relation_size('$n'))")"
    pl -f /sql/l2.sql > /dev/null
    pl -f /sql/l2.sql | grep -E "Scan (on|using)|Index Cond|Execution Time"
    pl -c "DROP INDEX $n" > /dev/null
  done
  ```
  `l1.sql` memfilter hanya `created_at` (1 jam), `l2.sql` memfilter `status =
  'PENDING'` dan `created_at` (7 hari). Lab memakai dua berkas yang sama. Folder
  `sql/` di host terpasang sebagai `/sql` di container.
- **Hasil diharapkan:** (a) `(status, created_at)`: `Index Scan using idx_sc`
  dengan `Index Searches: 5` dan `Execution Time` kurang dari 5 ms (versi
  referensi). Pada versi yang lebih lama: `Seq Scan` kurang lebih 30 ms. (b)
  `(user_id, created_at)`: `Parallel Seq Scan` kurang lebih 30 ms. Dengan
  `enable_seqscan` dan `enable_bitmapscan` off, `Index Scan using idx_uc` dengan
  `Index Searches: 1` membaca kurang lebih 8.500 buffer (seluruh index) dan
  kurang lebih 20 ms: lebih lambat dari `Seq Scan`, jadi planner benar. (c)
  `idx_c`: 43 MB, `Parallel Bitmap Heap Scan`, kurang lebih 30 ms (tak
  menang dari tanpa index). `idx_sc`: 75 MB, `Bitmap Heap Scan`,
  `Index Cond` memuat `status` dan `created_at` bersama, kurang lebih 6 ms.
  `idx_cs`: 75 MB, kurang lebih 12 ms (membaca seluruh rentang 7 hari lalu
  menyaring status). Hasil `rows` identik: 12525 di seed contoh. Urutannya
  stabil: `idx_sc` lebih cepat dari `idx_cs`, lebih cepat dari `idx_c`.
- **Gerbang 2:** Kalau mentee menyimpulkan "skip scan berarti urutan kolom tidak
  penting": minta ia membandingkan `Index Searches` dan waktu `idx_sc` pada
  query A dan query B, lalu menjelaskan apa yang berbeda di cara index dibaca.
