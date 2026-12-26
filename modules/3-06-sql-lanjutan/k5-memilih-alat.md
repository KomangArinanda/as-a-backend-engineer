# K5. Memilih alat: GROUP BY, window, LATERAL, FILTER, dan ROLLUP [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Satu pertanyaan sering punya tiga cara menulis. Memilih bukan soal
  selera. Tanyakan: **apakah saya perlu semua baris asal, atau satu baris per
  kelompok? Apakah kelompoknya sedikit atau banyak? Ada index yang
  mendukung?** Jawabannya menentukan alat.
- **Mekanisme:** (1) `GROUP BY` kalau kamu hanya butuh angka ringkasan
  per kelompok, baris asal tidak perlu. (2) **Window** kalau kamu butuh baris
  asal **dan** nilai kelompok/peringkat/tetangga di sampingnya. Top-N per grup
  dengan window membaca dan mengurutkan **seluruh** input, lalu membuang
  hampir semuanya. (3) **`LATERAL ... LIMIT N`**: subquery di `FROM` yang
  boleh merujuk kolom tabel di kirinya, dijalankan **sekali per baris kiri**.
  Untuk Top-N per grup, kamu menelusuri daftar grup (misalnya 500 merchant)
  dan mengambil N baris teratas tiap grup. Dengan index yang cocok
  (`merchant_id, amount DESC`) tiap putaran membaca N entri lalu berhenti:
  sangat cepat. **Tanpa** index, tiap putaran membaca seluruh tabel: jauh
  lebih lambat daripada window. Jadi `LATERAL` menang kalau **grup sedikit,
  isi tiap grup banyak, dan ada index**. Window menang kalau grup banyak atau
  tidak ada index. (4) **`FILTER (WHERE ...)`** membuat beberapa agregat
  bersyarat dalam **satu** pembacaan tabel: `count(*) FILTER (WHERE status =
  'FAILED')`, lebih jelas daripada `count(CASE WHEN ...)` dan tanpa join
  berulang. (5) **`ROLLUP` dan `GROUPING SETS`** menghitung beberapa tingkat
  agregasi sekaligus (per metode, per metode dan status, total keseluruhan)
  dalam satu query. Baris subtotal memakai `NULL` di kolom yang dirangkum, dan
  fungsi `GROUPING(kolom)` membedakan "NULL asli" dari "NULL rangkuman".
- **Analogi:** Kasir minimarket. `GROUP BY` seperti struk total per rak.
  Window seperti struk yang tetap menulis tiap barang, dengan kolom "peringkat
  harga di raknya". `LATERAL` seperti petugas yang berjalan ke tiap rak dan
  mengambil tiga barang termurah: cepat kalau raknya sedikit dan sudah
  tersusun menurut harga, lambat kalau tiap rak harus ditumpahkan dulu.
- **Salah kaprah umum:** (1) "Window selalu lebih modern, jadi lebih baik."
  Untuk Top-N dari grup yang sedikit dan besar dengan index, `LATERAL`
  bisa puluhan kali lebih cepat. (2) "`LATERAL` selalu lebih cepat." Tanpa
  index ia bisa jauh lebih lambat. (3) "`ROLLUP` menggantikan `UNION ALL` dari
  beberapa `GROUP BY`." Hasilnya sama, tetapi `ROLLUP` hanya membaca tabel
  sekali.
- **Pendalaman:** [S] `CUBE` (semua kombinasi), `DISTINCT ON` untuk "satu
  baris per grup". [B] `FILTER` pada window function.

## Tambahan untuk halaman
`CROSS JOIN LATERAL` membuang baris kiri yang subquery-nya kosong, seperti
inner join. `DISTINCT ON (kolom)` mengambil baris pertama tiap grup menurut
`ORDER BY`. Studi kasus di halaman: dashboard yang menggabung dua `GROUP BY`
kehilangan kanal tanpa kegagalan; `FILTER` memperbaikinya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua kebutuhan: (a) beranda menampilkan 5 pesanan terbaru untuk
  20 toko pilihan dari 10 juta pesanan, (b) laporan malam: pesanan terbesar tiap
  pelanggan, 400 ribu pelanggan, tanpa index yang cocok. Pilih alat untuk
  masing-masing, sebut index bila perlu, dan bagaimana kamu membuktikan
  pilihanmu.
- **Pertanyaan varian:** Tiap baris pesanan harus menampilkan persentasenya
  terhadap omzet tokonya. Rekanmu memakai `GROUP BY` lalu join balik. Alat apa
  yang lebih pas, dan kapan `GROUP BY` saja tetap pilihan benar?
- **Kriteria tuntas:** (a) `LATERAL ... ORDER BY dibuat DESC LIMIT 5` dengan
  index `(toko_id, dibuat DESC)`. (b) Window `ROW_NUMBER` (atau `DISTINCT ON`),
  satu kali baca dan urut; `LATERAL` 400 ribu putaran tanpa index buruk. Bukti:
  `EXPLAIN (ANALYZE)` pada data seukuran nyata. Varian:
  `amount / sum(amount) OVER (PARTITION BY toko_id)`; `GROUP BY` cukup kalau
  hanya butuh satu baris per toko.
- **Jawaban keliru yang lazim:** "`LATERAL` pasti menang." "Window tidak bisa
  dipakai tanpa index."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Window tanpa index untuk 500 merchant:
  kira-kira satu detik, sepuluh detik, atau semenit? `LATERAL` dengan index? Dan
  `LATERAL` tanpa index (kamu akan memberi batas waktu 5 detik): selesai
  atau dibatalkan?
- **Perintah:** (di `~/labs/db`)
  ```
  cat > sql/w.sql <<'SQL'
  SELECT merchant_id, id, amount FROM (
    SELECT merchant_id, id, amount,
           row_number() OVER (PARTITION BY merchant_id ORDER BY amount DESC, id) AS rn
    FROM transactions WHERE status = 'COMPLETED') x
  WHERE rn <= 3 ORDER BY merchant_id, rn
  SQL
  cat > sql/l.sql <<'SQL'
  SELECT m.merchant_id, t.id, t.amount
  FROM (SELECT DISTINCT merchant_id FROM transactions) m
  CROSS JOIN LATERAL (
    SELECT id, amount FROM transactions
    WHERE merchant_id = m.merchant_id AND status = 'COMPLETED'
    ORDER BY amount DESC, id LIMIT 3) t
  ORDER BY m.merchant_id, t.amount DESC, t.id
  SQL
  echo "== window, tanpa index"; ex "$(cat sql/w.sql)"
  echo "== lateral, tanpa index, batas 5 detik"
  pl -c "SET statement_timeout = '5s'" -c "$(cat sql/l.sql)" 2>&1 | tail -1
  pl -c "CREATE INDEX idx_tmp_m ON transactions (merchant_id, amount DESC, id)" -c "VACUUM ANALYZE transactions"
  echo "== window, dengan index"; ex "$(cat sql/w.sql)"
  echo "== lateral, dengan index"; ex "$(cat sql/l.sql)"
  pl -At -f /sql/w.sql | md5sum
  pl -At -f /sql/l.sql | md5sum
  pl -At -f /sql/w.sql | wc -l
  pl -c "DROP INDEX idx_tmp_m"
  pl -c "SELECT payment_method, count(*) AS semua, count(*) FILTER (WHERE status = 'FAILED') AS gagal, round(100.0 * count(*) FILTER (WHERE status = 'FAILED') / count(*), 2) AS pct_gagal, sum(amount) FILTER (WHERE status = 'COMPLETED') AS omzet FROM transactions GROUP BY ROLLUP (payment_method) ORDER BY payment_method"
  pl -c "SELECT GROUPING(payment_method) AS g_metode, GROUPING(status) AS g_status, payment_method, status, count(*) FROM transactions WHERE payment_method IN ('CARD','QRIS') GROUP BY ROLLUP (payment_method, status) ORDER BY 1, 2, 3, 4"
  pl -c "SELECT payment_method, status, count(*) FROM transactions GROUP BY GROUPING SETS ((payment_method), (status), ()) ORDER BY 1, 2"
  ```
- **Hasil diharapkan:** Window tanpa index: `Sort` besar (`external merge`, puluhan
  MB) dan `Seq Scan`, kurang lebih 1 sampai 5 detik. `LATERAL` tanpa index:
  `ERROR:  canceling statement due to statement timeout` (tanpa batas ia
  butuh puluhan detik karena 500 kali membaca tabel). Dengan index: window kini
  memakai `Index Scan using idx_tmp_m` tetapi tetap membaca 1,7 juta baris,
  kurang lebih 2 sampai 10 detik (tidak lebih baik, bahkan bisa lebih lambat). `LATERAL`: `Index Scan using
  idx_tmp_m` dengan `Index Searches: 500` dan `Limit`, kurang lebih 0,1 sampai 1 detik
  (sebagian besar untuk membuat daftar merchant lewat `DISTINCT`).
  Kedua hash sama, dan `1500` baris (500 x 3). `FILTER`: `CARD 300853|15065|5.01`,
  `EWALLET 400324|20051|5.01`, `QRIS 700161|35076|5.01`, `VA_BCA 498913|24925|5.00`,
  `VA_MANDIRI 99749|5053|5.07`, ditambah baris total `2000000|100170|5.01`
  dengan `payment_method` kosong. `ROLLUP` dua kolom (CARD dan QRIS):
  sebelas baris, dengan `g_status = 1` untuk subtotal per metode (`300853`
  dan `700161`) dan `1|1` untuk total `1001014`. `GROUPING SETS`: sepuluh baris
  (lima metode, empat status, satu total `2000000`).
- **Gerbang 2:** Kalau mentee menyimpulkan `LATERAL` selalu menang: minta
  ia membaca ulang pengukuran tanpa index dan menyebut apa yang berubah.
