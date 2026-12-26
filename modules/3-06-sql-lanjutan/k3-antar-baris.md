# K3. Membandingkan antar baris: LAG, LEAD, running total, dan frame [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Banyak pertanyaan bisnis membandingkan sebuah baris dengan
  tetangganya: "berapa selisih dengan transaksi sebelumnya?", "berapa total
  belanja sampai transaksi ini?", "rata-rata tiga transaksi terakhir?".
  Dengan `GROUP BY` kamu harus self-join yang rumit. Dengan window function
  cukup satu `OVER`. Kuncinya dua hal: **urutan** (`ORDER BY` di dalam `OVER`)
  dan **frame** (baris mana di sekitar baris ini yang ikut dihitung).
- **Mekanisme:** `LAG(kolom, n)` membaca nilai n baris **sebelum** baris
  ini dalam partisi (bawaan n=1), `LEAD` n baris sesudahnya. Baris pertama
  tidak punya pendahulu, jadi `LAG` mengembalikan `NULL` (atau nilai bawaan
  yang kamu beri sebagai argumen ketiga). Fungsi agregat (`SUM`, `AVG`,
  `COUNT`) yang dipasangi `OVER` menghitung atas **frame**. Aturan bawaan
  yang sering menjebak: kalau ada `ORDER BY`, frame bawaannya `RANGE BETWEEN
  UNBOUNDED PRECEDING AND CURRENT ROW`: dari baris pertama sampai
  baris ini **beserta semua baris yang seri** dengannya. Itu sebabnya running
  total dengan nilai urut yang seri menunjukkan angka sama di baris-baris
  seri. Tulis frame sendiri: `ROWS BETWEEN 2 PRECEDING AND CURRENT ROW` (tiga
  baris terakhir, hitung per baris fisik) untuk moving average, dan
  `ROWS UNBOUNDED PRECEDING` untuk running total yang bersih. `RANGE` dengan
  interval (`RANGE BETWEEN INTERVAL '7 days' PRECEDING AND CURRENT ROW`) menghitung
  berdasarkan **nilai** kolom urut, jadi "7 hari terakhir" bukan "7 baris
  terakhir". Selalu beri `ORDER BY` yang menentukan satu urutan tunggal
  (tambahkan `id` sebagai pembeda), kalau tidak `LAG` bisa membandingkan
  dengan tetangga yang berbeda antar run. Biaya: window dengan
  `PARTITION BY` mengurutkan seluruh input per partisi. Di 2 juta baris itu
  beberapa detik, jadi di laporan nyata kamu menyaring dulu (satu user,
  satu periode).
- **Analogi:** Buku tabungan. Kolom "saldo" di tiap baris adalah running
  total. Kolom "selisih dari bulan lalu" adalah `LAG`. Analogi berhenti di
  sini: buku tabungan sudah terurut oleh waktu, sedangkan tabel database
  tidak punya urutan kalau kamu tidak memintanya.
- **Salah kaprah umum:** (1) "`LAG` tahu urutan tabel." Tabel tidak punya
  urutan. Tanpa `ORDER BY` di `OVER` hasilnya tidak bermakna. (2) "`ROWS` dan
  `RANGE` sama." Berbeda begitu ada nilai urut yang seri atau saat memakai
  interval. (3) "`last_value` memberi nilai terakhir partisi." Dengan frame
  bawaan ia memberi nilai baris ini (beserta yang seri). Perlu `ROWS BETWEEN
  UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING`.
- **Pendalaman:** [S] frame `GROUPS`, `EXCLUDE CURRENT ROW`. [B] `FIRST_VALUE`,
  `NTH_VALUE`, dan `WINDOW w AS (...)` bernama untuk menghindari pengulangan.

## Studi kasus di halaman
Ringkasan untuk mentor: saldo mutasi menampilkan 250 di dua baris bertanggal
sama karena frame bawaan `RANGE`. Perbaikan: `ORDER BY waktu, id` dan
`ROWS UNBOUNDED PRECEDING` (500, 400, 250, 450).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Data `(tanggal, x)`: `(1, 5), (2, 7), (3, 4)`. Berapa isi
  tiap baris untuk `sum(x) OVER ()`, `sum(x) OVER (ORDER BY tanggal)`, dan
  `last_value(x) OVER (ORDER BY tanggal)`? Kamu ingin kolom ketiga berisi nilai
  tanggal terakhir di **setiap** baris. Apa yang kamu ubah?
- **Pertanyaan varian:** Penjualan `1 Mar 10, 2 Mar 20, 5 Mar 60, 6 Mar 40`
  (tanggal lain tidak ada barisnya). Di baris 5 Mar, berapa rata-rata dengan
  `ROWS 2 PRECEDING` dan dengan `RANGE BETWEEN INTERVAL '2 days' PRECEDING AND
  CURRENT ROW`? Mana yang menjawab "3 hari terakhir"?
- **Kriteria tuntas:** 16,16,16 lalu 5,12,16 lalu 5,7,4. `last_value` membaca
  nilai terakhir **di frame**, dan frame bawaan berakhir di baris ini. Ubah
  frame menjadi `ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING`.
  Varian: `ROWS` memberi (10+20+60)/3 = 30, `RANGE` memberi 60 (hanya 3 sampai
  5 Mar). Yang hari kalender adalah `RANGE`, dan hari tanpa baris tidak
  terhitung sebagai nol.
- **Jawaban keliru yang lazim:** "`last_value` selalu nilai terakhir tabel."
  "Tiga baris sama dengan tiga hari."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk user 12345 (COMPLETED), kolom
  `selisih` baris pertama apa? Apakah `running_total` baris terakhir sama
  dengan `sum(amount)` user itu? Jalankan query yang sama untuk semua user
  COMPLETED dengan `PARTITION BY user_id`: kira-kira berapa detik, dan
  kenapa kamu membatasinya ke `user_id <= 1000` di lab?
- **Perintah:** (di `~/labs/db`)
  ```
  cat > sql/u.sql <<'SQL'
  SELECT row_number() OVER w AS no, amount,
         lag(amount) OVER w AS sebelumnya,
         lead(amount) OVER w AS berikutnya,
         amount - lag(amount) OVER w AS selisih,
         sum(amount) OVER (w ROWS UNBOUNDED PRECEDING) AS running_total,
         round(avg(amount) OVER (w ROWS BETWEEN 2 PRECEDING AND CURRENT ROW), 2) AS ma3
  FROM transactions
  WHERE user_id = 12345 AND status = 'COMPLETED'
  WINDOW w AS (ORDER BY created_at, id)
  ORDER BY no LIMIT 6;
  SQL
  pl -f /sql/u.sql
  pl -At -c "SELECT count(*), sum(amount) FROM transactions WHERE user_id = 12345 AND status = 'COMPLETED'"
  pl -c "SELECT nama, skor, sum(skor) OVER (ORDER BY skor) AS bawaan, sum(skor) OVER (ORDER BY skor ROWS UNBOUNDED PRECEDING) AS rows_frame FROM (VALUES ('a',10),('b',20),('c',20),('d',30)) t(nama,skor) ORDER BY skor, nama"
  cat > sql/u3.sql <<'SQL'
  SELECT row_number() OVER w AS no,
         count(*) OVER (w RANGE BETWEEN INTERVAL '7 days' PRECEDING AND CURRENT ROW) AS trx_7_hari,
         count(*) OVER (w ROWS BETWEEN 2 PRECEDING AND CURRENT ROW) AS trx_3_terakhir
  FROM transactions WHERE user_id = 12345 AND status = 'COMPLETED'
  WINDOW w AS (ORDER BY created_at)
  ORDER BY no LIMIT 8;
  SQL
  pl -f /sql/u3.sql
  cat > sql/trend.sql <<'SQL'
  SELECT user_id, created_at, amount,
         amount - lag(amount) OVER w AS selisih,
         sum(amount) OVER (w ROWS UNBOUNDED PRECEDING) AS running_total,
         round(avg(amount) OVER (w ROWS BETWEEN 2 PRECEDING AND CURRENT ROW), 2) AS ma3
  FROM transactions
  WHERE user_id <= 1000 AND status = 'COMPLETED'
  WINDOW w AS (PARTITION BY user_id ORDER BY created_at, id)
  SQL
  sed 's/user_id <= 1000 AND //' sql/trend.sql > sql/trend_full.sql
  echo "== 1000 user"; ex "$(cat sql/trend.sql)"
  echo "== semua user"; ex "$(cat sql/trend_full.sql)"
  ```
- **Hasil diharapkan:** `u.sql`: baris 1 `selisih` kosong (`NULL`), `ma3` sama
  dengan `amount` (1250838.55), baris 2 `selisih` -87388.64 dan `running_total`
  2414288.46, baris 3 `ma3` 983124.32. Enam baris menampilkan `sebelumnya`
  tergeser satu baris dari `amount`. Total user 12345: `42|97461511.15`.
  Tabel skor: `bawaan` 10, 50, 50, 80 dan `rows_frame` 10, 30, 50, 80. `u3.sql`:
  `trx_3_terakhir` 1, 2, 3, 3, 3, 3, 3, 3, sedangkan `trx_7_hari` 1, 2, 3, 4, 4,
  5, 6, 6 (bergantung jarak waktu transaksi, bukan jumlah baris). `ex` untuk
  1000 user: tiga `WindowAgg` bertumpuk, `Sort Key: user_id, created_at, id`
  di memori, kurang lebih 0,1 sampai 0,4 detik. Semua user: baris yang sama, tetapi
  `Sort Method: external merge  Disk:` puluhan MB dan kurang lebih 2 sampai
  10 detik. Window murah di data kecil dan terasa di data besar karena
  pengurutan. Kenapa tiga `WindowAgg` bukan satu: tiap kombinasi `PARTITION/
  ORDER/frame` yang berbeda butuh satu langkah.
- **Gerbang 2:** Kalau mentee menduga `ROWS` dan `RANGE` tak pernah beda:
  minta ia membandingkan kolom `bawaan` dan `rows_frame` di baris `b` dan `c`.
