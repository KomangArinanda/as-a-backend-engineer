# K1. Skema sebagai kode: skrip berversi, riwayat, dan checksum [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Perubahan skema ditulis sebagai skrip SQL di repo, di-review seperti kode, dan
  dijalankan otomatis **sekali** per database. Flyway mencatat apa yang sudah jalan di tabel
  `flyway_schema_history`. Hibernate tetap `ddl-auto=validate`: ia hanya memeriksa, tidak mengubah.
- **Mekanisme:** Dua jenis nama berkas. `V<versi>__<deskripsi>.sql` (dua garis bawah) berjalan
  sekali, urut menurut nomor versi. `R__<deskripsi>.sql` (*repeatable*) berjalan sesudah semua `V`
  dan dijalankan **lagi** tiap isinya berubah, cocok untuk view atau function
  (`CREATE OR REPLACE`). Untuk tiap skrip Flyway menyimpan versi, nama, **checksum** (angka hasil
  hitung isi berkas), waktu, dan status berhasil. Saat start, checksum berkas dibandingkan dengan
  yang tercatat. Beda pada skrip `V` berarti error. Komentar pun ikut dihitung.
- **Analogi:** Buku kas. Transaksi yang sudah dicatat tidak dihapus atau ditimpa. Kalau salah,
  kamu tulis baris koreksi. Analogi ini berhenti di satu titik: `R__` memang boleh ditulis ulang,
  karena ia menggambarkan keadaan terakhir sebuah view.
- **Contoh konkret:** Hands-on: V1 dan satu view, lalu start dua kali.
- **Salah kaprah umum:** (1) "Skrip dijalankan setiap start." `V` hanya sekali. (2) "`R__` untuk
  semua hal yang mau diulang, termasuk isi data." Ia jalan tiap isinya berubah, jadi harus aman
  diulang. (3) "`ddl-auto=update` cukup untuk tim kecil." Tidak ada riwayat, tidak ada review, dan
  tiap database bisa berbeda diam-diam (Break-it).
- **Pendalaman:** [S] callback `afterMigrate`. [B] migrasi berbasis Java.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Repo berisi `V1` sampai `V8` dan satu `R__` yang isinya tidak berubah sejak
  `V3` dirilis. Database staging sudah menjalankan `V1` sampai `V6` beserta `R__` itu. Rekan baru
  punya database kosong. Saat keduanya start, skrip mana yang jalan di masing-masing, dan kenapa?
- **Pertanyaan varian:** Di database X, riwayat punya dua baris untuk view yang sama dengan
  checksum berbeda. Di database Y hanya satu baris. Kodenya sama. Ada yang rusak? Apa yang bisa
  kamu simpulkan tentang umur kedua database itu?
- **Kriteria tuntas:** Kosong: `V1` sampai `V8` urut, lalu `R__`. Staging: hanya `V7` dan `V8`;
  `R__` tidak diulang karena checksum-nya sama dengan yang tercatat. Alasannya riwayat per
  database. Varian: tidak rusak. X sudah menjalankan view itu sebelum berkasnya berubah, lalu
  menjalankannya lagi. Y baru dimigrasi sesudah perubahan (atau tidak pernah start di antaranya).
  Definisi akhirnya sama.
- **Jawaban keliru yang lazim:** "Flyway membandingkan struktur tabel dengan skrip." Ia hanya
  membandingkan **riwayat** dan checksum. Yang membandingkan struktur adalah `validate` Hibernate,
  itu pun hanya untuk yang dipetakan entity.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa baris riwayat sesudah start pertama dengan satu `V`
  dan satu `R__`? Apa yang terjadi di start kedua? Kalau view diubah?
- **Perintah:** (di `~/labs/spring/4-05`, sesudah Persiapan di `index.md`)
  ```
  cat > src/main/resources/db/migration/V1__skema_awal.sql <<'EOF'
  CREATE TABLE customers (
    id        BIGSERIAL PRIMARY KEY,
    email     VARCHAR(128) NOT NULL UNIQUE,
    full_name VARCHAR(128) NOT NULL
  );
  EOF
  cat > src/main/resources/db/migration/R__view_pelanggan.sql <<'EOF'
  CREATE OR REPLACE VIEW v_pelanggan AS SELECT id, email FROM customers;
  EOF
  dbbaru fly_k1
  build && lari
  echo "--- start kedua"; lari
  riwayat
  ```
  Lalu ubah view-nya, start lagi:
  ```
  echo "CREATE OR REPLACE VIEW v_pelanggan AS SELECT id, email, full_name FROM customers;" > src/main/resources/db/migration/R__view_pelanggan.sql
  build && lari
  riwayat
  ```
- **Hasil diharapkan:** Start pertama (potongan):
  ```text
  Migrating schema "public" to version "1 - skema awal"
  Migrating schema "public" with repeatable migration "view pelanggan"
  Successfully applied 2 migrations to schema "public", now at version v1 (execution time ...)
  >> aplikasi start: OK
  --- start kedua
  Schema "public" is up to date. No migration necessary.
  >> aplikasi start: OK
  ```
  `riwayat` pertama berisi dua baris: versi `1` (rank 1) dan view dengan `version` kosong (rank 2),
  keduanya `success` `t`. Sesudah view diubah ada baris **ketiga** untuk view dengan checksum lain.
  Baris lama tidak diganti. Angka checksum `V1` kamu sama dengan temanmu kalau isinya sama persis.
- **Gerbang 2:** Kalau mentee heran kenapa tabel `flyway_schema_history` muncul padahal tidak ia
  buat: minta `pm -c '\dt'` dan jelaskan itu milik Flyway, ikut ter-backup bersama datanya.
