# K6. Index online lewat migrasi: `CONCURRENTLY` dan Flyway [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di tabel yang sibuk, index dibuat dengan `CREATE INDEX CONCURRENTLY` (3-05 K6). Ia
  tidak boleh di dalam transaksi, dan lewat Flyway butuh **dua** pengaturan.
- **Mekanisme:** (1) Skrip tanpa transaksi: di versi referensi Flyway mengenali `CONCURRENTLY`
  sendiri (log bertanda `[non-transactional]`). Berkas pendamping
  `V<n>__nama.sql.conf` berisi `executeInTransaction=false` menulis niat itu dengan jelas.
  (2) `spring.flyway.postgresql.transactional-lock=false`. Bawaannya Flyway memegang lock-nya
  dalam **transaksi terbuka** selama migrasi, sedangkan `CONCURRENTLY` menunggu transaksi lain
  yang masih menulis ke tabel itu atau masih memegang snapshot lama. Keduanya saling menunggu selamanya. Skrip non-transaksional sebaiknya berisi
  **satu** statement; mencampur dengan `ALTER TABLE` ditolak (`mixed` bawaan `false`).
- **Analogi:** Dua orang di lorong sempit: satu tidak mau jalan sebelum yang lain lewat, dan yang
  lain sedang memegang pintu untuknya. Berhenti di sini: database tidak mendeteksinya sebagai
  deadlock, karena yang menunggu di pihak Flyway adalah kode Java.
- **Contoh konkret:** Hands-on: buat gantung, lihat, bereskan.
- **Salah kaprah umum:** (1) "`executeInTransaction=false` sudah cukup." (2) "Kalau start
  menggantung, kill saja lalu start lagi." Index bisa sudah jadi tetapi tidak tercatat.
  (3) "Migrasi index boleh ditaruh bersama perubahan tabel."
- **Pendalaman:** [S] jalankan index besar sebagai langkah deploy terpisah, supaya start aplikasi
  tidak menunggu bermenit-menit. [B] `REINDEX CONCURRENTLY`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `V7` berisi satu `CREATE INDEX CONCURRENTLY`, dua pengaturannya sudah benar.
  Di produksi sudah 15 menit belum selesai. `pg_stat_activity` menunjukkan `CREATE INDEX` menunggu
  `virtualxid`, dan sesi job laporan (`REPEATABLE READ`) `idle in transaction` sejak 40 menit lalu.
  Apa yang terjadi, dan apa pilihanmu?
- **Pertanyaan varian:** Rekan mengusulkan `IF NOT EXISTS` di skrip index supaya start ulang tidak
  gagal `already exists`. Kapan usul itu berbahaya?
- **Kriteria tuntas:** Index menunggu transaksi lama milik sesi lain, bukan hang karena Flyway.
  Jangan bunuh aplikasi. Selesaikan job itu, atau sesudah dipastikan aman akhiri sesinya
  (`pg_terminate_backend`); lalu pastikan `indisvalid` `t`. Pencegahan: batasi umur transaksi
  (`idle_in_transaction_session_timeout`) atau jadwalkan di luar job. Varian: kalau yang tersisa
  index `INVALID`, `IF NOT EXISTS` melewatinya, riwayat mencatat sukses, padahal index tidak
  terpakai (dan `UNIQUE` tidak bisa diandalkan).
- **Jawaban keliru yang lazim:** "PostgreSQL pasti membatalkan index kalau aplikasi mati."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan pengaturan bawaan, start selesai atau tidak? Sesudah
  proses dibunuh, apakah index ada? Apakah tercatat di riwayat?
- **Perintah:** (lanjut; folder migrasi hanya berisi `V1` dan `R__`)
  ```
  M=src/main/resources/db/migration
  dbbaru fly_k6; build && lari
  echo "CREATE INDEX CONCURRENTLY idx_nama ON customers(full_name);" > $M/V2__index_nama.sql
  echo "executeInTransaction=false" > $M/V2__index_nama.sql.conf
  build
  java -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication > gantung.log 2>&1 &
  APP=$!
  sleep 20
  pm -c "SELECT state, wait_event, left(query, 45) AS query FROM pg_stat_activity WHERE datname = current_database() AND (state <> 'idle')  AND pid <> pg_backend_pid()"
  kill -9 $APP; wait $APP 2>/dev/null
  sleep 3
  pm -c "SELECT indexrelid::regclass, indisvalid FROM pg_index WHERE indexrelid::regclass::text = 'idx_nama'"; riwayat
  ```
  ```
  echo "--- start ulang, lock sudah diperbaiki"
  lari --spring.flyway.postgresql.transactional-lock=false; riwayat
  pm -c "DROP INDEX CONCURRENTLY idx_nama"
  lari --perawatan=repair --spring.jpa.hibernate.ddl-auto=none
  lari --spring.flyway.postgresql.transactional-lock=false; riwayat
  rm $M/V2__index_nama.sql $M/V2__index_nama.sql.conf; build
  ```
- **Hasil diharapkan:** Selama gantung ada dua sesi: `idle in transaction` (milik Flyway) dan
  `active`, `wait_event` `virtualxid`, `CREATE INDEX CONCURRENTLY idx_nama ...`. Sesudah proses
  mati: `idx_nama | t` (database menyelesaikannya) tetapi riwayat **hanya `V1` dan view**.
  Start ulang gagal `ERROR: relation "idx_nama" already exists` dan menambah baris `2` dengan
  `success` `f`. Sesudah `DROP INDEX`, `repair`, dan start lagi: `V2` jalan `[non-transactional]`
  dan `success` `t`. Di lab, taruh `spring.flyway.postgresql.transactional-lock=false` di
  `application.properties`.
- **Gerbang 2:** Kalau mentee ingin menulis `success = t` dengan tangan: tanya bagaimana ia tahu
  index itu lengkap dan sama dengan skripnya.
