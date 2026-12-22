# Break-it

Hanya di lab (`~/labs/db`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil,
`transactions` hanya punya primary key, tabel `categories` berisi 85 baris,
serta `pl` dan `ex` sudah didefinisikan (lihat `index.md`). Jangan beri tahu
mentee isi sabotase sebelum dia mencoba mendiagnosis. Skenario 2 bekerja di
salinan `categories_rusak`, jadi `categories` tidak disentuh.

## Skenario 1: "Top 3" yang salah diam-diam
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  cat > sql/aktif.sql <<'SQL'
  WITH p AS (
    SELECT user_id, payment_method, count(*) AS n
    FROM transactions WHERE status = 'COMPLETED' GROUP BY user_id, payment_method
  ), r AS (
    SELECT *, row_number() OVER (PARTITION BY payment_method ORDER BY n DESC) AS rn FROM p
  )
  SELECT payment_method, user_id, n FROM r WHERE rn <= 3 ORDER BY payment_method, n DESC, user_id;
  SQL
  pl -f /sql/aktif.sql
  pl -At -c "SET max_parallel_workers_per_gather = 0" -f /sql/aktif.sql | grep MANDIRI
  ```
  Beri tahu mentee: "Laporan 'tiga pelanggan paling aktif per metode
  pembayaran' (paling banyak transaksi COMPLETED) selalu tiga baris dan
  tidak pernah error. Pelanggan VA_MANDIRI komplain: 'kami sama-sama
  sembilan transaksi, kenapa kami tidak masuk?'. Cari tahu kenapa."
- **Gejala:** Lima metode, tiga baris tiap metode, tidak ada error. Untuk
  `VA_MANDIRI` ketiganya punya `n = 9` (kurang lebih user `1603`, `36855`,
  `37510`). Dengan `max_parallel_workers_per_gather = 0` tiga user itu
  **berganti** (misalnya `5288`, `18710`, `37510`, dan daftarnya sendiri bisa berubah antar mesin), padahal data dan query
  sama. Angka milikmu bisa berbeda, tetapi daftar tiga baris itu tidak
  dijamin sama.
- **Petunjuk 1 (penuntun):** Hitung berapa user `VA_MANDIRI` yang punya
  jumlah transaksi tertinggi: `SELECT n, count(*) FROM (SELECT user_id,
  count(*) AS n FROM transactions WHERE status = 'COMPLETED' AND
  payment_method = 'VA_MANDIRI' GROUP BY user_id) q GROUP BY n ORDER BY n DESC
  LIMIT 3`. Apa arti angkanya?
- **Petunjuk 2 (arah):** Kalau enam user seri di peringkat satu, apa yang
  memutuskan tiga yang kebagian nomor 1, 2, 3? Ada yang menulis keputusan itu?
- **Akar masalah:** `ORDER BY n DESC` tidak membedakan user yang seri, jadi
  `ROW_NUMBER` memberi nomor 1 sampai 3 kepada tiga dari enam dengan urutan
  yang kebetulan dibaca database. Hasil bergantung plan (jumlah worker,
  urutan baca), bukan aturan bisnis. Menyebutnya "bug" kurang tepat: query
  menjawab pertanyaan yang tidak pernah diputuskan.
- **Perbaikan benar:** **Putuskan arti "teratas" saat seri**, lalu pilih
  fungsi yang cocok. Jangan menambah `LIMIT` atau berganti fungsi tanpa
  keputusan. Dua jawaban sah:
  ```
  cat > sql/aktif_a.sql <<'SQL'
  WITH p AS (
    SELECT user_id, payment_method, count(*) AS n, sum(amount) AS total
    FROM transactions WHERE status = 'COMPLETED' GROUP BY user_id, payment_method
  ), r AS (
    SELECT *, row_number() OVER (PARTITION BY payment_method ORDER BY n DESC, total DESC, user_id) AS rn FROM p
  )
  SELECT payment_method, user_id, n, total FROM r WHERE rn <= 3 ORDER BY payment_method, rn;
  SQL
  cat > sql/aktif_b.sql <<'SQL'
  WITH p AS (
    SELECT user_id, payment_method, count(*) AS n
    FROM transactions WHERE status = 'COMPLETED' GROUP BY user_id, payment_method
  ), r AS (
    SELECT *, rank() OVER (PARTITION BY payment_method ORDER BY n DESC) AS rk FROM p
  )
  SELECT payment_method, user_id, n, rk FROM r WHERE rk <= 3 ORDER BY payment_method, rk, user_id;
  SQL
  pl -f /sql/aktif_a.sql | grep -E "CARD|MANDIRI"
  for p in 2 0; do pl -At -c "SET max_parallel_workers_per_gather = $p" -f /sql/aktif_a.sql | grep -v '^SET' | md5sum; done
  pl -f /sql/aktif_b.sql | grep -c MANDIRI
  pl -At -f /sql/aktif_b.sql | wc -l
  ```
  Pilihan A: **tepat tiga baris**, seri diputus oleh aturan tertulis (total
  belanja terbesar, lalu `user_id`). Dua hash `md5sum` identik: hasil stabil
  di plan apa pun. Untuk `CARD`: `12069` (17), lalu `5846` dan `40175` (16,
  total berbeda). Pilihan B: **semua yang seri ikut**: `VA_MANDIRI` menampilkan
  enam baris, dan seluruh laporan 25 baris. Pilih A kalau laporan harus
  tepat N (hadiah, kuota). Pilih B kalau yang seri tidak boleh dirugikan.
  Tulis keputusannya di komentar query atau dokumen, dan jangan memakai
  `DENSE_RANK <= 3` tanpa sadar: untuk `VA_MANDIRI` ia mengeluarkan 86 baris.
- **Pemulihan lab:** `rm -f sql/aktif.sql sql/aktif_a.sql sql/aktif_b.sql`.
  Tidak ada data yang diubah.
- **Pertanyaan pencegahan:** "Bagaimana kamu menemukan laporan 'top N' yang
  tidak stabil sebelum pelanggan komplain?" (Jalankan query dengan pengaturan
  plan berbeda dan bandingkan, uji dengan data yang sengaja seri, dan jadikan
  "apa keputusan untuk seri?" pertanyaan wajib di code review.)

## Skenario 2: Recursive CTE yang tidak pernah selesai
- **Prasyarat:** skenario 1 sudah dipulihkan, `categories` berisi 85 baris.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  pl -c "CREATE TABLE categories_rusak AS TABLE categories" -c "ALTER TABLE categories_rusak ADD PRIMARY KEY (id)"
  pl -c "UPDATE categories_rusak SET parent_id = 66 WHERE id = 1"
  cat > sql/sub.sql <<'SQL'
  WITH RECURSIVE sub AS (
    SELECT id, parent_id, name, 1 AS depth FROM categories_rusak WHERE id = 6
    UNION ALL
    SELECT c.id, c.parent_id, c.name, s.depth + 1 FROM categories_rusak c JOIN sub s ON c.parent_id = s.id
  )
  SELECT count(*) AS baris, max(depth) AS terdalam FROM sub;
  SQL
  pl -At -c "SELECT temp_files, temp_bytes FROM pg_stat_database WHERE datname = 'idplab'"
  pl -c "SET statement_timeout = '3s'" -f /sql/sub.sql
  pl -At -c "SELECT temp_files, temp_bytes FROM pg_stat_database WHERE datname = 'idplab'"
  ```
  Beri tahu mentee: "Setelah migrasi data kategori, halaman 'subkategori'
  menggantung. Query pohon tidak selesai, dan DBA bilang disk sementara
  terisi. Kami sudah memasang timeout 3 detik di sini supaya aman. Cari
  tahu kenapa, dan jangan menunggu tanpa timeout."
- **Gejala:** `ERROR:  canceling statement due to statement timeout`. Dua angka
  `temp_bytes` sebelum dan sesudah: naik puluhan MB hanya dalam tiga detik (file
  sementara untuk baris yang terus bertambah). Tanpa timeout, query
  berjalan sampai disk atau kesabaran habis. Gejala kedua, lebih diam:
  query pohon dari root (`WHERE parent_id IS NULL`) pada tabel rusak yang
  sama **berhasil** tetapi mengeluarkan 68 baris, bukan 85. Satu subpohon
  hilang tanpa pesan.
- **Petunjuk 1 (penuntun):** Jalankan hanya anchor-nya lalu putaran demi
  putaran lewat `LIMIT 12` pada query yang sama (tanpa `count`). Id apa
  yang muncul berulang, di putaran berapa?
- **Petunjuk 2 (arah):** Tabel ini seharusnya pohon. Siapa induk dari id 1
  sekarang, dan apakah id itu turunan dari id 1?
- **Akar masalah:** Migrasi menaruh `parent_id = 66` pada kategori 1, padahal
  66 adalah cucu-cicit kategori 1. Terbentuk siklus empat simpul
  (1, 66, 26, 6). Constraint tidak menolaknya: `CHECK (parent_id <> id)` hanya
  menolak menunjuk diri sendiri, dan foreign key hanya memeriksa induk ada.
  Recursive CTE tidak punya cara tahu bahwa ia kembali ke simpul yang sama.
- **Perbaikan benar:** Dua langkah, **keduanya perlu**. (1) Query tidak boleh
  berputar walau data rusak: pakai `CYCLE`. (2) Temukan dan perbaiki datanya.
  ```
  cat > sql/sub_aman.sql <<'SQL'
  WITH RECURSIVE sub AS (
    SELECT id, parent_id, name, 1 AS depth FROM categories_rusak WHERE id = 6
    UNION ALL
    SELECT c.id, c.parent_id, c.name, s.depth + 1 FROM categories_rusak c JOIN sub s ON c.parent_id = s.id
  ) CYCLE id SET is_cycle USING jejak
  SELECT count(*) AS baris, count(*) FILTER (WHERE is_cycle) AS siklus FROM sub;
  SQL
  pl -f /sql/sub_aman.sql
  pl -c "WITH RECURSIVE naik AS (SELECT id AS mulai, id AS cur FROM categories_rusak UNION ALL SELECT n.mulai, c.parent_id FROM naik n JOIN categories_rusak c ON c.id = n.cur WHERE c.parent_id IS NOT NULL) CYCLE cur SET is_cycle USING jejak SELECT mulai FROM naik WHERE is_cycle AND cur = mulai ORDER BY mulai"
  pl -c "UPDATE categories_rusak SET parent_id = NULL WHERE id = 1"
  pl -c "SET statement_timeout = '3s'" -f /sql/sub.sql
  pl -At -c "WITH RECURSIVE t AS (SELECT id FROM categories_rusak WHERE parent_id IS NULL UNION ALL SELECT c.id FROM categories_rusak c JOIN t ON c.parent_id = t.id) SELECT count(*) FROM t"
  ```
  `CYCLE` membuat query selesai: `18|1`: delapan belas baris, satu bertanda
  `is_cycle` (kategori 6 muncul lagi). Query "naik" menunjuk anggota
  siklus: `1`, `6`, `26`, `66`. Setelah data diperbaiki (id 1 kembali root),
  `sub.sql` yang asli selesai: `4|3` (kategori 6, 26, 27, 66), dan hitungan dari
  root kembali `85`. Jangan hanya menambah `WHERE depth < 10`: query selesai
  tetapi diam-diam berisi duplikat. Jangan hanya memperbaiki satu baris tanpa
  mencari penyebab migrasinya. Jaring pengaman lain: `statement_timeout` dan
  `temp_file_limit` di role aplikasi.
- **Pemulihan lab:** `pl -c "DROP TABLE categories_rusak"` dan `rm -f
  sql/sub.sql sql/sub_aman.sql`. Lalu `pl -At -c "SELECT to_regclass('public.
  categories_rusak') IS NULL"` harus `t`, dan `categories` tetap 85 baris.
- **Pertanyaan pencegahan:** "Bagaimana mencegah siklus masuk lagi, dan
  bagaimana kamu mengetahuinya lebih cepat?" (Validasi di penulisan: trigger
  atau pemeriksaan aplikasi yang menolak `parent_id` ke turunannya, pemeriksaan
  berkala dengan query `CYCLE`, `statement_timeout` di setiap role aplikasi,
  dan alert untuk query rekursif yang berjalan lama.)
