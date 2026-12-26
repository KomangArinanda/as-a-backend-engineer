# K1. Sargability: predikat yang bisa memakai index [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Predikat yang **sargable** (Search ARGument ABLE) adalah kondisi
  `WHERE` yang bisa dijawab index dengan melompat ke tempat yang tepat. Index
  B-tree menyimpan nilai **kolom apa adanya**. Begitu kamu membungkus kolom
  dengan fungsi, cast, atau hitungan (`date(created_at)`, `lower(trx_code)`,
  `user_id + 0`), index tidak bisa dipakai, karena yang tersimpan bukan hasil
  fungsi itu. Index-nya ada, planner tidak salah, kamu yang menulis
  query dengan cara yang tidak bisa dicari.
- **Mekanisme:** Aturan praktis: **kolom di sisi kiri, polos**. Pindahkan
  pekerjaan ke sisi konstanta. (1) `date(created_at) = '2026-12-21'` menjadi
  rentang `created_at >= '2026-12-21' AND created_at < '2026-12-22'`.
  (2) `lower(trx_code) = 'trx...'` menjadi `trx_code = upper('trx...')`
  kalau data tersimpan seragam, atau pasang **expression index** `CREATE INDEX
  ON transactions (lower(trx_code))` kalau memang harus tidak peka huruf besar.
  Query harus memakai ekspresi yang **sama persis** dengan index. (3) `LIKE
  'TRX00000123%'` (awalan) bisa memakai index, tetapi di database dengan
  collation bukan `C` (umumnya begitu) index biasa **tidak** dipakai, dan kamu
  butuh index dengan operator class `text_pattern_ops`. `LIKE '%12345'`
  (akhiran atau tengah) tidak bisa memakai B-tree apa pun. (4) **Tipe tidak
  cocok**: `user_id = 12345.0` membandingkan `bigint` dengan `numeric`, jadi
  kolom di-cast per baris dan index diabaikan. Literal tanpa titik
  desimal aman. Parameter yang dikirim aplikasi sebagai `numeric` (misalnya
  `BigDecimal`) bisa menjebak persis begini. (5) `OR`: kalau **tiap cabang**
  punya index, planner bisa menggabungkannya (`BitmapOr`). Kalau satu cabang
  tidak punya index (misalnya `status`), seluruh query jatuh ke `Seq Scan`.
  Cara membuktikannya selalu sama: baca plan. `Filter:` berarti baris dibaca
  dulu lalu disaring, `Index Cond:` berarti index dipakai untuk mencari.
  Perhatikan juga: `date(created_at)` bergantung pada zona waktu sesi, jadi
  saat menulis ulang jadi rentang, pakai zona waktu yang sama dengan maksudmu.
  Dua catatan lagi. (a) B-tree juga menyimpan `NULL`, jadi `kolom IS NULL` bisa
  dicari lewat index. Perbandingan seperti `NULL > 0` tidak pernah benar.
  (b) Sargable berarti index **bisa** dipakai, bukan pasti dipakai: kalau hampir
  semua baris cocok, planner wajar memilih membaca semuanya (3-04).
- **Analogi:** Buku telepon terurut nama belakang. Mencari "Susanto" mudah.
  Mencari semua orang yang nama belakangnya **berakhiran** "anto", atau yang
  panjang namanya genap, berarti membaca seluruh buku, karena urutannya tidak
  menolong. Analogi berhenti di sini: bagi buku telepon kamu bisa minta
  daftar kedua yang diurutkan menurut huruf terakhir (expression index), dan
  database memang bisa, dengan harga ruang dan waktu tulis.
- **Salah kaprah umum:** (1) "Index sudah ada, jadi query pasti cepat."
  Index hanya dipakai kalau predikatnya sargable. (2) "Fungsi pada kolom itu
  sepele, planner pasti pintar." Planner tidak membalik fungsi buatanmu.
  (3) "Tambah index lagi di `created_at`." Index kedua tidak menolong:
  query yang sama tetap tidak bisa memakainya. Perbaiki query-nya dulu.
- **Pendalaman:** [S] Expression index butuh fungsi `IMMUTABLE`, dan itu
  sebabnya `date(timestamptz)` tidak bisa dijadikan index biasa (bergantung
  zona waktu). [B] `pg_trgm` untuk `LIKE '%x%'`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Query `WHERE coalesce(diskon, 0) > 0` di tabel besar berjalan
  `Seq Scan`, padahal index di `diskon` ada dan hanya sekitar 5 persen baris
  yang diskonnya di atas nol. Tulis ulang supaya index bisa dipakai, dan
  jelaskan kenapa hasilnya tetap sama, termasuk untuk baris `diskon` `NULL`.
- **Pertanyaan varian:** Rekan mengubah `coalesce(diskon, 0) = 0` menjadi
  `diskon = 0 OR diskon IS NULL`. Sekitar 95 persen baris cocok, dan waktunya
  tidak membaik. Apakah tulisan ulangnya salah?
- **Kriteria tuntas:** `coalesce` membungkus kolom, jadi index `diskon` tidak bisa
  mencari. Tulis `diskon > 0`: `NULL > 0` bernilai tidak diketahui, sehingga baris
  `NULL` tidak lolos, sama seperti `0 > 0`. Bukti: `Index Cond: (diskon > 0)` dan
  `count(*)` sama. Varian: tidak salah, hasilnya setara. Sargable hanya berarti
  index **bisa** dipakai. Kalau hampir semua baris cocok, membaca hampir
  semuanya memang perlu, jadi index tidak menghemat apa-apa.
- **Jawaban keliru yang lazim:** "`diskon > 0` kehilangan baris yang seharusnya
  ikut." "Kalau belum lebih cepat berarti belum sargable."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan index di `created_at`, apakah
  `date(created_at) = hari` memakainya? Berapa kali lebih cepat versi rentang
  (kira-kira 10x, 50x, 500x)? Untuk `user_id = 12345.0`, apakah index `user_id`
  dipakai? Untuk `LIKE 'TRX00000123%'`, apakah index biasa pada `trx_code`
  dipakai?
- **Perintah:** (di `~/labs/db`, `pl` dan `ex` dari `index.md`)
  ```
  cat > sql/s1.sql <<'SQL'
  SELECT date(max(created_at)) - 1 AS hari FROM transactions \gset
  EXPLAIN (ANALYZE) SELECT count(*) FROM transactions WHERE date(created_at) = :'hari';
  SQL
  cat > sql/s2.sql <<'SQL'
  SELECT date(max(created_at)) - 1 AS hari FROM transactions \gset
  EXPLAIN (ANALYZE) SELECT count(*) FROM transactions WHERE created_at >= :'hari' AND created_at < (:'hari'::date + 1);
  SQL
  pl -c "CREATE INDEX idx_created ON transactions (created_at)" -c "VACUUM (ANALYZE) transactions"
  for f in s1 s2; do
    echo "== $f"; pl -f /sql/$f.sql > /dev/null
    pl -f /sql/$f.sql | grep -E "Scan.*(on|using)|Filter|Rows Removed|Index Cond|Heap Fetches|Execution Time"
  done
  pl -c "DROP INDEX idx_created"
  ```
  Lalu empat jebakan lain, masing-masing dengan index yang sesuai:
  ```
  pl -c "CREATE INDEX idx_user ON transactions (user_id)" -c "CREATE INDEX idx_code ON transactions (trx_code)" -c "ANALYZE transactions"
  ex "SELECT * FROM transactions WHERE user_id = 12345"
  ex "SELECT * FROM transactions WHERE user_id + 0 = 12345"
  ex "SELECT * FROM transactions WHERE user_id = 12345.0"
  ex "SELECT * FROM transactions WHERE user_id = 12345 OR status = 'FAILED'"
  ex "SELECT * FROM transactions WHERE lower(trx_code) = 'trx0000012345'"
  pl -c "CREATE INDEX idx_code_lower ON transactions (lower(trx_code))" -c "ANALYZE transactions"
  ex "SELECT * FROM transactions WHERE lower(trx_code) = 'trx0000012345'"
  ex "SELECT * FROM transactions WHERE trx_code LIKE 'TRX00000123%'"
  pl -c "CREATE INDEX idx_code_pat ON transactions (trx_code text_pattern_ops)" -c "ANALYZE transactions"
  ex "SELECT * FROM transactions WHERE trx_code LIKE 'TRX00000123%'"
  ex "SELECT * FROM transactions WHERE trx_code LIKE '%12345'"
  pl -c "DROP INDEX idx_user, idx_code, idx_code_lower, idx_code_pat"
  ```
- **Hasil diharapkan:** `s1`: `Parallel Seq Scan` dengan `Filter: (date(created_at)
  = ...)`, `Rows Removed by Filter` kurang lebih 660 ribu per worker, kurang
  lebih 60 ms. `s2`: `Index Only Scan using idx_created` dengan `Index Cond`
  memuat dua batas, `Heap Fetches: 0`, kurang lebih 1 sampai 2 ms (selisih
  puluhan kali lipat, angka milikmu berbeda). Jumlah baris keduanya sama
  (tambahkan `count(*)` biasa untuk mengeceknya). Jebakan: `user_id = 12345`
  memakai `Bitmap Index Scan on idx_user` dan mengembalikan 49 baris. `user_id +
  0 = 12345` dan `user_id = 12345.0` sama-sama `Parallel Seq Scan` dengan
  `Filter` (yang kedua tertulis `(user_id)::numeric = 12345.0`).
  `OR status = 'FAILED'` juga `Seq Scan`, karena `status` tanpa index.
  `lower(trx_code)` tanpa expression index: `Seq Scan`. Dengan `idx_code_lower`:
  `Index Scan using idx_code_lower` dan `Index Cond: (lower(...) = ...)`.
  `LIKE 'TRX00000123%'` dengan index biasa: `Seq Scan` (collation bukan
  `C`). Dengan `text_pattern_ops`: `Index Scan using idx_code_pat` dengan
  `Index Cond` dua batas, 100 baris. `LIKE '%12345'`: tetap `Seq Scan`.
- **Gerbang 2:** Kalau mentee menjawab "planner salah pilih": minta ia menunjuk
  `Index Cond` di plan `s1`, lalu menjelaskan apa yang index simpan dan kenapa
  itu tidak cocok dengan `date(created_at)`.
