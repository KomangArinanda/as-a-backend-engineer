# K6. Membuat index di tabel yang sedang dipakai: CONCURRENTLY dan index INVALID [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `CREATE INDEX` biasa mengunci tabel dari **penulisan** (`INSERT`,
  `UPDATE`, `DELETE`) selama index dibangun. Pembacaan jalan terus. Di tabel
  dengan 2 juta baris itu sekitar satu detik, di tabel 200 juta baris bisa
  menit, dan di jam sibuk antrean tulis menumpuk sampai aplikasi
  timeout. `CREATE INDEX CONCURRENTLY` membangun index tanpa menahan tulis,
  dengan harga: lebih banyak pekerjaan (membaca tabel dua kali), kadang lebih
  lambat, tidak boleh di dalam blok transaksi, dan **bisa gagal** dengan
  meninggalkan index `INVALID` yang harus kamu bersihkan sendiri.
- **Mekanisme:** Build biasa mengambil lock yang menahan tulis. Build
  `CONCURRENTLY` mengambil lock yang lebih lemah (`ShareUpdateExclusiveLock`,
  tulis boleh jalan), membangun index dalam beberapa fase, dan **menunggu
  transaksi lama selesai** di antara fase. Akibatnya satu transaksi yang
  menggantung (idle in transaction) menahan build tanpa batas. Karena
  tidak atomik, kegagalan di tengah (dibatalkan `statement_timeout`, koneksi
  putus, pelanggaran `UNIQUE`, deadlock) **tidak membatalkan** semuanya:
  entri index tertinggal di katalog dengan `indisvalid = false`. Index
  `INVALID` tidak dipakai planner. Ia mungkin tetap **dirawat saat tulis**
  (`indisready = true`) dan tetap memakan disk, jadi membayar harga tanpa
  memberi manfaat. Mendeteksi: `SELECT indexrelid::regclass, indisvalid,
  indisready FROM pg_index WHERE NOT indisvalid`, atau `\d tabel` yang menandainya
  `INVALID`. Membersihkan: `DROP INDEX CONCURRENTLY nama` (tidak menahan tulis,
  juga tidak boleh di dalam transaksi), lalu buat ulang dengan nama yang
  sama (nama yang sudah ada akan menolak). Melepas index yang sudah valid di
  produksi memakai perintah yang sama. Aturan operasional: bangun di luar jam
  puncak, atur `statement_timeout` dengan sadar (jangan membuatnya lebih
  pendek dari lama build, jangan juga tanpa batas), cek `pg_index` setelahnya,
  dan sebelum mulai pastikan tidak ada transaksi panjang
  (`pg_stat_activity`). Migrasi skema memakai alat seperti Flyway:
  menjalankan perintah ini lewat migrasi butuh pengaturan transaksi
  tersendiri. Itu dibahas di modul Flyway di Track 4, bukan di sini.
- **Analogi:** Membangun jalan baru di jalan yang masih ramai. Cara biasa:
  tutup jalan, selesai cepat, tetapi semua mobil berhenti. Cara
  `CONCURRENTLY`: buka satu lajur, kerja sambil lalu lintas jalan, lebih lama,
  dan kalau pekerja pergi di tengah jalan, setengah jalan tertinggal
  dengan kerucut yang harus kamu bongkar. Analogi berhenti di sini: jalan
  setengah jadi di database masih ikut dirawat saat kendaraan lewat
  (tulis), kalau statusnya `indisready`.
- **Salah kaprah umum:** (1) "`CONCURRENTLY` aman sepenuhnya." Ia bisa gagal dan
  meninggalkan sampah. (2) "Index `INVALID` tidak berbahaya karena tidak
  dipakai." Ia bisa tetap menambah biaya tulis dan selalu memakan disk. (3) "Cukup `DROP INDEX` biasa." Itu menahan tulis di tabel
  yang sibuk, pakai `DROP INDEX CONCURRENTLY`.
- **Pendalaman:** [S] `REINDEX CONCURRENTLY` untuk index yang membengkak.
  [B] Fase build `CONCURRENTLY` di `pg_stat_progress_create_index`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim ingin menambah index di tabel transaksi 200 juta baris
  pada jam kerja. Satu orang bilang `CREATE INDEX` biasa "cuma beberapa menit".
  Apa risikonya, apa alternatifnya, dan apa yang kamu periksa sesudahnya?
- **Pertanyaan varian:** Build `CONCURRENTLY` dibatalkan di tengah karena
  `statement_timeout`. Pagi harinya tulis ke tabel itu terasa lebih lambat
  dari kemarin. Apa dugaanmu dan bagaimana membuktikannya?
- **Kriteria tuntas:** Build biasa menahan semua tulis selama menit itu, jadi
  antrean menumpuk dan request timeout. Alternatif: `CREATE INDEX CONCURRENTLY`
  di luar blok transaksi, di luar jam puncak, dengan `statement_timeout`
  yang cukup. Sesudahnya periksa `pg_index.indisvalid` dan plan. Varian:
  ada index `INVALID` yang masih dirawat saat tulis (`indisready = true`).
  Bukti: `SELECT ... FROM pg_index WHERE NOT indisvalid`. Perbaikan: `DROP INDEX
  CONCURRENTLY`, lalu ulangi build di waktu yang tepat.
- **Jawaban keliru yang lazim:** "Index `INVALID` hilang sendiri." "`REINDEX`
  memperbaikinya tanpa melihat kenapa gagal." "Jalankan di dalam transaksi
  supaya bisa di-rollback."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Saat `CREATE INDEX` biasa berjalan, apakah
  `SELECT` terblokir? `INSERT`? Apa yang terjadi kalau `CONCURRENTLY` dijalankan
  dalam `BEGIN ... COMMIT`? Setelah build `UNIQUE` gagal karena duplikat,
  apakah index tetap ada?
- **Perintah:** (di `~/labs/db`; `pl` dari `index.md`. Tabel salinan `trx_copy`
  dibuang di akhir, `transactions` tidak disentuh)
  ```
  pl -c "CREATE TABLE trx_copy AS SELECT * FROM transactions" -c "ANALYZE trx_copy"
  ( pl -c "BEGIN" -c "CREATE INDEX idx_blk ON trx_copy (merchant_id)" -c "SELECT pg_sleep(6)" -c "COMMIT" > /dev/null 2>&1 & )
  sleep 2
  echo "-- baca saat build biasa"; pl -At -c "SELECT count(*) FROM trx_copy WHERE id < 100"
  echo "-- tulis saat build biasa"; pl -c "SET lock_timeout = '1s'" -c "INSERT INTO trx_copy SELECT * FROM transactions WHERE id = 1"
  pl -At -c "SELECT mode, granted FROM pg_locks WHERE relation = 'trx_copy'::regclass AND mode LIKE 'Share%'"
  sleep 5
  pl -c "DROP INDEX idx_blk"
  ```
  Sekarang `CONCURRENTLY`: tidak boleh di transaksi, dan tulis jalan terus.
  Satu transaksi lama (snapshot terbuka) sengaja dibuat supaya build
  menunggu cukup lama untuk kita amati:
  ```
  pl -c "BEGIN; CREATE INDEX CONCURRENTLY idx_x ON trx_copy (merchant_id);"
  ( pl -c "BEGIN ISOLATION LEVEL REPEATABLE READ" -c "SELECT 1" -c "SELECT pg_sleep(7)" -c "COMMIT" > /dev/null 2>&1 & )
  sleep 1
  ( pl -c "CREATE INDEX CONCURRENTLY idx_cic ON trx_copy (merchant_id)" > /dev/null 2>&1 & )
  sleep 2
  pl -At -c "SELECT mode, granted FROM pg_locks WHERE relation = 'trx_copy'::regclass AND mode LIKE 'Share%'"
  echo "-- tulis saat build concurrent"; pl -c "SET lock_timeout = '1s'" -c "INSERT INTO trx_copy SELECT * FROM transactions WHERE id = 1"
  sleep 7
  pl -At -c "SELECT indexrelid::regclass, indisvalid FROM pg_index WHERE indrelid = 'trx_copy'::regclass"
  pl -c "DROP INDEX CONCURRENTLY idx_cic"
  ```
  Terakhir, build yang gagal dan pembersihannya:
  ```
  pl -c "CREATE UNIQUE INDEX CONCURRENTLY idx_u ON trx_copy (user_id)"
  pl -c "SELECT indexrelid::regclass AS idx, indisvalid, indisready FROM pg_index WHERE NOT indisvalid"
  pl -c "CREATE UNIQUE INDEX CONCURRENTLY idx_u ON trx_copy (user_id)"
  pl -c "DROP INDEX CONCURRENTLY idx_u"
  pl -At -c "SELECT count(*) FROM pg_index WHERE NOT indisvalid"
  pl -c "DROP TABLE trx_copy"
  ```
- **Hasil diharapkan:** Saat build biasa berjalan: `SELECT` mengembalikan `99`,
  `INSERT` gagal dengan `ERROR: canceling statement due to lock timeout`, dan
  `pg_locks` menunjukkan `ShareLock|t`. `BEGIN; CREATE INDEX CONCURRENTLY ...`
  gagal dengan `CREATE INDEX CONCURRENTLY cannot run inside a transaction
  block`. Saat build `CONCURRENTLY`: `pg_locks` menunjukkan
  `ShareUpdateExclusiveLock|t`, `INSERT` berhasil (`INSERT 0 1`, beberapa
  milidetik), dan sesudahnya `idx_cic|t`. `CREATE UNIQUE INDEX CONCURRENTLY`
  gagal dengan `could not create unique index "idx_u"` dan `Key (user_id)=(...)
  is duplicated`. Daftar `NOT indisvalid` memuat `idx_u|f|f`. Mengulang perintah
  yang sama gagal dengan `relation "idx_u" already exists`. Setelah `DROP INDEX
  CONCURRENTLY`, jumlah index tidak valid `0`.
- **Gerbang 2:** Kalau mentee menjawab bahwa `idx_u` "hilang sendiri" karena
  error: minta ia menjalankan `SELECT ... FROM pg_index WHERE NOT indisvalid`
  dan menunjukkan barisnya.
