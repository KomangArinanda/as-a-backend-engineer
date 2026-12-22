# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/db` (dari 3-01), database `idplab`, tabel `transactions` berisi
2.000.000 baris dan **hanya primary key** (kondisi akhir 3-04). Ini Lab 3.12,
3.13, 3.14, dan 3.15 di draf, digabung jadi empat skenario kecil. Fungsi `pl`
dan `ex` dari `index.md` dipakai di semua langkah.

## Hasil akhir
`~/labs/db/INDEX2.md`: satu tabel dengan kolom **Skenario, Solusi, Bukti plan,
Ukuran, Trade-off** (satu baris per temuan), hasil benchmark tulis, dan satu
baris `Rekomendasi:`. Bukti di database: `transactions` tetap 2.000.000 baris dan
**hanya berisi primary key**, tanpa index tidak valid, tanpa tabel bantu
(`trx_w`, `trx_copy`, `merchants`), dan tanpa foreign key yang kamu pasang.
Modul 3-06 dan 3-07 mulai dari kondisi itu.

## Empat skenario
| # | Cerita | Yang kamu buktikan |
|---|---|---|
| A (3.12) | Tiga query lambat padahal index sudah ada | Predikat ditulis ulang jadi sargable, bukan index tambahan |
| B (3.13) | Job mengambil 100 `PENDING` tertua | Partial index: ukuran, plan, dan syarat "terbukti" |
| C (3.14) | Halaman "riwayat transaksi" dan join merchant | Index filter+sort, OFFSET vs keyset, index sisi join |
| D (3.15) | Tim ingin lima index sekaligus | Biaya tulis terukur, index mana yang dibuang |

Tulis query skenario A sebagai berkas di `sql/` (tiap berkas: `\gset` bila
perlu, lalu `EXPLAIN (ANALYZE)`), supaya mudah diulang.

## Langkah
1. **Titik awal.** Periksa `transactions` hanya punya `transactions_pkey` (query di
   `index.md`) dan jalankan `VACUUM (ANALYZE) transactions`. Buat `INDEX2.md` dengan
   kepala tabel di atas. Pasang tiga index "warisan tim": `idx_created
   (created_at)`, `idx_user (user_id)`, `idx_code (trx_code)`.
2. **Skenario A.** Tiga query dari tim, semuanya lambat:
   - A1 laporan harian: `SELECT count(*) FROM transactions WHERE date(created_at) = <kemarin>`
     (hari `max(created_at)` dikurangi satu, lewat `\gset`).
   - A2 pencarian CS: `... WHERE lower(trx_code) = 'trx0000012345'`.
   - A3 riwayat user dari aplikasi yang mengirim angka sebagai desimal:
     `... WHERE user_id = 12345.0`.

   Untuk tiap query: jalankan, catat node scan dan waktu, jelaskan **kenapa index
   tidak dipakai**, tulis ulang, jalankan lagi, dan buktikan **hitungan baris
   sama** sebelum dan sesudah (`count(*)`). Untuk A2, bandingkan dua cara:
   menulis ulang dan expression index. Pilih satu dan tulis alasannya.
   Catat ukuran index yang kamu pakai. Buang index warisan di akhir skenario
   kecuali yang kamu butuhkan di skenario berikut.
3. **Skenario B.** Job: `SELECT id, trx_code, created_at FROM transactions WHERE
   status = 'PENDING' ORDER BY created_at LIMIT 100`. Catat plan tanpa index.
   Lalu buat index penuh `(status, created_at)` dan partial index untuk
   `PENDING`. Catat plan, waktu, dan **ukuran** keduanya, lalu pilih satu.
   Uji tiga bentuk query dan tulis mana yang masih memakai partial index:
   `status IN ('PENDING', 'FAILED')`, `status <> 'COMPLETED'`, dan
   `PREPARE` dengan `plan_cache_mode = force_generic_plan`. Tulis satu kalimat
   tentang apa artinya untuk kode aplikasi.
4. **Skenario C.** Halaman riwayat transaksi:
   - C1: `WHERE user_id = 12345 ORDER BY created_at DESC, id DESC LIMIT 20`.
     Rancang index yang menghilangkan `Sort`, buktikan lewat plan dan `Buffers`.
     Ulangi untuk `merchant_id = 77` (4.027 baris). Tulis kenapa selisihnya
     lebih terasa di merchant daripada di user.
   - C2: feed global `ORDER BY created_at DESC, id DESC`. Rancang index, ukur
     halaman 1, 100, dan 5000 dengan `OFFSET` (20 baris per halaman), lalu ukur
     halaman 5000 dengan keyset. Buktikan halaman keyset **sama** dengan halaman
     OFFSET (bandingkan `id`). Tulis apa yang tidak lagi bisa dilakukan pengguna.
   - C3: buat `merchants` (500 baris, primary key `id`). Laporan "transaksi
     merchant dengan nama 'Merchant 77'" lewat `JOIN`. Ukur tanpa dan dengan
     index `merchant_id`. Lalu laporan "total per wilayah semua merchant":
     apakah index itu dipakai? Buang `merchants` di akhir.
5. **Skenario D.** Buat `trx_w` (`CREATE TABLE trx_w (LIKE transactions INCLUDING
   DEFAULTS) WITH (fillfactor = 70)`). Ukur `INSERT INTO trx_w SELECT * FROM
   transactions WHERE id <= 300000` dengan 0, 1, 3, dan 5 index (dua kali tiap
   konfigurasi). Pilih lima index dari skenario A sampai C yang masuk akal.
   Lalu ukur `UPDATE` 100.000 baris: satu kolom tidak terindeks dan satu kolom
   terindeks, catat `n_tup_hot_upd`. Terakhir, jalankan lima query nyata dan
   baca `pg_stat_user_indexes`: satu index mana yang kamu buang, dan bukti apa
   yang masih kamu butuhkan di produksi sebelum yakin?
6. **Rekomendasi.** Tulis di `INDEX2.md` satu baris `Rekomendasi:` berisi set
   index minimal untuk keempat skenario, dengan alasan, harga (ukuran, tulis),
   dan satu kondisi yang akan mengubah keputusanmu.
7. **Bersih.** Buang semua index percobaan, `trx_w`, `trx_copy`, `merchants`, dan
   constraint apa pun yang kamu pasang. Jalankan bagian "bukti di database"
   di `review.md`. `transactions` harus kembali hanya berisi primary key.

## Petunjuk khusus modul
- Langkah 2, index tidak dipakai: "Cari `Filter:` di plan. Apa yang disimpan
  index di `created_at`, dan apa yang dibandingkan query kamu?"
- Langkah 2, A3: "Bandingkan tipe `user_id` dengan tipe `12345.0`. Plan menulis
  cast di sisi mana?"
- Langkah 2, A2 macet: "Data di `trx_code` sudah huruf besar semua. Bisakah
  nilai pencarian yang diubah, bukan kolomnya?"
- Langkah 3, ukuran dua index sama: "Cek `WHERE` pada `CREATE INDEX` kamu. Berapa
  persen baris yang masuk?"
- Langkah 3, `IN` tidak memakai partial: "Apa yang planner harus buktikan
  tentang `status`? Apakah `IN ('PENDING','FAILED')` mengimplikasikannya?"
- Langkah 4, C1 masih ada `Sort`: "Urutan kolom index kamu. Equality dulu, lalu
  apa? Apakah arah `DESC` dan tie-breaker `id` ada?"
- Langkah 4, C2 keyset salah halaman: "Dari baris mana kunci keyset diambil,
  dan apakah kondisi memakai pasangan `(created_at, id)`?"
- Langkah 4, C3, index `merchant_id` tidak dipakai: "Berapa persen
  `transactions` yang disentuh laporan itu? Hash Join atau Nested Loop?"
- Langkah 5, `n_tup_hot_upd` nol: "Apakah kolom yang kamu ubah ada di sebuah
  index (termasuk `INCLUDE`)? Apakah nilainya benar-benar berubah?"
- Langkah 5, waktu tulis tidak naik: "Apakah index benar-benar ada sebelum
  `INSERT`, dan kamu `TRUNCATE` tabel tiap ulang?"
- Langkah 6 macet: "Mana dua index yang melayani query yang sama? Apa harga
  kalau kamu menjaga keduanya?"
