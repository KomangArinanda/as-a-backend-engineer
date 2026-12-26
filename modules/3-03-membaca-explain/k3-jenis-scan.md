# K3. Jenis scan: Seq Scan, Index Scan, Bitmap, dan Parallel [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Node scan menjawab satu pertanyaan: **bagaimana baris diambil dari
  tabel**. `Seq Scan` membaca seluruh tabel dari awal sampai akhir.
  `Index Scan` memakai index untuk melompat ke baris yang dicari. `Index Only
  Scan` menjawab dari index saja, tanpa menyentuh tabel. `Bitmap Heap Scan`
  mengumpulkan dulu lokasi baris dari index, lalu membaca blok tabel sekali
  per blok. Modul ini **tidak membuat index**. Satu-satunya index di
  `transactions` adalah primary key `id`. Kita meminjamnya untuk melihat
  bentuk scan. Memilih dan membuat index adalah 3-04.
- **Mekanisme:** Planner memilih scan **termurah menurut estimasinya**, bukan
  yang "paling canggih". Pencarian satu baris lewat `id` memberi `Index Scan`
  dengan `Index Cond`. Rentang kecil (`id BETWEEN 1000 AND 1100`) juga
  `Index Scan`. Kalau yang diminta hanya kolom yang ada di index
  (`SELECT id ...`), muncul `Index Only Scan` dengan `Heap Fetches`:
  berapa kali ia terpaksa tetap membuka tabel (kecil kalau `VACUUM` sudah
  sering jalan, K5). Kalau banyak kondisi `OR` atau rentang yang terpisah,
  planner bisa memakai `Bitmap Index Scan` yang digabung `BitmapOr`, lalu
  `Bitmap Heap Scan` dengan `Recheck Cond` dan `Heap Blocks`. Saat
  yang diminta **sebagian besar tabel**, `Seq Scan` justru lebih murah:
  `id < 1200000` masih memakai index, sedangkan `id < 1500000` berpindah ke
  `Seq Scan`, walau `id` ber-index. Batas tepatnya bergantung pada
  statistik dan pengaturan biaya, jadi bisa sedikit bergeser di mesinmu.
  Filter pada kolom tanpa index (`status`, `created_at`) selalu berujung
  `Seq Scan`. Untuk tabel besar, planner sering membaginya ke beberapa
  worker: `Gather` di atas `Parallel Seq Scan`.
- **Analogi:** Mencari satu nama di buku telepon: buka lewat urutan abjad (Index
  Scan) lebih cepat daripada membaca dari halaman satu (Seq Scan). Tetapi kalau
  kamu perlu 80 persen isi buku, membaca berurutan lebih cepat daripada
  melompat-lompat. Analogi ini berhenti di satu titik: buku telepon hanya
  punya satu urutan, sedangkan tabel bisa punya banyak index, masing-masing dengan
  biaya tulis.
- **Salah kaprah umum:** (1) "`Seq Scan` itu buruk dan harus dihilangkan."
  Pada tabel kecil atau saat butuh sebagian besar baris, itu pilihan
  yang benar. (2) "Kalau ada index, pasti dipakai." Planner memilih berdasarkan
  perkiraan biaya (`id < 1500000` tidak memakainya). (3) "`Parallel Seq Scan`
  berarti query lebih cepat dua kali lipat." Ada biaya mengoordinasi
  worker dan menggabungkan hasil. Jumlah worker juga bergantung mesin.
- **Pendalaman:** [S] Biaya baca acak vs berurutan (`random_page_cost`) yang
  menjelaskan titik pindah scan. [B] Skip scan, 3-04.

## Fakta tambahan (dipakai halaman)
- Studi kasus halaman: `WHERE id::text = '777777'` menjadi `Parallel Seq Scan`
  (sekitar 25.500 blok); `WHERE id = 777777` menjadi `Index Scan` (4 blok).
- `Heap Fetches` naik kalau blok belum ditandai "semua terlihat" oleh `VACUUM`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Query yang sama memberi `Index Only Scan` minggu lalu dan hari
  ini. Dulu `Heap Fetches: 0`, sekarang `Heap Fetches: 48000` untuk 50.000 baris,
  dan lebih lambat. Apa yang kemungkinan berubah, apa yang kamu cek, dan apa
  langkahnya?
- **Pertanyaan varian:** Tebak scan untuk `WHERE id < 100 OR status = 'FAILED'`.
  Kenapa primary key di `id` tidak menyelamatkannya?
- **Kriteria tuntas:** Banyak baris diubah atau ditambah sejak `VACUUM` terakhir,
  jadi bloknya belum ditandai "semua terlihat" dan heap harus dibuka. Cek
  `last_vacuum` dan `last_autovacuum` di `pg_stat_user_tables`, lalu `VACUUM`
  tabel itu. Index baru tidak membantu. Varian: `Seq Scan` (bisa paralel). Sisi
  `status` tidak punya index, jadi semua baris tetap harus dibaca untuk mencari
  yang `FAILED`; sekali dibaca semua, index `id` tidak menghemat apa pun.
- **Jawaban keliru yang lazim:** "Index-nya rusak, buat ulang." "Pasti `Bitmap
  Heap Scan`, karena ada `OR`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk lima query ini, tebak jenis
  scan-nya: `id = 1234567`; `id BETWEEN 1000 AND 1100`; `SELECT id` untuk
  rentang yang sama; `status = 'REFUNDED'` (sekitar 2 persen baris); `status =
  'COMPLETED'` (sekitar 85 persen).
- **Perintah:** (di `~/labs/db`; tulis nama node-nya di catatanmu)
  ```
  pl -c "EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM transactions WHERE id = 1234567"
  pl -c "EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM transactions WHERE id BETWEEN 1000 AND 1100"
  pl -c "EXPLAIN (ANALYZE, BUFFERS) SELECT id FROM transactions WHERE id BETWEEN 1000 AND 1100"
  pl -c "EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM transactions WHERE id BETWEEN 1 AND 5000 OR id BETWEEN 900000 AND 905000"
  pl -c "EXPLAIN SELECT * FROM transactions WHERE id < 1200000"
  pl -c "EXPLAIN SELECT * FROM transactions WHERE id < 1500000"
  pl -c "EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM transactions WHERE status = 'REFUNDED'"
  pl -c "EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM transactions WHERE status = 'COMPLETED'"
  ```
- **Hasil diharapkan:** (1) `Index Scan using transactions_pkey`, `Index
  Cond: (id = 1234567)`, `Buffers` hanya beberapa blok (puluhan paling
  banyak), `Execution Time` kurang dari satu atau dua milidetik. (2) `Index
  Scan` dengan `rows=101`. (3) `Index Only Scan`, `Heap Fetches` kecil (bisa
  `0`; bila besar, tabel belum di-`VACUUM`, K5). (4) `Bitmap Heap Scan` dengan
  `Recheck Cond`, di bawahnya `BitmapOr` dan dua `Bitmap Index Scan on
  transactions_pkey`, `Heap Blocks: exact=` sekitar seratusan. (5) `Index Scan`.
  (6) `Seq Scan` dengan `Filter: (id < 1500000)`. (7) Biasanya `Gather` di
  atas `Parallel Seq Scan`, `Rows Removed by Filter` ratusan ribu per worker,
  `rows` total kurang lebih 40 ribu. (8) `Seq Scan` biasa (tanpa `Parallel`) karena
  hasilnya hampir seluruh tabel, kurang lebih 1,7 juta baris. Yang tetap benar
  di semua mesin: jenis node untuk (1), (3), (4), (6), dan bahwa (7) dan (8)
  tidak memakai index.
- **Gerbang 2:** Kalau mentee menyebut (8) "lambat karena tidak ada index":
  minta ia membandingkan baris yang dihasilkan dengan baris yang dibaca, lalu
  memperkirakan apakah index bisa mengurangi pekerjaan itu.
