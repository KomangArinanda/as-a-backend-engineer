# K1. CTE (WITH): memecah query dan memahami kapan ia dihitung [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** CTE (Common Table Expression) adalah **nama untuk sebuah SELECT**
  yang kamu tulis di depan query utama dengan `WITH nama AS (...)`. Tujuannya
  keterbacaan: query analitik yang berlapis jadi urut dari atas ke bawah,
  satu langkah per nama. Isinya tetap SELECT biasa, jadi kamu bisa menjalankan
  tiap CTE sendiri untuk debugging. CTE bukan tabel: ia hidup selama satu
  statement.
- **Mekanisme:** Yang menarik adalah **kapan CTE dihitung**. Aturan di versi
  referensi: CTE yang dipakai **sekali**, tanpa efek samping, di-**inline**:
  planner menempelkannya ke query utama seperti subquery, jadi filter di luar
  bisa masuk ke dalam dan index bisa dipakai. CTE yang dipakai **lebih dari
  sekali** dihitung **sekali** lalu hasilnya dibaca ulang (di plan: `CTE per_user`
  dan beberapa `CTE Scan`). Kamu bisa memaksa: `AS MATERIALIZED` (hitung dulu
  sekali, tutup jalan masuk filter dari luar) atau `AS NOT MATERIALIZED`
  (tempel ke tiap pemakai). Di versi lama PostgreSQL, CTE **selalu** dihitung
  dulu, dan banyak artikel lama masih bilang begitu: jangan percaya tanpa
  `EXPLAIN` di versi yang kamu pakai. Subquery di `FROM` selalu di-inline. View
  juga di-inline (query-nya disimpan, bukan datanya). Pegangan memilih:
  subquery untuk satu pemakaian kecil, CTE untuk langkah bernama atau hasil
  yang dipakai berulang, view untuk logika yang dipakai banyak query dan
  perlu satu definisi.
- **Analogi:** CTE seperti menulis langkah resep dengan judul: "1. Siapkan
  kaldu, 2. Masak sayur dengan kaldu itu". Resepnya sama dengan versi satu
  paragraf, tetapi bisa dibaca. Analogi berhenti di sini: kalau "kaldu"
  dipakai dua langkah, koki yang pintar membuatnya sekali saja, dan kamu
  bisa menyuruhnya membuat dua kali.
- **Salah kaprah umum:** (1) "CTE selalu dihitung dulu, jadi lebih lambat
  dari subquery." Itu benar untuk versi lama, tidak untuk versi referensi.
  (2) "CTE membuat query lebih cepat." Ia hanya membuat lebih rapi. Yang
  mempercepat adalah dihitung sekali **kalau dipakai berulang**. (3) "Isi
  CTE bisa di-index." Hasil CTE tidak punya index. Dipakai berulang untuk
  tabel besar, simpan ke tabel sementara.
- **Pendalaman:** [S] CTE yang memuat `INSERT/UPDATE/DELETE ... RETURNING`
  selalu dijalankan sekali, apa pun pemakaiannya. [B] `WITH` bersarang dan
  CTE di dalam `INSERT ... SELECT`.

## Studi kasus di halaman
Ringkasan untuk mentor: CTE `lunas` yang dulu dipakai sekali lalu dipakai dua
kali berubah dari filter yang masuk ke index menjadi 1,7 juta baris yang
dimaterialisasi (tumpah ke disk). Perbaikan: pindahkan filter ke dalam CTE.
Angka di halaman diukur di VM uji dengan index sementara `(merchant_id)`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Laporan punya CTE `h` berisi omzet per merchant dari seluruh
  `transactions`. `h` dipakai dua kali: untuk baris yang tampil dan untuk
  rata-rata semua merchant. PM sekarang hanya mau baris merchant 7, rata-rata
  tetap semua merchant. Rekanmu menambah `NOT MATERIALIZED` "supaya filternya
  masuk". Apa yang berubah pada pembacaan tabel, apakah pasti lebih cepat, dan
  bagaimana kamu membuktikannya?
- **Pertanyaan varian:** Satu query memakai view agregasi `v_omzet` di dua
  tempat. Menurut kamu berapa kali tabel dasarnya dibaca, dan apa yang kamu
  tulis kalau ingin sekali saja?
- **Kriteria tuntas:** `NOT MATERIALIZED` menempel salinan isi CTE ke tiap
  pemakai, jadi agregasi dihitung dua kali. Salinan untuk baris tampil bisa
  menerima filter `merchant_id = 7` (dan memakai index kalau ada), salinan
  rata-rata tetap membaca semuanya. Tidak pasti lebih cepat: tergantung apakah
  akses tersaring jauh lebih murah daripada membaca ulang hasil. Buktinya
  `EXPLAIN (ANALYZE)` kedua versi: jumlah scan tabel, node `CTE`, dan waktu.
  Varian: view di-inline seperti subquery, jadi dibaca dua kali. Bungkus dalam
  CTE yang dipakai dua kali (atau `AS MATERIALIZED`).
- **Jawaban keliru yang lazim:** "`NOT MATERIALIZED` selalu lebih cepat."
  "View menyimpan hasil, jadi dibaca sekali."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Versi subquery menyentuh `transactions`
  berapa kali, versi CTE berapa kali? Kalau CTE hanya dipakai sekali dengan
  filter di luar, apakah plan menyebut `CTE Scan`? Dan apakah view berbeda
  dari subquery di plan?
- **Perintah:** (di `~/labs/db`, `pl` dan `ex` dari `index.md`)
  ```
  cat > sql/c1.sql <<'SQL'
  SELECT count(*) AS user_di_atas_rata_rata
  FROM (SELECT user_id, sum(amount) AS total FROM transactions WHERE status = 'COMPLETED' GROUP BY user_id) u
  WHERE u.total > (SELECT avg(total) FROM (SELECT user_id, sum(amount) AS total FROM transactions WHERE status = 'COMPLETED' GROUP BY user_id) a);
  SQL
  cat > sql/c2.sql <<'SQL'
  WITH per_user AS (
    SELECT user_id, sum(amount) AS total FROM transactions WHERE status = 'COMPLETED' GROUP BY user_id
  )
  SELECT count(*) AS user_di_atas_rata_rata
  FROM per_user WHERE total > (SELECT avg(total) FROM per_user);
  SQL
  pl -f /sql/c1.sql
  pl -f /sql/c2.sql
  for f in c1 c2; do echo "== $f"; ex "$(tr '\n' ' ' < sql/$f.sql | sed 's/;//')"; done
  pl -c "CREATE INDEX idx_tmp_user ON transactions (user_id)" -c "ANALYZE transactions"
  echo "== sekali, inline"; ex "WITH r AS (SELECT * FROM transactions WHERE status = 'REFUNDED') SELECT count(*) FROM r WHERE user_id = 12345"
  echo "== sekali, MATERIALIZED"; ex "WITH r AS MATERIALIZED (SELECT * FROM transactions WHERE status = 'REFUNDED') SELECT count(*) FROM r WHERE user_id = 12345"
  echo "== dua kali"; ex "WITH u AS (SELECT * FROM transactions WHERE user_id = 12345) SELECT (SELECT count(*) FROM u) AS n, (SELECT sum(amount) FROM u) AS total"
  echo "== dua kali, NOT MATERIALIZED"; ex "WITH u AS NOT MATERIALIZED (SELECT * FROM transactions WHERE user_id = 12345) SELECT (SELECT count(*) FROM u) AS n, (SELECT sum(amount) FROM u) AS total"
  pl -c "CREATE VIEW v_refunded AS SELECT * FROM transactions WHERE status = 'REFUNDED'" -c "ANALYZE transactions"
  echo "== view"; ex "SELECT count(*) FROM v_refunded WHERE user_id = 12345"
  pl -c "DROP VIEW v_refunded" -c "DROP INDEX idx_tmp_user"
  ```
- **Hasil diharapkan:** Kedua `pl -f` mencetak `24339`. Plan `c1`: **dua** baris
  `Parallel Seq Scan on transactions`, kurang lebih 0,5 sampai 5 detik tergantung mesin. Plan `c2`:
  `CTE per_user`, **satu** `Parallel Seq Scan`, dan dua `CTE Scan on per_user`,
  lebih cepat dari `c1` karena satu scan (kami ukur sekitar 0,8 kali `c1`, milikmu berbeda). Sekali, inline:
  `Bitmap Heap Scan` dengan `Bitmap Index Scan on idx_tmp_user`, `Index Cond:
  (user_id = 12345)`, `Filter` status, beberapa milidetik atau kurang, tanpa `CTE Scan`.
  Sekali, `MATERIALIZED`: `CTE r`, `Parallel Seq Scan` dengan `Filter` status,
  lalu `CTE Scan on r` dengan `Filter: (user_id = 12345)` dan `Rows Removed by
  Filter` kurang lebih 40 ribu, puluhan sampai ratusan milidetik. Dua kali: `CTE u` dengan
  dua `CTE Scan`. Dua kali, `NOT MATERIALIZED`: dua akses index terpisah,
  tanpa `CTE`. View: plan **sama** dengan inline (tanpa node view).
- **Gerbang 2:** Kalau mentee menduga CTE "selalu dihitung dulu": minta ia
  menunjuk di plan `inline` mana yang membuktikan isi CTE ditempel ke query
  utama (`Index Cond` pada `user_id`, tanpa baris `CTE`).
