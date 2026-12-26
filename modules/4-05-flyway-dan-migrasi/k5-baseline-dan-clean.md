# K5. `baseline-on-migrate` dan `clean`: dua saklar berbahaya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Flyway menolak database yang **berisi tetapi tanpa riwayat**. `baseline` berkata
  "anggap database ini sudah di versi N, mulai catat dari sini". `clean` **menghapus semua objek**
  di schema.
- **Mekanisme:** `spring.flyway.baseline-on-migrate=true` (bawaan `false`) membuat baris `BASELINE`
  otomatis di database berisi mana pun, dengan versi `baseline-version` (bawaan `1`). Skrip versi
  itu ke bawah **dilewati** tanpa memeriksa apakah isinya cocok. Pakai hanya sekali, sadar, saat
  mengadopsi database lama yang skemanya sudah dibandingkan dengan `V1`. `spring.flyway.clean-disabled`
  bawaan `true`. Biarkan. `false` hanya untuk database lab atau tes yang boleh hilang.
- **Analogi:** `baseline` itu cap "sudah diperiksa" tanpa memeriksa. `clean` itu tombol format
  disk. Berhenti di sini: format biasanya bertanya dulu, `clean` tidak.
- **Contoh konkret:** Hands-on: URL datasource tertukar ke database tim lain.
- **Salah kaprah umum:** (1) "`baseline-on-migrate: true` itu konfigurasi standar." Ia mematikan
  penolakan yang melindungimu saat salah database. (2) "`clean` hanya menghapus tabel buatan
  Flyway." Semua objek di schema, termasuk milik orang lain. (3) "Baseline memeriksa skema."
- **Pendalaman:** [S] user database aplikasi tanpa hak `DROP`. [B] banyak schema.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Produksi dan staging lama sama-sama di-baseline di versi 1. Ternyata staging
  punya satu index yang tidak ada di produksi maupun di `V1`. Apa akibatnya, kapan baru terasa,
  dan bagaimana membuat produksi, staging, dan database baru jadi sama?
- **Pertanyaan varian:** Repo berisi `V1` sampai `V5`. Database lama di-baseline dengan
  `baseline-version=3`. Skrip mana yang jalan di database lama, dan mana di database baru? Kapan
  angka 3 itu benar?
- **Kriteria tuntas:** Baseline tidak memeriksa apa pun, jadi bedanya menetap tanpa error.
  Terasa saat ada skrip yang membuat atau mengandaikan index itu (gagal di salah satu), atau saat
  performa berbeda. Perbaikan: putuskan index itu dipakai atau tidak, lalu satu skrip versi baru
  yang aman di kedua keadaan (`IF NOT EXISTS` atau `IF EXISTS`, sesudah definisinya dicek sama).
  Varian: lama menjalankan `V4`, `V5`; baru `V1` sampai `V5`. Benar hanya kalau efek `V1` sampai
  `V3` sudah ada di database lama.
- **Jawaban keliru yang lazim:** "`clean` lalu migrate ulang" di produksi.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Database berisi satu tabel asing. Start biasa: apa yang
  terjadi? Dengan `baseline-on-migrate`, apakah tabel `customers` dibuat?
- **Perintah:** (lanjut; folder migrasi hanya berisi `V1` dan `R__`)
  ```
  dbbaru fly_k5; build
  pm -c "CREATE TABLE catatan_tim_lain(isi TEXT)" -c "INSERT INTO catatan_tim_lain VALUES ('penting')"
  lari
  echo "--- baseline"; lari --spring.flyway.baseline-on-migrate=true; pm -c '\dt'
  riwayat
  ```
  Sekarang `clean`, di database lab ini saja:
  ```
  echo "--- clean bawaan"; lari --perawatan=clean --spring.jpa.hibernate.ddl-auto=none
  echo "--- clean dibuka"; lari --perawatan=clean --spring.jpa.hibernate.ddl-auto=none --spring.flyway.clean-disabled=false
  pm -c '\dt'
  ```
- **Hasil diharapkan:** Start biasa: `Found non-empty schema(s) "public" but no schema history
  table. ...`. Dengan baseline:
  ```text
  Successfully baselined schema with version: 1
  Migrating schema "public" with repeatable migration "view pelanggan"
  Migration of schema "public" with repeatable migration "view pelanggan" failed! Changes successfully rolled back.
  Message    : ERROR: relation "customers" does not exist
  ```
  `V1` **dilewati**, jadi `customers` tidak pernah dibuat, dan view yang membutuhkannya gagal.
  Tanpa view itu, yang mengeluh baru `validate` (`missing table`). `\dt` menunjukkan
  `catatan_tim_lain` dan `flyway_schema_history`: database orang lain sekarang punya riwayatmu.
  `riwayat`: satu baris `<< Flyway Baseline >>`, `type` `BASELINE`, checksum kosong.
  Clean bawaan: `Unable to execute clean as it has been disabled with the 'flyway.cleanDisabled'
  property.` Clean dibuka: `>> clean selesai`, lalu `Did not find any tables.` Tabel tim lain ikut hilang.
- **Gerbang 2:** Kalau mentee bilang "datanya bisa dibuat ulang dengan migrate": tanya dari mana
  isi `penting` datang. Migrasi membangun skema, bukan mengembalikan data.
