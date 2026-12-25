# Break-it

Hanya di lab (`~/labs/spring/4-05`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `REPO` terisi, dan fungsi dari
Persiapan terdefinisi. Semua sabotase berjalan di **salinan** `idptoko`, bukan aslinya. Jangan
beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis.

## Skenario 1: Deploy gagal sesudah "perubahan kecil"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-05
  rm -rf db.git && cp -r src/main/resources/db db.git
  salin idptoko idptoko_prod
  echo "ALTER TABLE customers ALTER COLUMN full_name TYPE VARCHAR(200);" >> src/main/resources/db/migration/V1__skema_awal.sql
  build && lari
  ```
  Beri tahu mentee: "Rekanmu melebarkan kolom nama. Di database barunya jalan. Di `idptoko_prod`
  aplikasi tidak mau start. Folder `db.git` adalah isi git terakhir. Pulihkan dan tetap penuhi
  permintaannya."
- **Gejala:** `Migration checksum mismatch for migration version 1`, dengan dua angka checksum.
- **Petunjuk 1 (penuntun):** Versi berapa yang dikeluhkan, dan apa bedanya dengan isi git?
  (`diff -r db.git src/main/resources/db`)
- **Petunjuk 2 (arah):** Database yang sudah jalan tidak akan mengulang `V1`. Lewat apa perubahan
  baru bisa sampai ke sana?
- **Akar masalah:** `V1` yang sudah dijalankan diedit. Checksum berkas tidak lagi sama dengan
  riwayat, dan `ALTER` di dalamnya tidak akan pernah jalan di database lama.
- **Perbaikan benar:** kembalikan `V1` (`cp db.git/migration/V1__skema_awal.sql
  src/main/resources/db/migration/`), buat `V6__perlebar_full_name.sql` berisi `ALTER` itu,
  `build && lari`. Bukti: `V6` `success` `t`, checksum `V1` di riwayat tidak berubah,
  `\d customers` menunjukkan `character varying(200)`. **Bukan perbaikan:** menghapus baris
  riwayat (error berganti `Detected resolved migration not applied to database: 1`, dan memaksanya
  dengan `out-of-order` menabrak tabel yang ada), `clean` (data hilang), `repair` (aplikasi
  start, tetapi kolom tetap 128: database lama berbeda dari database baru).
- **Pemulihan lab:**
  ```
  rm -f src/main/resources/db/migration/V6__perlebar_full_name.sql
  cp db.git/migration/* src/main/resources/db/migration/
  export DB_NAME=idptoko; admin -c "DROP DATABASE IF EXISTS idptoko_prod WITH (FORCE)"
  build && lari
  ```
- **Pertanyaan pencegahan:** "Bagaimana ini ketahuan sebelum deploy?" (Review menolak diff pada
  `V*` lama; CI menjalankan `validate` terhadap database yang sudah dimigrasi dengan cabang utama.)

## Skenario 2: Jalan di dev, gagal start di produksi
- **Prasyarat:** tugas mandiri lolos review hasil; `Customer.java` punya baris
  `private String fullName;`.
- **Sabotase (perintah):**
  ```
  cp src/main/java/lab/idp/toko/Customer.java Customer.asli
  salin idptoko idptoko_prod
  salin idptoko idptoko_dev
  awk '{print} /private String fullName;/ {print ""; print "    private String deliveryNote;"}' Customer.asli > src/main/java/lab/idp/toko/Customer.java
  build && lari --spring.jpa.hibernate.ddl-auto=update
  export DB_NAME=idptoko_prod; lari
  ```
  Beri tahu mentee: "Fitur catatan kirim jalan di dev (`idptoko_dev`). Di produksi
  (`idptoko_prod`) aplikasi gagal start. Kode yang sama. Cari bedanya dan perbaiki untuk keduanya."
- **Gejala:** `Schema validation: missing column [delivery_note] in table [customers]`.
- **Petunjuk 1 (penuntun):** Kolom itu ada di dev? Siapa yang membuatnya? Lihat `riwayat` di kedua
  database.
- **Petunjuk 2 (arah):** Kalau kamu menulis migrasi sekarang, apa yang terjadi di dev yang sudah
  punya kolomnya?
- **Akar masalah:** dev dijalankan dengan `ddl-auto=update`, jadi Hibernate menambah kolom tanpa
  skrip. Produksi `validate` dan tidak pernah mendapat kolom itu.
- **Perbaikan benar:** `V6__tambah_delivery_note.sql` (`ADD COLUMN delivery_note VARCHAR(255)`),
  buang kolom buatan Hibernate di dev (`export DB_NAME=idptoko_dev; pm -c "ALTER TABLE customers
  DROP COLUMN delivery_note"`, atau bangun ulang database dev), lalu `build && lari` di kedua
  database. Pastikan tidak ada `ddl-auto=update` di konfigurasi mana pun. Periksa juga diff skema:
  `update` mengubah kolom lain tanpa diminta. Di dev, `\d customers` menunjukkan `email`,
  `full_name`, dan `phone_number` sudah menjadi `character varying(255)`. Database dev lebih
  aman dibangun ulang (`dbbaru idptoko_dev && lari`).
  **Bukan perbaikan:** menambah kolom dengan tangan di produksi, atau `ddl-auto=update` di produksi.
- **Pemulihan lab:**
  ```
  cp Customer.asli src/main/java/lab/idp/toko/Customer.java && rm Customer.asli
  rm -f src/main/resources/db/migration/V6__tambah_delivery_note.sql
  export DB_NAME=idptoko; admin -c "DROP DATABASE IF EXISTS idptoko_prod WITH (FORCE)" -c "DROP DATABASE IF EXISTS idptoko_dev WITH (FORCE)"
  build && lari
  ```
- **Pertanyaan pencegahan:** "Kenapa dev dan produksi boleh berbeda pengaturan, dan pengaman apa
  yang bisa dipasang?" (`validate` di semua lingkungan; database dev dibangun hanya dari migrasi.)
