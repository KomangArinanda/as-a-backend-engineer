# K2. Window function dasar: ranking, tie, dan Top-N per grup [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `GROUP BY` meringkas banyak baris jadi satu. **Window function**
  menghitung sesuatu **per kelompok tetapi mempertahankan setiap baris**.
  Bentuknya `fungsi() OVER (PARTITION BY kelompok ORDER BY urutan)`.
  `PARTITION BY` membagi baris ke kelompok (kosong berarti satu kelompok besar).
  `ORDER BY` di dalam `OVER` menentukan urutan **dalam kelompok** itu. Dengan
  begitu setiap baris bisa tahu "aku nomor berapa di kelompokku" tanpa
  kehilangan baris lain.
- **Mekanisme:** Tiga fungsi ranking, bedanya terlihat saat ada nilai
  sama (**tie**): `ROW_NUMBER()` memberi nomor unik 1, 2, 3, 4 dan memilih
  sendiri siapa yang lebih dulu di antara yang seri (**tidak ditentukan** kalau
  `ORDER BY` tidak membedakan mereka). `RANK()` memberi nomor sama untuk yang
  seri lalu **melompat**: 1, 2, 2, 2, 5. `DENSE_RANK()` memberi nomor sama
  tanpa lompat: 1, 2, 2, 2, 3. Window function dievaluasi **sesudah** `WHERE`,
  `GROUP BY`, dan `HAVING`, dan **sebelum** `ORDER BY` serta `LIMIT` query
  utama. Akibatnya kamu tidak bisa menulis `WHERE rank() OVER (...) <= 3`
  (error: window function tidak boleh di `WHERE`) dan tidak bisa memakai alias
  `r` di `WHERE` (kolom itu belum ada). Jalannya: bungkus dalam CTE atau
  subquery, lalu saring di luar. Pola **Top-N per grup**: hitung ringkasan
  per entitas (CTE 1), beri ranking per kelompok (CTE 2), saring `rank <= N`.
  Pilihan fungsinya adalah **keputusan bisnis**: "tepat N baris" (`ROW_NUMBER`
  dengan pembeda tambahan di `ORDER BY`) atau "semua yang seri ikut" (`RANK`).
  Planner di versi referensi cukup pintar untuk berhenti lebih awal di
  filter `rank <= N` (di plan: `Run Condition`), jadi bentuk ini tidak
  mahal.
- **Analogi:** Lomba lari. `ROW_NUMBER` seperti juri yang memaksa satu urutan
  finis walau dua pelari menyentuh garis bersamaan. `RANK` seperti papan
  skor Olimpiade: dua perak, tidak ada perunggu. `DENSE_RANK`: dua perak,
  satu perunggu. Analogi berhenti di sini: juri manusia melihat foto finis,
  sedangkan database memilih berdasarkan urutan baris yang kebetulan ia baca.
- **Salah kaprah umum:** (1) "`ROW_NUMBER` selalu memberi hasil yang sama."
  Untuk baris yang seri, pilihannya bisa bergeser antar plan. (2) "`DENSE_RANK
  <= 3` memberi tiga baris." Memberi **tiga peringkat**, bisa puluhan baris.
  (3) "Tambah `LIMIT 15` untuk 5 grup x 3." `LIMIT` memotong urutan global,
  bukan per grup, dan tetap tidak menyelesaikan seri.
- **Pendalaman:** [S] `PERCENT_RANK`, `NTILE(4)` (kuartil), `CUME_DIST`.
  [B] `WINDOW w AS (...)` bernama supaya definisi tidak diulang.

## Studi kasus di halaman
Ringkasan untuk mentor: beranda "2 penjual teratas per kota" ditulis dengan
`ORDER BY omzet DESC LIMIT 6`, sehingga satu kota mengambil tiga baris dan kota
lain kekurangan. Perbaikan: `PARTITION BY kota` di CTE, saring di luar.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Waktu lomba (menit) `7, 7, 9, 9, 11`, makin kecil makin baik.
  Tulis nomor `ROW_NUMBER`, `RANK`, dan `DENSE_RANK`. Lalu: query memberi
  `rank()` atas skor peserta dengan `WHERE status = 'hadir'` di query yang sama.
  Peringkat itu dihitung di antara siapa? Bagaimana kalau yang diminta adalah
  peringkat di antara **semua** peserta, tetapi yang tampil hanya yang hadir?
- **Pertanyaan varian:** Sertifikat diberikan ke semua peserta yang skornya
  termasuk dua skor berbeda tertinggi. Fungsi apa, dan berapa orang paling
  banyak bisa menerimanya?
- **Kriteria tuntas:** `ROW_NUMBER` 1,2,3,4,5 (urutan di dalam seri tidak
  terjamin), `RANK` 1,1,3,3,5, `DENSE_RANK` 1,1,2,2,3. `WHERE` jalan sebelum
  window, jadi peringkat hanya di antara yang hadir. Untuk peringkat di antara
  semua: hitung `rank()` di CTE/subquery tanpa filter itu, saring `status` di
  luar. Varian: `DENSE_RANK <= 2`, jumlah orang tidak terbatas (semua yang
  memegang dua skor itu).
- **Jawaban keliru yang lazim:** "`WHERE` tidak memengaruhi peringkat."
  "`DENSE_RANK <= 2` berarti dua orang." "`ROW_NUMBER` cukup, seri jarang."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk lima skor di atas, apa nomor
  `RANK` baris `e`? Di data `transactions`, untuk tiap metode bayar, berapa
  baris yang lolos filter `<= 3` kalau yang diperingkat adalah **jumlah
  transaksi** COMPLETED per user: `ROW_NUMBER`, `RANK`, `DENSE_RANK`? Apakah
  semuanya tiga?
- **Perintah:** (di `~/labs/db`)
  ```
  pl -c "SELECT user_id, rank() OVER (ORDER BY amount DESC) AS r FROM transactions WHERE r <= 3" 2>&1 | head -1
  pl -c "SELECT user_id FROM transactions WHERE rank() OVER (ORDER BY amount DESC) <= 3" 2>&1 | head -1
  pl -c "SELECT nama, skor, row_number() OVER w AS rn, rank() OVER w AS rk, dense_rank() OVER w AS dr FROM (VALUES ('a',100),('b',90),('c',90),('d',90),('e',80)) t(nama,skor) WINDOW w AS (ORDER BY skor DESC) ORDER BY skor DESC, nama"
  cat > sql/tie.sql <<'SQL'
  WITH per_user AS (
    SELECT user_id, payment_method, count(*) AS n
    FROM transactions WHERE status = 'COMPLETED' GROUP BY user_id, payment_method
  ), r AS (
    SELECT *, row_number() OVER w AS rn, rank() OVER w AS rk, dense_rank() OVER w AS dr
    FROM per_user WINDOW w AS (PARTITION BY payment_method ORDER BY n DESC)
  )
  SELECT payment_method,
         count(*) FILTER (WHERE rn <= 3) AS pakai_row_number,
         count(*) FILTER (WHERE rk <= 3) AS pakai_rank,
         count(*) FILTER (WHERE dr <= 3) AS pakai_dense_rank
  FROM r GROUP BY payment_method ORDER BY payment_method;
  SQL
  pl -f /sql/tie.sql
  cat > sql/top.sql <<'SQL'
  WITH per_user AS (
    SELECT user_id, payment_method, sum(amount) AS total
    FROM transactions WHERE status = 'COMPLETED' GROUP BY user_id, payment_method
  ), r AS (
    SELECT *, rank() OVER (PARTITION BY payment_method ORDER BY total DESC) AS rk FROM per_user
  )
  SELECT payment_method, user_id, total, rk FROM r WHERE rk <= 1 ORDER BY payment_method;
  SQL
  pl -f /sql/top.sql
  ex "$(tr '\n' ' ' < sql/top.sql | sed 's/;//')"
  ```
- **Hasil diharapkan:** Dua perintah pertama: `ERROR:  column "r" does not
  exist` dan `ERROR:  window functions are not allowed in WHERE`. Tabel skor:
  `rn` 1,2,3,4,5; `rk` 1,2,2,2,5; `dr` 1,2,2,2,3. `tie.sql` mencetak
  `CARD 3|6|17`, `EWALLET 3|3|6`, `QRIS 3|3|9`, `VA_BCA 3|7|7`, `VA_MANDIRI
  3|6|86`: `ROW_NUMBER` selalu tiga, `RANK` dan `DENSE_RANK` bisa jauh lebih
  banyak karena banyak user punya jumlah transaksi sama. `top.sql`: lima
  baris peringkat 1 per metode: user `5846` (CARD), `48129` (EWALLET),
  `12637` (QRIS), `28074` (VA_BCA), `46259` (VA_MANDIRI). Plan `top.sql`:
  `WindowAgg` dengan `Run Condition: (rank() OVER w1 <= 1)`, kurang lebih
  0,7 sampai 6 detik tergantung mesin (milikmu berbeda).
- **Gerbang 2:** Kalau mentee menduga `RANK <= 3` selalu tiga baris: minta
  ia membaca baris `VA_MANDIRI` di `tie.sql` dan menjelaskan kenapa enam.
