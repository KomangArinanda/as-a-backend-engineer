# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/db` (laptop atau VPS). Folder ini dipakai ulang oleh modul 3-03
sampai 3-07, jadi akhirnya harus berisi database yang hidup dan terisi.
Latihan konsep di `~/labs/db-latihan` selesai: matikan dulu supaya port dan
volume tidak bentrok: `cd ~/labs/db-latihan && docker compose down -v`.

## Hasil akhir
Database PostgreSQL yang jalan lewat Compose di `~/labs/db`, berisi tabel
`transactions` dengan 2.000.000 baris, plus `HASIL.md` berisi tangkapan hasil
query. Semua konfigurasi ada di berkas, bukan diketik ulang tiap kali.

## Langkah
1. **Folder dan rahasia:** buat `~/labs/db/sql`. Tulis `.env.example` (kunci:
   `PG_TAG`, `POSTGRES_PASSWORD`, `DB_PORT`, tanpa nilai rahasia), `.gitignore`
   yang berisi `.env`, lalu salin `.env.example` menjadi `.env` dan isi.
2. **compose.yaml, tulis sendiri.** Satu service `db` dengan: image dari
   `PG_TAG`, user `idp`, database `idplab`, password dari `.env` (wajib, Compose
   berhenti kalau kosong), port hanya di `127.0.0.1` (bawaan 55432), named volume
   `dbdata` untuk data, folder `./sql` terpasang read-only di `/sql`, dan
   healthcheck `pg_isready`. Periksa dengan `docker compose config -q`.
3. **Jalankan:** `docker compose up -d --wait`, lalu `docker compose ps`. Status
   harus `healthy`.
4. **schema.sql:** tabel `transactions` dengan kolom `id` (BIGSERIAL, primary
   key), `trx_code` VARCHAR(32), `user_id` BIGINT, `merchant_id` BIGINT,
   `payment_method` VARCHAR(30), `amount` NUMERIC(15,2), `status` VARCHAR(20),
   `created_at` TIMESTAMPTZ. Semua NOT NULL. Tanpa index lain selain primary
   key. Jalankan lewat `psql -f /sql/schema.sql`, lalu cek dengan `\d transactions`.
5. **seed.sql, tulis sendiri:** 2.000.000 baris dengan aturan ini.

   | Kolom | Aturan |
   |---|---|
   | `trx_code` | `TRX` + `id` dengan padding 10 digit (`TRX0000000001`) |
   | `user_id` | seragam 1 sampai 50.000 |
   | `merchant_id` | seragam 1 sampai 500 |
   | `payment_method` | QRIS 35%, VA_BCA 25%, EWALLET 20%, CARD 15%, VA_MANDIRI 5% |
   | `status` | COMPLETED 85%, PENDING 8%, FAILED 5%, REFUNDED 2% |
   | `amount` | acak 1.000 sampai 5.000.000, dua desimal |
   | `created_at` | acak dalam 90 hari terakhir dari `now()` |

   Syarat: hasil sama tiap dijalankan (deterministik; `created_at` mengikuti `now()`, jadi bandingkan hitungan, bukan timestamp), menjalankannya dua kali
   tetap 2.000.000 baris (idempoten), berhenti di error pertama, dan menutup
   dengan `ANALYZE`. Uji dulu dengan 1.000 baris sebelum 2.000.000.
6. **Verifikasi (tulis hasilnya):** jumlah baris; hitungan per `status` dan per
   `payment_method` (persentasenya harus mendekati tabel di atas, selisih di bawah
   0,5 poin); `user_id` min dan max; ukuran tabel (`pg_size_pretty`). Jalankan
   seed sekali lagi dan buktikan jumlah baris tetap 2.000.000.
7. **Umur data:** `docker compose down`, `up -d --wait`, hitung baris (harus
   masih 2.000.000). Lalu `down -v`, `up -d --wait`, hitung lagi (tabel
   hilang). Pulihkan dengan `schema.sql` dan `seed.sql`. Akhirnya database harus
   terisi kembali.
8. **HASIL.md (5 sampai 8 baris, kata sendiri):** jumlah baris; hitungan per
   status; ukuran tabel; apa yang selamat saat `down` dan apa yang hilang saat
   `down -v`, dengan alasannya; dan satu kalimat: kenapa seed kamu aman
   dijalankan dua kali.

## Petunjuk khusus modul
- Langkah 2 macet: "Tulis dulu daftar yang database butuhkan untuk hidup: apa
  yang dijalankan, bagaimana masuk, di mana data disimpan, bagaimana tahu sudah
  siap. Setiap butir jadi satu kunci di service."
- Langkah 2, hasil `config` error soal variabel: "Baca pesannya. Nama variabel
  mana yang kosong, dan di berkas mana ia seharusnya diisi?"
- Langkah 3, `healthy` tidak muncul: "`docker compose logs db`. Baris terakhir
  bilang apa? Lalu cek tag image dan jalur volume."
- Langkah 5 macet: "Satu angka acak per atribut, dihitung sekali per baris.
  Di mana kamu menaruh angka itu supaya `CASE` bisa memakainya berkali-kali?"
- Langkah 5, persentase salah: "Berapa kali `random()` dipanggil di `CASE`
  `payment_method` kamu?"
- Langkah 5, jumlah jadi 4 juta: "Apa yang harus terjadi pada isi tabel sebelum
  INSERT dimulai, dan di dalam apa supaya aman?"
- Langkah 7, data tidak kembali: "Apa bedanya `down` dan `down -v` untuk volume?"
