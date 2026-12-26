# K2. Tipe data yang tepat [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tipe data adalah constraint pertama dan termurah. Tipe yang tepat
  menolak sebagian data buruk tanpa kamu menulis satu aturan pun, dan
  menyimpan arti: uang bukan pecahan biner, waktu bukan teks, ya/tidak bukan
  huruf. Tipe yang salah baru terasa sebulan kemudian, ketika data sudah
  masuk dan mengubahnya mahal.
- **Mekanisme:** Pilihan yang kita pakai di modul ini:
  **Uang:** `NUMERIC(15,2)`, desimal eksak. `FLOAT` (`double precision`)
  menyimpan pecahan **biner**: 0,1 tidak punya bentuk eksak di sana, jadi
  `0.1 + 0.2` tidak sama dengan `0.3`, dan jumlah jutaan baris menumpuk
  selisih. `REAL` lebih parah (sekitar 7 digit signifikan). **Teks:**
  `VARCHAR(n)` menolak nilai lebih panjang dari `n`. Di PostgreSQL, `TEXT`
  dan `VARCHAR(n)` sama cepat dan sama ukuran. Yang berbeda adalah
  **niatnya**: `VARCHAR(128)` pada email adalah batas yang dijaga database,
  `TEXT` berarti "tidak ada batas yang kita jaga". Pilih `VARCHAR(n)` bila
  ada batas bisnis yang jelas, `TEXT` untuk catatan bebas. **ID:** `BIGINT`
  (`BIGSERIAL`). `INTEGER` habis di 2.147.483.647 dan tabel besar sampai di
  sana lebih cepat dari dugaan. **Waktu:** `TIMESTAMPTZ` menyimpan satu
  instan (disimpan sebagai UTC, ditampilkan sesuai zona sesi). `TIMESTAMP`
  menyimpan jam dinding tanpa zona: tidak ada yang tahu itu WIB atau UTC.
  **Ya/tidak:** `BOOLEAN`, bukan `CHAR(1)` `'Y'/'N'` yang menerima `'y'`,
  `'T'`, atau `'?'`. **Banyak nilai:** satu nilai per sel. Daftar dipisah
  koma (CSV) di satu kolom tidak bisa di-JOIN, tidak punya FK, dan tidak
  bisa dijaga ejaannya. Pakai tabel anak.
- **Analogi:** Wadah bumbu berlabel. Wadah "garam" yang hanya muat satu
  sendok tidak menolak gula, tetapi wadah bertulis "gula" mencegah kamu
  salah ambil. Analogi ini berhenti di satu titik: tipe bukan pengganti
  constraint. `NUMERIC` menerima angka negatif, jadi `CHECK (>= 0)` tetap perlu.
- **Salah kaprah umum:** (1) "`TEXT` lebih lambat dari `VARCHAR`." Di
  PostgreSQL tidak. Yang berbeda hanya ada tidaknya batas. (2) "`FLOAT`
  cukup untuk uang kalau dibulatkan di aplikasi." Pembulatan menyembunyikan
  selisih sampai dua sisi dibandingkan dengan `=` atau dijumlahkan. (3)
  "`TIMESTAMP` lebih sederhana." Sederhana sampai server pindah zona atau
  pengguna dari dua negara.
- **Pendalaman:** [S] `NUMERIC` tanpa presisi menyimpan semua digit (lambat,
  tidak terbatas). [S] `jsonb` dan array: kapan boleh, kapan tidak. [B]
  Menyimpan uang sebagai bilangan bulat sen.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tabel promo sekarang serba `TEXT`: `kode`, `diskon_persen`,
  `masih_berlaku`, `mulai_tayang` (jam kampanye dimulai). Untuk tiap kolom, beri
  satu nilai buruk yang sekarang bisa masuk dan pilih tipenya. Nilai buruk apa
  yang **masih** lolos sesudah tipenya benar?
- **Pertanyaan varian:** Tanggal lahir disimpan sebagai `TIMESTAMPTZ` pukul
  00:00 dari komputer di zona Jakarta. Laporan yang sesinya UTC menampilkan
  tanggal lain. Tanggal berapa, kenapa, dan tipe apa yang tepat?
- **Kriteria tuntas:** `kode` menjadi `VARCHAR(n)` (menolak yang kepanjangan),
  `diskon_persen` bertipe `NUMERIC` atau bilangan bulat (menolak "sepuluh"),
  `masih_berlaku`
  `BOOLEAN` (menolak "mungkin"), `mulai_tayang` `TIMESTAMPTZ` (menolak teks
  bukan waktu dan jelas zonanya). Masih lolos: diskon negatif atau di atas 100,
  kode kosong atau asal; itu tugas constraint. Varian: sehari sebelumnya, karena
  00:00 di +07 adalah 17:00 UTC hari sebelumnya dan ditampilkan menurut zona
  sesi. Tanggal kalender memakai `DATE`.
- **Jawaban keliru yang lazim:** "Tipe yang benar sudah menolak semua nilai
  buruk." "Samakan saja zona semua server."
- **Fakta di halaman:** `numeric(5,2)` membulatkan digit berlebih di belakang
  koma (`12.345` jadi `12.35`) tetapi menolak kelebihan di depan koma. Telepon
  disimpan sebagai teks karena bilangan membuang nol depan. `AT TIME ZONE` pada
  `timestamp` berarti "jam ini milik zona itu", pada `timestamptz` berarti
  "tampilkan di zona itu". Studi kasusnya absensi yang tersimpan sebagai jam UTC.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apakah `0.1 + 0.2 = 0.3` untuk `float8`?
  Untuk `numeric`? Berapa hasil `sum(0.1)` sejuta kali pada masing-masing?
  Apa yang terjadi saat `serial` mencapai 2.147.483.647? Apa beda `timestamptz`
  dan `timestamp` saat zona sesi berpindah?
- **Perintah:** (di `~/labs/db`, setiap perintah satu panggilan `pm`)
  ```
  pm -c "SELECT 0.1::float8 + 0.2::float8 AS float_, 0.1::numeric + 0.2::numeric AS numeric_, (0.1::float8 + 0.2::float8 = 0.3::float8) AS sama_float, (0.1::numeric + 0.2::numeric = 0.3::numeric) AS sama_numeric"
  pm -c "SELECT sum(0.1::float8) AS float_, sum(0.1::numeric) AS numeric_ FROM generate_series(1, 1000000)"
  pm -c "SELECT count(*) AS beda_dari_bulat FROM orders_legacy WHERE total_amount <> round(total_amount::numeric, 2)::float8"
  pm -c "SELECT sum(total_amount) AS jumlah_float, sum(total_amount::numeric) AS jumlah_numeric FROM orders_legacy"
  pm -c "SELECT 1000::numeric(5,2)"
  pm -c "CREATE TEMP TABLE t (kode varchar(5)); INSERT INTO t VALUES ('ABCDEF')"
  pm -c "CREATE TEMP TABLE t (id serial, n int); SELECT setval('t_id_seq', 2147483647); INSERT INTO t(n) VALUES (1)"
  pm -c "CREATE TEMP TABLE t (ekspres boolean); INSERT INTO t VALUES ('x')"
  pm -c "CREATE TEMP TABLE t (ekspres char(1)); INSERT INTO t VALUES ('Y'), ('y'), ('T'), ('?'); SELECT ekspres, count(*) FROM t GROUP BY 1 ORDER BY 1"
  pm <<'SQL'
  SET TIME ZONE 'UTC';
  SELECT '2026-01-01 08:00+07'::timestamptz AS tz, '2026-01-01 08:00'::timestamp AS tanpa_tz;
  SET TIME ZONE 'Asia/Jakarta';
  SELECT '2026-01-01 08:00+07'::timestamptz AS tz, '2026-01-01 08:00'::timestamp AS tanpa_tz;
  SQL
  ```
- **Hasil diharapkan:** Baris 1: `0.30000000000000004 | 0.3 | f | t`. Baris 2:
  `100000.00000133288 | 100000.0` (nilai float kurang lebih, `numeric` tepat
  `100000.0`). `beda_dari_bulat` = `300` (300 dari 1200 order tidak tepat
  sama dengan nilai dua desimalnya). Jumlah: `50550772.499999546` untuk
  float dan `50550772.50` untuk numeric. `numeric(5,2)` menolak `1000`:
  `ERROR:  numeric field overflow`. `varchar(5)` menolak `ABCDEF`: `value too long
  for type character varying(5)`. `serial` berhenti dengan `nextval: reached
  maximum value of sequence "t_id_seq" (2147483647)`. `boolean` menolak `x`:
  `invalid input syntax for type boolean: "x"`. `char(1)` menerima keempat
  nilai (satu baris tiap huruf). Zona UTC: `tz` = `2026-01-01 01:00:00+00`.
  Zona Asia/Jakarta: `tz` = `2026-01-01 08:00:00+07`. Kolom `tanpa_tz` selalu
  `2026-01-01 08:00:00`: ia tidak tahu zona apa pun.
- **Gerbang 2:** Kalau mentee menduga `sum` float tepat `50550772.50`: minta
  ia menjalankan keduanya berdampingan, lalu menjelaskan kenapa `::numeric`
  pada kolom float tidak membuktikan nilainya eksak (konversi memotong ke
  sekitar 15 digit, menyembunyikan selisih).
