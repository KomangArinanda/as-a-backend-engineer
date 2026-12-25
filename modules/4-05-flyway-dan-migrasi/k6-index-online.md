# K6. Index online lewat migrasi: `CONCURRENTLY` dan Flyway [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di tabel yang sibuk, index dibuat dengan `CREATE INDEX CONCURRENTLY` (3-05 K6). Ia
  tidak boleh di dalam transaksi, dan lewat Flyway butuh **dua** pengaturan.
- **Mekanisme:** (1) Skrip tanpa transaksi: di versi referensi Flyway mengenali `CONCURRENTLY`
  sendiri (log bertanda `[non-transactional]`). Berkas pendamping
  `V<n>__nama.sql.conf` berisi `executeInTransaction=false` menulis niat itu dengan jelas.
  (2) `spring.flyway.postgresql.transactional-lock=false`. Bawaannya Flyway memegang lock-nya
  dalam **transaksi terbuka** selama migrasi, sedangkan `CONCURRENTLY` menunggu semua transaksi
  lama selesai. Keduanya saling menunggu selamanya. Skrip non-transaksional sebaiknya berisi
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
- **Pertanyaan:** Deploy yang menambah index `CONCURRENTLY` menggantung 20 menit. Apa yang kamu
  lihat di database, dan apa yang kamu periksa **sebelum** start ulang?
- **Pertanyaan varian:** Skrip itu gagal karena data duplikat (index `UNIQUE`). Apa yang tertinggal
  dan bagaimana membereskannya?
- **Kriteria tuntas:** `pg_stat_activity`: `CREATE INDEX` menunggu (`virtualxid`) dan ada sesi
  `idle in transaction`. Sebelum ulang: `pg_index.indisvalid` dan riwayat. Perbaikan: dua
  pengaturan di atas. Varian: baris `success = f` dan index `INVALID`; `DROP INDEX CONCURRENTLY`,
  `repair`, bereskan data, ulang.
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
