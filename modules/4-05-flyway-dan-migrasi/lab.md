# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/4-05` (dari Persiapan di `index.md`). Fungsi `pm`, `dbbaru`, `salin`, `build`,
`lari`, `riwayat` harus terdefinisi. Database utama: `idptoko`. Anggap ia **produksi**.

## Hasil akhir
Skema `customers`, `orders`, `order_items` dibangun seluruhnya oleh migrasi `V1` sampai `V5`, dua
insiden ditangani di salinan lebih dulu, dan `MIGRASI.md` yang menceritakannya.

## Langkah
1. **Mulai bersih.** Kosongkan folder migrasi, pasang entity tambahan, buat database.
  ```
  mkdir -p src/main/resources/db/migration && rm -f src/main/resources/db/migration/*
  cp $REPO/modules/4-05-flyway-dan-migrasi/aset/entitas/Order*.java src/main/java/lab/idp/toko/
  cp $REPO/modules/4-05-flyway-dan-migrasi/aset/data.sql .
  echo "spring.flyway.postgresql.transactional-lock=false" >> src/main/resources/application.properties
  dbbaru idptoko
  ```
2. **`V1__skema_awal.sql`** (tulis sendiri): tiga tabel yang lolos `validate` terhadap ketiga
   entity. Aturan dari 3-02: `id BIGSERIAL`, `email` dan `order_no` unik, `status` `CHECK` hanya
   `PENDING`/`PAID`, uang `NUMERIC`, `quantity > 0`, FK lengkap, waktu `TIMESTAMPTZ`. Jalankan
   `build && lari`, lalu isi data: `pm < data.sql`. Tulis V2 dan V3 **sesudah** data terisi:
   kalau datanya belum ada, backfill V3 mengubah 0 baris.
3. **`V2__tambah_telepon.sql`**: kolom `customers.phone_number` `VARCHAR(20)`, aditif. Petakan juga
   di `Customer` (`phoneNumber`).
4. **`V3__index_dan_backfill.sql`**: index untuk kedua kolom FK, dan isi `total_amount` yang masih
   `0` dari jumlah `quantity * unit_price` itemnya. Harus **idempoten**. Jalankan dan cek `riwayat`.
5. **Insiden A, di salinan.** `salin idptoko idptoko_a`. Simpan `cp -r src/main/resources/db db.git`
   (anggap itu isi git). "Rekan" menambah komentar di `V2`:
  ```
  echo "-- kolom telepon pelanggan" >> src/main/resources/db/migration/V2__tambah_telepon.sql
  build && lari
  ```
   Diagnosis dari pesan dan `riwayat`, lalu pulihkan **tanpa** `repair`, `clean`, atau mengubah
   tabel riwayat. Ternyata rekan memang butuh sesuatu: tulis `V4__komentar_telepon.sql`
   (`COMMENT ON COLUMN ...`). Start di `idptoko_a` harus lolos.
6. **Insiden B, di salinan.** `salin idptoko idptoko_b`, lalu buat data yang akan mengganggu:
  ```
  pm -c "INSERT INTO customers (email, full_name) VALUES ('Pelanggan1@mail.test', 'Kembar')"
  ```
   Tulis `V5__email_unik_tanpa_kapital.sql`: **satu** `CREATE UNIQUE INDEX CONCURRENTLY
   idx_customers_email_lower ON customers (lower(email))`, dengan berkas `.conf`. Jalankan
   `build && lari`. Lihat apa yang tertinggal (`riwayat`, `pg_index`), bereskan datanya (ubah
   email pelanggan "Kembar" menjadi `kembar@mail.test`), bersihkan, `repair`, ulangi sampai lolos.
7. **Naik ke produksi.** `export DB_NAME=idptoko`, lalu `build && lari` dan `riwayat`.
8. **`MIGRASI.md`** (kata sendiri): tabel versi (nomor, isi, aman untuk kode lama atau tidak,
   kenapa); untuk tiap insiden judul `## Insiden A` / `## Insiden B` berisi **gejala**,
   **penyebab**, **tindakan**, **pencegahan**; lalu `## Aturan tim`, 3 sampai 5 butir (termasuk
   kapan `repair` boleh).

## Petunjuk khusus modul
- `validate` gagal di langkah 2: "Baca nama tabel dan kolom di pesan. Apa nama kolom yang
  diturunkan dari `totalAmount`? Tipe apa yang dipetakan `int`?"
- Backfill mengubah 0 baris: "Berapa order saat `V3` jalan? Apakah `data.sql` sudah masuk?"
- Insiden A, masih mismatch: "Berkas mana yang dibaca aplikasi, yang di `src` atau `target`?
  Bandingkan `diff` dengan salinan `db.git`."
- Insiden B, `already exists`: "Index yang gagal hilang atau masih ada? Cek `pg_index`."
- Insiden B, `repair` lalu masih gagal: "Apa yang diubah `repair`, riwayat atau datanya?"
