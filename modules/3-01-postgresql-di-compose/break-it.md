# Break-it

Hanya di lab (`~/labs/db`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil dan
tabel `transactions` berisi 2.000.000 baris. Jangan beri tahu mentee isi
sabotase sebelum dia mencoba mendiagnosis.

## Skenario 1: Password sudah diganti, tapi login tetap ditolak
- **Prasyarat:** tugas mandiri lolos review hasil, database `healthy`.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  sed -i.bak 's/^POSTGRES_PASSWORD=.*/POSTGRES_PASSWORD=sandi-baru-123/' .env
  docker compose down
  docker compose up -d --wait
  docker compose exec db sh -c 'PGPASSWORD="$POSTGRES_PASSWORD" psql -h db -U idp -d idplab -c "SELECT 1"'
  ```
  Beri tahu mentee: "Kami rotasi password kemarin. `.env` sudah diganti,
  container sudah di-restart, tapi koneksi dari aplikasi ditolak. Padahal
  sudah diganti."
- **Gejala:** `psql: error: ... FATAL:  password authentication failed for user
  "idp"`. Kebingungannya: `docker compose exec db psql -U idp -d idplab -c
  "SELECT 1"` (tanpa `-h`) tetap berhasil. `docker compose logs db | grep FATAL`
  mencatat penolakannya.
- **Petunjuk 1 (penuntun):** Container sudah dibuat ulang dan variabel
  lingkungannya baru. Kapan image PostgreSQL membaca `POSTGRES_PASSWORD`?
- **Petunjuk 2 (arah):** Volume `dbdata` masih ada. Di mana password lama
  tersimpan sekarang?
- **Akar masalah:** `POSTGRES_PASSWORD` hanya dipakai saat folder data masih
  kosong (inisialisasi pertama). Volume sudah berisi data, jadi variabel itu
  diabaikan dan password lama tetap tersimpan di dalam database. `.env` dan
  database sekarang tidak sama.
- **Perbaikan benar:** Ganti password di dalam database, lalu pastikan `.env`
  sama, dan uji lewat jaringan:
  ```
  docker compose exec db psql -U idp -d idplab -c "ALTER USER idp PASSWORD 'sandi-baru-123'"
  docker compose exec db sh -c 'PGPASSWORD="$POSTGRES_PASSWORD" psql -h db -U idp -d idplab -c "SELECT count(*) FROM transactions"'
  ```
  Data tetap 2.000.000 baris. Jangan memperbaikinya dengan `down -v`: itu
  menghapus semua data demi satu password. Jangan membuka akses tanpa password
  atau mengembalikan `.env` ke sandi lama tanpa tahu kenapa gagal. (Untuk
  password sungguhan, pakai `\password idp` di sesi interaktif supaya tidak
  masuk riwayat shell.)
- **Pemulihan lab:** `rm -f .env.bak` (`.env` sekarang berisi sandi baru dan
  database sudah cocok, tidak ada yang perlu dikembalikan).
- **Pertanyaan pencegahan:** "Bagaimana kamu menguji password dengan benar
  setelah rotasi?" (Lewat jaringan, `-h db`, bukan socket lokal. Dan siapa
  yang menyimpan sandi baru selain `.env`: aplikasi, CI?)

## Skenario 2: Laporan pendapatan tiba-tiba dua kali lipat
- **Prasyarat:** skenario 1 sudah dipulihkan, tabel berisi 2.000.000 baris.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  grep -v '^TRUNCATE' sql/seed.sql > sql/seed-lama.sql
  docker compose exec db psql -U idp -d idplab -f /sql/seed-lama.sql
  docker compose exec db psql -U idp -d idplab -c "SELECT count(*) AS baris, sum(amount) AS total FROM transactions"
  ```
  Beri tahu mentee: "Rekan menjalankan skrip seed lama 'sekadar memastikan'.
  Besok pagi laporan pendapatan dua kali lipat. Cari penyebabnya dan perbaiki."
- **Gejala:** `INSERT 0 2000000`, lalu `4000000` baris dan total sekitar dua
  kali lipat dari sebelumnya (untuk `seed.sql` K4: `9999057279942.96`). Tidak ada
  error. `SELECT count(*) FROM (SELECT trx_code FROM transactions GROUP BY
  trx_code HAVING count(*) > 1) d` memberi `2000000` kode ganda, dan `max(id)`
  `4000000`.
- **Petunjuk 1 (penuntun):** Bandingkan isi `seed.sql` dan `seed-lama.sql`.
  Baris mana yang hilang?
- **Petunjuk 2 (arah):** Apa yang menjamin tabel kosong sebelum INSERT mulai?
- **Akar masalah:** Skrip seed tidak idempoten: INSERT menambah baris di atas
  yang sudah ada, jadi setiap `trx_code` muncul dua kali.
- **Perbaikan benar:** Buat seed idempoten: tambahkan `TRUNCATE transactions
  RESTART IDENTITY;` tepat setelah `BEGIN;` di `seed-lama.sql` (satu transaksi
  dengan INSERT), jalankan, dan hasilnya 2.000.000 baris. Jalankan sekali lagi:
  tetap 2.000.000. Jangan `DELETE FROM transactions WHERE id > 2000000` secara
  manual: itu menambal sekali, urutan id sudah lompat, dan besok bisa terjadi
  lagi.
- **Pemulihan lab:** `rm -f sql/seed-lama.sql`, lalu jalankan `seed.sql` supaya
  tabel kembali ke keadaan K4 (`docker compose exec db psql -U idp -d idplab -f
  /sql/seed.sql`).
- **Pertanyaan pencegahan:** "Kenapa seed harus idempoten, dan skrip apa lagi
  di tim yang butuh sifat yang sama?" (Skrip yang sering diulang: migrasi,
  deploy, pemulihan data.)
