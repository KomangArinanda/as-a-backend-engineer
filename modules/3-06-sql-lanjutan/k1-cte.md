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

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Query mencari user yang total belanjanya di atas rata-rata
  semua user. Versi subquery menulis blok `SELECT user_id, sum(amount) ...
  GROUP BY user_id` dua kali. Apa bedanya dengan versi CTE bernama `per_user`
  yang dipakai dua kali, bagaimana kamu membuktikannya dari plan, dan apakah
  hasil keduanya sama?
- **Pertanyaan varian:** Kamu menulis `WITH r AS MATERIALIZED (SELECT * FROM
  transactions WHERE status = 'REFUNDED') SELECT ... FROM r WHERE user_id =
  12345` dan ada index di `user_id`. Apa yang terjadi dibanding tanpa
  `MATERIALIZED`, dan kapan `MATERIALIZED` justru berguna?
- **Kriteria tuntas:** Versi subquery menghitung agregat dua kali (dua
  `Seq Scan` pada `transactions`), versi CTE sekali (satu `Seq Scan`, lalu
  `CTE Scan` dua kali). Hasil sama (`24339`). Varian: `MATERIALIZED` memaksa
  membaca semua baris REFUNDED dulu, lalu menyaring `user_id` di `CTE Scan`:
  index `user_id` tidak terpakai. Tanpa `MATERIALIZED`, filter masuk ke dalam
  dan index dipakai. `MATERIALIZED` berguna kalau isi CTE mahal dan dipakai
  berulang, atau kamu sengaja ingin membatasi apa yang dilihat planner.
- **Jawaban keliru yang lazim:** "CTE selalu lebih lambat karena dihitung
  dulu." "Subquery dan CTE selalu sama." "`MATERIALIZED` membuat query cepat."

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
  `Parallel Seq Scan on transactions`, kurang lebih 550 sampai 650 ms. Plan `c2`:
  `CTE per_user`, **satu** `Parallel Seq Scan`, dan dua `CTE Scan on per_user`,
  kurang lebih setengah waktu `c1` (milikmu berbeda). Sekali, inline:
  `Bitmap Heap Scan` dengan `Bitmap Index Scan on idx_tmp_user`, `Index Cond:
  (user_id = 12345)`, `Filter` status, kurang dari 1 ms, tanpa `CTE Scan`.
  Sekali, `MATERIALIZED`: `CTE r`, `Parallel Seq Scan` dengan `Filter` status,
  lalu `CTE Scan on r` dengan `Filter: (user_id = 12345)` dan `Rows Removed by
  Filter` kurang lebih 40 ribu, puluhan milidetik. Dua kali: `CTE u` dengan
  dua `CTE Scan`. Dua kali, `NOT MATERIALIZED`: dua akses index terpisah,
  tanpa `CTE`. View: plan **sama** dengan inline (tanpa node view).
- **Gerbang 2:** Kalau mentee menduga CTE "selalu dihitung dulu": minta ia
  menunjuk di plan `inline` mana yang membuktikan isi CTE ditempel ke query
  utama (`Index Cond` pada `user_id`, tanpa baris `CTE`).
