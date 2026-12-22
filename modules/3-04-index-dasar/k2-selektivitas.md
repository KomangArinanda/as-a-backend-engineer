# K2. Selektivitas: kenapa planner sengaja tidak memakai index [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Selektivitas** adalah seberapa kecil bagian tabel yang cocok
  dengan kondisimu. Selektif berarti sedikit baris. Index menang kalau query
  mengambil sedikit baris, karena melompat ke tempat yang tepat lebih murah
  daripada membaca semuanya. Kalau yang cocok sebagian besar tabel, membaca
  berurutan lebih murah, dan planner **sengaja** memilih `Seq Scan` walau index
  ada. Itu keputusan yang benar, bukan tanda index rusak (rujuk 3-03 K3).
- **Mekanisme:** Index menunjuk ke baris, dan barisnya tersebar di heap. Kalau
  data tidak tersusun menurut kolom index (`correlation` di `pg_stats` dekat 0,
  seperti `created_at` di seed ini), tiap baris yang cocok bisa berada di blok
  berbeda. Mengambil 10 persen baris lalu berarti membuka kurang lebih seluruh
  blok tabel, secara acak. Planner menaksir biaya itu dari statistik dan
  membandingkannya dengan `Seq Scan`. Hasilnya berupa urutan: sangat sedikit
  baris pakai `Index Scan`, menengah `Bitmap Heap Scan` (kumpulkan dulu
  lokasi blok, baca berurutan), banyak `Seq Scan`. Ini juga sebab **kolom
  berkardinalitas rendah** (hanya beberapa nilai berbeda, mis. `status` dengan 4
  nilai) jarang berguna sendirian: tiap nilai mewakili puluhan persen baris.
  Cara mengukur: `count(*)` baris yang cocok dibagi total, lalu lihat plan.
- **Analogi:** Mencari kata di buku lewat indeks. Untuk tiga kata, indeks
  menang. Untuk "semua halaman yang menyebut kata *dan*", membaca buku dari awal
  lebih masuk akal. Analogi ini berhenti di satu titik: planner memutuskan
  dengan hitungan biaya dari statistik, bukan dengan batas persen tetap.
  Batasnya bergeser menurut mesin, ukuran cache, dan bentuk data.
- **Contoh konkret:** Di lab ini, rentang 1 jam (kurang dari 0,1 persen baris)
  pakai index, 1 hari (kurang lebih 1 persen) juga, 7 hari (kurang lebih 8
  persen) kurang lebih sama cepatnya dengan `Seq Scan`, dan 30 hari (kurang
  lebih 33 persen) planner kembali ke `Seq Scan`. Index `status` saja
  tidak mempercepat `status = 'REFUNDED'` (2 persen baris): waktunya sama dengan
  `Seq Scan`, padahal ia makan kurang lebih 13 MB.
- **Salah kaprah umum:** (1) "Planner mengabaikan index saya, berarti ada
  bug." Hampir selalu ia benar: hitung dulu berapa persen baris yang cocok.
  (2) "Paksa saja dengan `SET enable_seqscan = off`." Itu alat diagnosis di
  sesi lab, bukan perbaikan: kalau planner benar, kamu memperlambat query. (3)
  "Index di kolom `status` atau `is_active` selalu bagus." Nilainya sedikit,
  jadi tiap nilai mewakili banyak baris. Gabungkan dengan kolom lain (K3).
- **Pendalaman:** [S] `random_page_cost` dan `effective_cache_size` yang
  menggeser titik pindah (tabel di SSD dan cache besar membuat `Seq Scan`
  menang lebih lama). [B] BRIN untuk data yang sudah terurut menurut waktu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Query `WHERE created_at >= <40 hari lalu>` memakai `Seq Scan`
  walau ada index di `created_at`. Rekan menyimpulkan "index kita rusak,
  mari `REINDEX`". Apa yang kamu jawab, dan bukti apa yang kamu minta?
- **Pertanyaan varian:** Tim mau index di `status` supaya laporan
  `status = 'COMPLETED'` cepat. Kenapa ini hampir pasti tidak membantu, dan apa
  yang kamu ukur sebelum membuatnya?
- **Kriteria tuntas:** Kondisinya mengambil sebagian besar tabel (kurang lebih
  40 persen), jadi `Seq Scan` memang lebih murah. Bukti: hitung persentase baris
  yang cocok, lihat estimasi `rows` di plan, dan bandingkan waktu keduanya
  (`SET enable_seqscan = off` hanya di sesi lab). `REINDEX` tidak mengubah
  hitungan itu. Varian: `COMPLETED` kurang lebih 85 persen baris, jadi
  planner tetap `Seq Scan`. Ukur: persentase baris per nilai (`GROUP BY
  status`) dan plan sebelum membuat index.
- **Jawaban keliru yang lazim:** "Tambah index di kolom lain juga." "Naikkan
  `work_mem`." "Statistik pasti salah" (cek dulu estimasi vs nyata, 3-03 K5).

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan `idx_created`, untuk rentang
  1 jam, 1 hari, 7 hari, 30 hari: kapan planner pindah ke `Seq Scan`?
  Apakah index di `status` mempercepat `status = 'REFUNDED'` (kurang lebih 2 persen)?
- **Perintah:**
  ```
  pl -c "CREATE INDEX IF NOT EXISTS idx_created ON transactions (created_at)" -c "ANALYZE transactions"
  pl -At -c "SELECT attname, round(correlation::numeric, 2) FROM pg_stats WHERE tablename = 'transactions' AND attname IN ('created_at', 'id')"
  for w in "1 hour" "1 day" "7 days" "30 days"; do
    echo "== $w"
    pl -At <<SQL | grep -E "^[0-9.]+$|Scan (on|using)|Execution Time"
  SELECT max(created_at) - interval '$w' AS batas FROM transactions \gset
  SELECT round(100.0 * count(*) / 2000000, 2) AS persen FROM transactions WHERE created_at >= :'batas';
  EXPLAIN (ANALYZE) SELECT count(*), sum(amount) FROM transactions WHERE created_at >= :'batas';
  SQL
  done
  pl -c "CREATE INDEX idx_status ON transactions (status)" -c "ANALYZE transactions" -c "SELECT pg_size_pretty(pg_relation_size('idx_status'))"
  pl -c "EXPLAIN (ANALYZE) SELECT count(*), sum(amount) FROM transactions WHERE status = 'REFUNDED'" | grep -E "Scan (on|using)|Execution Time"
  pl -c "EXPLAIN (ANALYZE) SELECT count(*), sum(amount) FROM transactions WHERE status = 'COMPLETED'" | grep -E "Scan (on|using)|Execution Time"
  pl -c "DROP INDEX idx_status"
  ```
  Biarkan `idx_created` untuk K3. Tulis angka "persen" di tiap rentang.
- **Hasil diharapkan:** `correlation` `id` kurang lebih `1`, `created_at` kurang
  lebih `0` (data tidak terurut menurut waktu). Rentang 1 jam: `Bitmap Heap Scan`,
  kurang lebih 1 sampai 2 ms. 1 hari: `Bitmap Heap Scan`, kurang lebih 10 sampai
  40 ms (tergantung blok sudah ada di cache atau belum, jalankan dua kali).
  7 hari: `Parallel Bitmap Heap Scan`, kurang lebih 30 sampai 40 ms. 30 hari:
  `Parallel Seq Scan`, kurang lebih 40 sampai 50 ms. Persen berturut-turut kurang lebih
  `0,04`, `1,1`, `7,8`, `33,4`. Titik pindah ke `Seq Scan` ada di antara 14 dan 20
  hari (kurang lebih 15 sampai 20 persen) di mesin ini, milikmu bisa
  bergeser. Pelajaran lain: di 7 hari index nyaris tidak lebih cepat dari
  `Seq Scan` (kurang lebih 30 ms versus kurang lebih 33 ms). Index `status` kurang
  lebih 13 MB. `REFUNDED` memakai `Bitmap Index Scan`, tetapi `Execution Time`
  nyaris sama dengan tanpa index (kurang lebih 25 sampai 35 ms). `COMPLETED`:
  `Parallel Seq Scan`.
- **Gerbang 2:** Kalau mentee menyimpulkan "index 7 hari tidak berguna": minta
  ia membandingkan baris yang dihasilkan (kurang lebih 156 ribu) dengan blok
  yang dibuka, lalu bertanya index macam apa yang akan menang di rentang
  itu (K3 dan K4).
