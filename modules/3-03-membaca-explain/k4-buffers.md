# K4. BUFFERS: shared hit vs read, cache dingin vs hangat [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Waktu eksekusi saja menipu. Query yang sama bisa 6 ms hari ini dan
  1 ms besok tanpa ada yang berubah, hanya karena datanya sudah ada di memori.
  Opsi `BUFFERS` menunjukkan **berapa blok data** yang disentuh node, dan dari
  mana: `shared hit` (blok sudah ada di memori PostgreSQL, **shared buffers**)
  atau `read` (blok tidak ada di sana dan harus diminta dari luar). Satu
  blok berukuran 8 kB. Angka blok stabil. Angka milidetik tidak.
- **Mekanisme:** `shared hit=170` berarti 170 blok dibaca dari memori.
  `read=159` berarti 159 blok tidak ada di shared buffers dan diambil dari
  sistem operasi, yang bisa dari **cache OS** (cepat) atau dari disk (lambat).
  PostgreSQL tidak membedakannya, jadi `read` bukan selalu "disk fisik".
  Jumlah `hit + read` adalah blok total yang dikerjakan node itu, dan itu
  ukuran kerja yang jujur. Pada query pertama sesudah database dinyalakan
  (**cache dingin**), banyak blok masuk `read`. Pada pengulangan (**cache
  hangat**), blok itu sudah di memori sehingga jadi `hit`, dan waktu turun
  tanpa perubahan apa pun pada query. Satu pengecualian penting: `Seq Scan` pada
  tabel yang jauh lebih besar dari shared buffers tidak menghangatkan cache
  dengan cara yang sama. Di lab ini, tabel kira-kira 200 MB (sekitar 25 ribu
  blok), sedangkan shared buffers 128 MB, dan pengulangan `Seq Scan` tetap
  menunjukkan `read` puluhan ribu. (PostgreSQL memakai cincin buffer kecil untuk
  scan besar supaya tidak menyapu bersih cache. TODO(verify): rincian ukuran
  cincin.) Baris `Planning: Buffers:` terpisah dari buffers eksekusi.
  Cara membuat cache dingin di lab: restart container database, yang
  mengosongkan shared buffers (cache OS bisa tetap hangat). [B] Ekstensi
  `pg_prewarm` memuat tabel ke shared buffers dengan sengaja.
- **Analogi:** Meja kerja dan lemari arsip. Dokumen di meja (shared buffers)
  diambil seketika. Dokumen yang harus diambil dari lemari (`read`) butuh
  waktu. Setelah dipakai, dokumen tetap di meja sebentar. Analogi ini berhenti
  di satu titik: meja punya batas. Kalau kamu membuka seluruh lemari, meja
  tidak muat dan isi lamanya terdorong keluar.
- **Salah kaprah umum:** (1) "Query yang tadi 6 ms dan sekarang 1 ms
  berarti sudah dioptimalkan." Mungkin hanya cache yang hangat. (2) "`read`
  selalu berarti baca dari disk." Bisa dari cache OS. (3) "Ukur sekali
  saja sudah cukup." Ukur beberapa kali, dan bandingkan blok, bukan hanya
  milidetik.
- **Pendalaman:** [S] `shared_buffers` dan hubungannya dengan RAM.
  [B] `pg_prewarm`, `pg_buffercache`, dan `track_io_timing`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan melaporkan "query saya turun dari 6 ms ke 0,8 ms
  setelah saya ubah satu baris". Plan-nya identik. Apa yang kamu minta ia
  tunjukkan sebelum kamu percaya, dan apa yang kamu cari di keluaran?
- **Pertanyaan varian:** Dua node: node A `shared hit=170`, node B
  `shared hit=10 read=25000`. Mana yang kerjanya lebih besar, dan apa yang
  terjadi pada `read` kalau query diulang untuk masing-masing (node B adalah
  `Seq Scan` pada tabel besar)?
- **Kriteria tuntas:** Minta `EXPLAIN (ANALYZE, BUFFERS)` sebelum dan sesudah,
  dijalankan beberapa kali, dan bandingkan jumlah blok (`hit + read`), bukan
  hanya milidetik. Kalau blok sama dan hanya `read` berubah jadi `hit`, itu cache,
  bukan perbaikan. Varian: B kerjanya jauh lebih besar (sekitar 25 ribu blok vs 170).
  Pada A, pengulangan membuat `read` menjadi `hit`. Pada B, `read` tetap
  besar karena tabel lebih besar dari shared buffers.
- **Jawaban keliru yang lazim:** "`read` lebih kecil berarti query lebih
  baik." "Restart database membuat semuanya benar-benar dingin."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Setelah restart, query rentang `id`
  pertama: lebih banyak `hit` atau `read`? Yang kedua? Berapa jumlah
  `hit + read` di tiap kali jalan? Dan untuk `count(*)` dengan `status =
  'FAILED'` yang diulang tiga kali?
- **Perintah:** (di `~/labs/db`)
  ```
  docker compose restart db
  docker compose up -d --wait
  Q="EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM transactions WHERE id BETWEEN 1000000 AND 1010000"
  for i in 1 2 3; do pl -c "$Q" | grep -E "Index Scan|^ +Buffers|Execution"; done
  Q2="EXPLAIN (ANALYZE, BUFFERS) SELECT count(*) FROM transactions WHERE status = 'FAILED'"
  for i in 1 2 3; do pl -c "$Q2" | grep -E "Parallel Seq|Buffers|Execution" | sed -n '1p;$p'; done
  ```
  Kalau `pl` hilang (shell baru), definisikan lagi dari index.md. `grep` hanya
  menyaring baris yang kamu butuhkan.
- **Hasil diharapkan:** Tiap jalan mencetak dua baris `Buffers`: yang pertama
  milik node scan, yang kedua milik tahap `Planning` (baca yang pertama). Query
  rentang pertama: `Buffers: shared hit=11
  read=159` (jumlah 170) dan `Execution Time` beberapa milidetik. Kedua dan
  ketiga: `Buffers: shared hit=170` tanpa `read`, waktu di bawah satu
  milidetik (kurang lebih). Blok total sama, 170, tetapi sumbernya berubah.
  Angka `11` dan `159` bisa sedikit berbeda di mesinmu, jumlahnya hampir sama.
  Query `status`: jalan pertama `read` kurang lebih 25 ribu, `hit` ratusan. Di jalan
  kedua dan ketiga, `read` tetap puluhan ribu dan hanya `hit` naik sedikit.
  `Execution Time` pertama bisa lebih besar daripada yang berikutnya.
- **Gerbang 2:** Kalau mentee menyimpulkan bahwa query kedua "sudah
  dioptimalkan": minta ia menjalankan ulang tiga kali dan membaca jumlah blok
  total di tiap baris `Buffers`.
