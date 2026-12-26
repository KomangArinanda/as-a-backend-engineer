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

## Fakta tambahan (dipakai halaman)
- Studi kasus halaman: `UPDATE` semua baris menggandakan ukuran tabel latihan
  (6667 menjadi 13810 blok untuk `count(*)`). `VACUUM` biasa tidak mengecilkan
  berkas; `VACUUM FULL` mengecilkannya (7143 blok) tetapi mengunci tabel penuh.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah node menunjukkan `Buffers: shared hit=1200 read=3800`
  dan mengembalikan 50 baris. Kira-kira berapa MB yang disentuh, berapa MB
  datang dari luar shared buffers, berapa blok dikerjakan per baris hasil, dan
  apa yang kamu periksa berikutnya?
- **Pertanyaan varian:** Dua query sama-sama mengembalikan 1 baris. A:
  `shared hit=4`. B: `shared hit=25000`, tanpa `read`, 60 ms. Rekan bilang B
  sudah optimal karena semuanya dari memori. Setuju?
- **Kriteria tuntas:** 5000 blok x 8 kB, sekitar 39 MB; 3800 blok, sekitar 30
  MB dari luar. Sekitar 100 blok per baris hasil: banyak kerja untuk sedikit
  hasil. Periksa jenis scan dan `Rows Removed by Filter` di node itu. Varian:
  tidak. B mengerjakan 25.000 blok (sekitar 195 MB) untuk 1 baris, ribuan kali
  kerja A. `hit` hanya berarti sumbernya memori.
- **Jawaban keliru yang lazim:** "`read` 3800 berarti disknya lambat." "Semua `hit`
  berarti sudah paling efisien."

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
