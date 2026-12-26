# K2. Membaca pohon plan dari dalam ke luar [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Plan adalah **pohon** node. Tiap node melakukan satu pekerjaan
  (membaca tabel, menyaring, mengurutkan, menggabungkan) dan menyerahkan
  barisnya ke node di atasnya. Kamu membacanya **dari node paling menjorok
  (paling dalam) ke atas**. Di query laporan 7 hari, node terdalam adalah
  pembaca tabel, dan node paling atas menghasilkan angka yang kamu terima.
- **Mekanisme:** Tiap node punya baris seperti
  `Seq Scan on transactions (cost=0.00..42201.67 rows=54868 width=14) (actual
  time=0.099..63.506 rows=44155.67 loops=3)`. Bagian pertama adalah estimasi:
  `cost=a..b` (`a` biaya sampai baris pertama keluar, `b` biaya total, satuan
  abstrak), `rows` (perkiraan jumlah baris), `width` (perkiraan byte per
  baris). Bagian kedua nyata: `actual time=a..b` (milidetik, per loop),
  `rows` (rata-rata baris per loop) dan `loops` (berapa kali node dijalankan).
  **Total baris nyata kira-kira `rows` kali `loops`.** Waktu node juga per loop,
  dan waktu node atas **sudah termasuk** waktu node di bawahnya. Di sekitar node
  scan ada: `Filter:` (kondisi yang dicek **setelah** baris dibaca, baris yang
  gagal dibuang), `Rows Removed by Filter` (berapa yang dibuang. Angka besar
  berarti kerja sia-sia), dan `Index Cond:` (kondisi yang dipakai untuk
  **mencari** lewat index, K3). Di akhir: `Planning Time` (menyusun plan) dan
  `Execution Time` (menjalankan). Di versi referensi, `rows` bisa tampil
  dengan desimal (`rows=5.00`) karena itu rata-rata per loop. Kalau plan
  menyebut `Gather` dan `Workers Launched: 2`, pekerjaan dibagi ke beberapa
  proses paralel, jadi `loops=3` (dua worker plus proses utama) dan angka per
  node adalah **per proses**. Jumlah worker bergantung pada mesin dan
  pengaturan, jadi plan-mu bisa tanpa `Gather`.
- **Analogi:** Pohon plan seperti lini produksi di pabrik roti: gudang tepung
  di ujung (scan), lalu pengaduk, oven, pengemasan, dan kasir di ujung lain.
  Kamu menelusuri dari gudang. Analogi ini berhenti di satu titik: lini
  produksi berjalan satu arah dan sekali, sedangkan node di dalam `Nested
  Loop` bisa dijalankan ribuan kali (`loops` besar).
- **Salah kaprah umum:** (1) "Angka `actual time` paling besar di baris paling
  atas, jadi node atas yang lambat." Waktu node atas mencakup semua anaknya.
  Cari node yang menambah waktu terbesar dibanding anaknya. (2) "`rows=44155`
  berarti node itu menghasilkan 44 ribu baris." Itu per loop. Kalikan `loops`.
  (3) "`Filter` dan `Index Cond` sama saja." `Index Cond` mempersempit pencarian,
  `Filter` hanya membuang baris yang sudah terlanjur dibaca.
- **Pendalaman:** [S] `Rows Removed by Index Recheck` dan `Heap Blocks`
  (bagian Bitmap, K3). [B] Cara alat visual menggambar plan.

## Fakta tambahan (dipakai halaman)
- Waktu per loop pada worker paralel berjalan bersamaan (total kerja, bukan lama
  menunggu). Pada node yang diulang berurutan, waktu kali `loops` mendekati lama nyata.
- Studi kasus halaman: subquery berkorelasi untuk 20 baris menjadi `SubPlan`
  `loops=20` (sekitar 2,5 detik), diperbaiki dengan satu agregasi (sekitar 0,3 detik).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Plan tanpa paralel: `Nested Loop (actual time=0.05..182.00
  rows=20000.00 loops=1)`, dan anak dalamnya `Index Scan (actual
  time=0.004..0.030 rows=4.00 loops=5000)`. Berapa total baris dari Index Scan,
  kira-kira berapa ms habis di situ seluruhnya, dan apa kesimpulanmu?
- **Pertanyaan varian:** `Aggregate (actual time=95.0..95.1)`, anaknya `Sort
  (actual time=80.0..90.0)`, cucunya `Seq Scan (actual time=0.05..30.0)`,
  semuanya `loops=1`. Node mana yang kerja sendirinya paling besar?
- **Kriteria tuntas:** 4 x 5000 = 20.000 baris. 0,030 x 5000 = sekitar 150 ms
  dari 182 ms, jadi sebagian besar waktu ada di Index Scan walau angka per
  loop-nya kecil. Varian: `Sort`, sekitar 90 - 30 = 60 ms; `Seq Scan` sekitar 30
  ms; `Aggregate` sekitar 95 - 90 = 5 ms.
- **Jawaban keliru yang lazim:** "0,03 ms itu cepat, bukan masalah."
  "`Aggregate` paling lambat karena angkanya paling besar."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk laporan 7 hari terakhir,
  tebak: berapa jenis scan, berapa ribu baris lolos filter, dan node mana yang
  paling banyak makan waktu? Untuk query `WHERE id BETWEEN ... AND status =
  'FAILED'`: mana yang masuk `Index Cond` dan mana yang masuk `Filter`?
- **Perintah:** (di `~/labs/db`)
  ```
  pl -c "EXPLAIN (ANALYZE, BUFFERS) SELECT payment_method, COUNT(*), SUM(amount) FROM transactions WHERE created_at >= NOW() - INTERVAL '7 days' AND status = 'COMPLETED' GROUP BY payment_method"
  pl <<'SQL'
  SELECT max(created_at) - interval '7 days' AS batas FROM transactions \gset
  SELECT count(*) AS cocok FROM transactions WHERE created_at >= :'batas' AND status = 'COMPLETED';
  SQL
  pl -c "EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM transactions WHERE id BETWEEN 1000 AND 2000 AND status = 'FAILED'"
  ```
  Query kedua memakai `\gset`: psql menyimpan hasil query ke variabel `batas`
  lalu `:'batas'` menempelkannya sebagai literal waktu tetap. Berbeda dengan
  `NOW()`, batas ini tidak bergeser, jadi hitunganmu bisa dicocokkan.
- **Hasil diharapkan:** Plan pertama (bentuk kurang lebih, tergantung jumlah
  worker): `Finalize GroupAggregate` di atas, di bawahnya `Gather Merge`,
  `Sort`, `Partial HashAggregate`, dan terdalam `Parallel Seq Scan on
  transactions` dengan `Filter: (((status)::text = 'COMPLETED'::text) AND
  (created_at >= ...))`. Node scan menunjukkan `loops=3`, `rows` kurang lebih
  44 ribu per loop (jadi kurang lebih 132 ribu total), dan `Rows Removed by
  Filter` kurang lebih 622 ribu per loop. Baris teratas `rows=5.00` karena
  ada lima metode pembayaran. `Execution Time` puluhan sampai beberapa ratus
  milidetik. Slide sumber menyebut 3840 ms sebagai ilustrasi: itu bukan
  angka di mesin ini. Hitungan `cocok` kurang lebih 132 ribu (di seed contoh
  modul ini `132469`, milikmu bisa berbeda tipis). Plan ketiga: `Index Scan
  using transactions_pkey` dengan `Index Cond: ((id >= 1000) AND (id <=
  2000))`, `Filter: ((status)::text = 'FAILED'::text)`, dan `Rows Removed by
  Filter` kurang lebih 940 dari 1001 baris yang dibaca lewat index.
- **Gerbang 2:** Kalau mentee membaca `Execution Time` sebagai waktu node
  terdalam: minta ia membandingkan `actual time` Seq Scan dengan Finalize
  GroupAggregate, lalu menjelaskan kenapa angka atas lebih besar.
