# K5. Biaya dan kebersihan index [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Setiap index punya tagihan: ruang disk, waktu tulis, dan perawatan.
  Index yang tidak pernah dipakai tetap menagih. Kebiasaan sehat: tiap index
  punya alasan yang bisa kamu tunjukkan (query mana, plan mana), dan index yang
  tidak terbukti dipakai kamu pertimbangkan untuk dibuang.
- **Mekanisme:** Ukuran: `pg_relation_size('nama_index')`, total semua index
  tabel lewat `pg_indexes_size('tabel')`. Tulis: tiap `INSERT` menambah entri di
  setiap index, jadi makin banyak index, makin lambat tulis. Pemakaian:
  `pg_stat_user_indexes` punya `idx_scan`, berapa kali index dipakai sejak
  statistik direset. Index dengan `idx_scan = 0` selama periode beban
  yang representatif (bukan sehari sepi) adalah kandidat dibuang. Index
  `PRIMARY KEY` dan `UNIQUE` menjaga aturan data, jadi jangan dibuang hanya
  karena `idx_scan` nol. Membuat index: `CREATE INDEX` biasa menahan **penulisan**
  ke tabel sampai selesai. `CREATE INDEX CONCURRENTLY` tidak menahan tulis,
  tetapi lebih lambat, tidak boleh di dalam blok transaksi, dan kalau gagal
  meninggalkan index berstatus tidak valid (`indisvalid = false`) yang harus
  kamu buang. Detail operasional (kapan, risikonya di produksi) dibahas di
  3-05, dan cara menaruhnya di migrasi ada di modul Flyway Track 4.
- **Analogi:** Index seperti rak tambahan di gudang. Tiap barang masuk harus
  ditaruh di semua rak. Rak yang tidak pernah dipakai tetap memenuhi gudang dan
  memperlambat penerimaan barang. Analogi berhenti di sini: kamu tidak perlu
  menghentikan gudang untuk membongkar rak, kecuali sedang dibangun tanpa
  `CONCURRENTLY`.
- **Contoh konkret:** Menyisipkan 300.000 baris ke tabel kosong: kurang lebih
  0,1 sampai 0,25 detik tanpa index, kurang lebih 0,35 detik dengan satu index, kurang
  lebih 1,3 detik dengan tiga index (satu covering).
- **Salah kaprah umum:** (1) "`idx_scan` nol, hapus saja." Cek dulu apakah itu
  index `UNIQUE` atau penjaga foreign key, dan apakah periode ukurnya cukup
  panjang. (2) "`CONCURRENTLY` selalu aman." Ia bisa gagal dan meninggalkan
  index tidak valid. (3) "Lebih banyak index berarti baca lebih cepat tanpa
  harga." Tiap index mengurangi kecepatan tulis dan menambah disk.
- **Pendalaman:** [S] `pg_stat_reset()` dan periode pengamatan. [B] Index
  yang bloat dan `REINDEX CONCURRENTLY`.

## Fakta tambahan di halaman (hasil percobaan)
- Sisip 50.000 baris: WAL 50.001 catatan tanpa index, 151.525 dengan dua index.
- Studi kasus halaman: `CREATE INDEX` biasa memegang `ShareLock` dan `INSERT` kena
  `lock_timeout`; dengan `CONCURRENTLY` `INSERT` lolos.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Ada index `(pelanggan_id)` dan `(pelanggan_id, dibuat)`, keduanya
  punya `idx_scan` di atas nol. Mana kandidat dibuang, apa yang kamu cek dulu,
  dan bagaimana melakukannya?
- **Pertanyaan varian:** Tiap malam 50 juta baris dimuat ke tabel laporan yang selama
  pemuatan tidak dibaca atau ditulis pihak lain. Tabel punya primary key dan
  empat index biasa, dan pemuatan terlalu lama. Opsi apa yang kamu punya, dan
  apa harganya?
- **Kriteria tuntas:** Kandidat: `(pelanggan_id)`, karena kolom depan composite melayani
  query yang sama. Cek plan query pemakainya tanpa index itu di salinan atau
  staging, ukurannya, dan bahwa ia bukan penjaga constraint; simpan DDL, buang
  dengan `DROP INDEX CONCURRENTLY`. Varian: tiap baris memelihara semua index,
  jadi buang index biasa sebelum memuat dan bangun lagi sesudahnya (`CREATE
  INDEX` biasa boleh karena tidak ada penulis lain), pertahankan primary key.
  Harga: waktu bangun ulang, tabel belum ber-index sampai selesai, dan risiko
  lupa membangun bila job gagal; ukur total waktunya.
- **Jawaban keliru yang lazim:** "Dua-duanya dipakai, jadi jangan disentuh." "Index tidak
  ada hubungannya dengan lama pemuatan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dari tiga index baru, mana yang
  `idx_scan`-nya naik setelah `l1`? Berapa kali lebih lambat menyisipkan 300.000
  baris saat tabel punya tiga index dibanding tanpa index?
- **Perintah:**
  ```
  pl -c "CREATE INDEX idx_a ON transactions (created_at)" -c "CREATE INDEX idx_b ON transactions (user_id, created_at)" -c "CREATE INDEX idx_c ON transactions (merchant_id)"
  pl -f /sql/l1.sql > /dev/null
  pl -c "SELECT indexrelname, idx_scan, pg_size_pretty(pg_relation_size(indexrelid)) AS ukuran FROM pg_stat_user_indexes WHERE relname = 'transactions' ORDER BY indexrelname"
  pl -At -c "SELECT pg_size_pretty(pg_indexes_size('transactions'))"
  pl -c "DROP INDEX idx_a, idx_b, idx_c"
  pl -c "CREATE TABLE trx_w (LIKE transactions INCLUDING DEFAULTS)"
  cat > sql/w.sql <<'SQL'
  \timing on
  TRUNCATE trx_w;
  INSERT INTO trx_w SELECT * FROM transactions WHERE id <= 300000;
  SQL
  echo "-- 0 index"; pl -f /sql/w.sql | grep "^Time" | tail -1
  pl -c "CREATE INDEX w1 ON trx_w (created_at)"
  echo "-- 1 index"; pl -f /sql/w.sql | grep "^Time" | tail -1
  pl -c "CREATE INDEX w2 ON trx_w (status, created_at) INCLUDE (payment_method, amount)" -c "CREATE INDEX w3 ON trx_w (user_id, created_at)"
  echo "-- 3 index"; pl -f /sql/w.sql | grep "^Time" | tail -1
  pl -c "DROP TABLE trx_w"
  pl -c "BEGIN; CREATE INDEX CONCURRENTLY idx_x ON transactions (merchant_id);"
  pl -c "CREATE INDEX CONCURRENTLY idx_m ON transactions (merchant_id)" -c "SELECT indexrelid::regclass, indisvalid FROM pg_index WHERE indrelid = 'transactions'::regclass"
  pl -c "DROP INDEX idx_m"
  ```
- **Hasil diharapkan:** Tabel pertama: `idx_a` punya `idx_scan` 1 atau lebih, `idx_b` dan
  `idx_c` `0`. Ukuran kurang lebih 43 MB, 60 MB, dan 13 MB. `pg_indexes_size`
  kurang lebih 160 MB (termasuk primary key 43 MB), hampir 80 persen tabel. Waktu
  `INSERT` 300.000 baris (kurang lebih, mesinmu berbeda, jalankan dua kali
  bila angka pertama aneh): 0 index kurang lebih 100 sampai 250 ms, 1 index kurang
  lebih 350 ms, 3 index kurang lebih 1,3 detik. Perintah `BEGIN; CREATE INDEX
  CONCURRENTLY ...` gagal dengan `CREATE INDEX CONCURRENTLY cannot run inside
  a transaction block`. Build `CONCURRENTLY` yang benar selesai, dan
  `indisvalid` `t` untuk `idx_m` dan primary key.
- **Gerbang 2:** Kalau mentee menyimpulkan "index kedua dan ketiga tak
  berguna": minta ia menunjuk query yang justru butuh `idx_b` (`user_id = ?
  AND created_at >= ?`, K3) dan menjelaskan bahwa `l1` memang tidak
  membutuhkannya.
