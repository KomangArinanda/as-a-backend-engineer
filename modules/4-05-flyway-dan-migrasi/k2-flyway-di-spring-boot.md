# K2. Flyway di Spring Boot: dependency, lokasi, urutan, dan validasi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di versi referensi kamu butuh **dua** dependency: `spring-boot-starter-flyway`
  (membawa `flyway-core` dan auto-configuration Spring Boot) dan
  `org.flywaydb:flyway-database-postgresql` (dukungan PostgreSQL, modul terpisah). Skrip dibaca
  dari `classpath:db/migration`, dan migrasi jalan **sebelum** Hibernate memvalidasi.
- **Mekanisme:** Saat start: auto-configuration membuat bean Flyway, ia `validate` riwayat
  (`spring.flyway.validate-on-migrate`, bawaan `true`), lalu `migrate`, baru
  `EntityManagerFactory` dibuat. Urutan `V` dibandingkan sebagai **angka** (`2` sebelum `10`).
  Berkas yang namanya tidak cocok pola **diabaikan diam-diam** (hanya peringatan), kecuali
  `spring.flyway.validate-migration-naming=true`. Folder lokasi yang salah juga tidak error:
  Flyway menemukan nol skrip (`spring.flyway.fail-on-missing-locations` bawaan `false`).
- **Analogi:** Kurir dan alamat. Kalau alamat foldernya salah atau label paketnya salah tulis,
  kurir tidak protes, ia hanya tidak mengantar. Berhenti di sini: `validate` Hibernate sering
  jadi alarm kedua, karena tabelnya tidak ada.
- **Contoh konkret:** Hands-on: empat kerusakan yang kelihatannya "tidak apa-apa".
- **Salah kaprah umum:** (1) "`flyway-core` saja cukup, seperti tutorial lama." Di versi referensi
  tanpa starter tidak ada auto-configuration: Flyway **tidak jalan sama sekali**, tanpa pesan.
  (2) "Tidak ada error berarti skripku jalan." Cek `riwayat`. (3) "`V10` jalan sebelum `V2`."
  Versi bukan teks.
- **Pendalaman:** [S] beberapa `locations`, mis. data contoh hanya untuk dev. [B] placeholder.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi gagal start dengan `missing table [customers]` padahal `V1` ada di repo.
  Sebutkan tiga penyebab berbeda dan cara membedakannya.
- **Pertanyaan varian:** Skrip baru `V5_tambah_kolom.sql` tidak pernah jalan, tidak ada error.
  Kenapa, dan pengaturan apa yang membuatnya berisik?
- **Kriteria tuntas:** Tiga dari: nama berkas salah, lokasi salah, starter Flyway tidak ada,
  Flyway dimatikan, database yang dituju lain. Cara membedakan: baca log Flyway (ada atau tidak
  ada baris `validated N migration`), angka `N`, `riwayat`, dan URL datasource. Varian: satu garis
  bawah, jadi diabaikan; `validate-migration-naming=true`.
- **Jawaban keliru yang lazim:** "Nyalakan `ddl-auto=update` supaya tabelnya dibuat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk tiap percobaan A sampai D: error, atau start mulus?
  Kalau start mulus, apakah skripnya jalan?
- **Perintah:** (lanjut dari K1; `V1` dan `R__` masih ada)
  ```
  M=src/main/resources/db/migration
  # A. nama salah (satu garis bawah), lalu dibuat berisik
  dbbaru fly_k2
  echo "ALTER TABLE customers ADD COLUMN catatan TEXT;" > $M/V2_catatan.sql
  build && lari; riwayat
  lari --spring.flyway.validate-migration-naming=true; grep -m1 '^Invalid versioned' run.log
  rm $M/V2_catatan.sql
  # B. lokasi salah
  dbbaru fly_k2; build
  lari --spring.flyway.locations=classpath:db/migrasi; grep 'validated' run.log
  ```
  ```
  # C. urutan versi
  dbbaru fly_k2
  echo "SELECT 1;" > $M/V10__sepuluh.sql
  echo "SELECT 2;" > $M/V2__dua.sql
  build && lari
  rm $M/V2__dua.sql $M/V10__sepuluh.sql; build
  # D. dependency hilang (buang satu jar dari classpath, pom.xml tidak diubah)
  cp cp.txt cp.asli
  dbbaru fly_k2
  tr ':' '\n' < cp.asli | grep -v '/spring-boot-flyway/' | paste -sd: - > cp.txt
  lari; grep -c 'flyway' run.log; pm -c '\dt'
  tr ':' '\n' < cp.asli | grep -v '/flyway-database-postgresql/' | paste -sd: - > cp.txt
  lari
  mv cp.asli cp.txt
  ```
- **Hasil diharapkan:** **A:** start `OK` dan `riwayat` hanya berisi `V1` dan view: `V2_catatan`
  diabaikan. Dengan `validate-migration-naming` muncul `Invalid SQL filenames found:` lalu
  `Invalid versioned migration name format: V2_catatan.sql ...`. **B:** `missing table [customers]` dari `validate`, dan
  `Successfully validated 0 migrations`. **C:**
  ```text
  Migrating schema "public" to version "1 - skema awal"
  Migrating schema "public" to version "2 - dua"
  Migrating schema "public" to version "10 - sepuluh"
  ```
  **D pertama** (tanpa `spring-boot-flyway`, jar auto-configuration yang dibawa starter):
  `Schema validation: missing table [customers]`, `grep -c` mencetak `0`, `\dt` menjawab
  `Did not find any tables.` Flyway diam total. **D kedua** (tanpa modul PostgreSQL):
  `Unsupported Database: PostgreSQL ...`.
- **Gerbang 2:** Kalau mentee heran B berbunyi error padahal Flyway diam soal folder: tanya siapa
  yang mengeluh, Flyway atau Hibernate. Kalau D pertama dikira "Flyway gagal": log-nya tidak
  menyebut Flyway sama sekali.
