# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/db` (dari 3-01), database `idplab`, tabel `transactions`
berisi 2.000.000 baris. Ini Lab 3.3, 3.4, dan 3.5 di draf, digabung jadi satu
skenario: tiga laporan lambat, kamu memilih index dengan bukti. Fungsi `pl`
dari `index.md` dipakai di semua langkah.

## Hasil akhir
`~/labs/db/INDEX.md`: tabel keputusan per query (query, index yang dicoba, plan
sebelum dan sesudah, ukuran index, kesimpulan satu kalimat), hasil sapuan
rentang waktu, hasil uji skip scan, dan satu rekomendasi akhir. Bukti di
database: `transactions` tetap 2.000.000 baris, **hanya berisi primary key**
(semua index percobaan sudah dibuang), dan tabel `trx_w` sudah dihapus.

## Tiga query laporan
Batas waktu **tetap**, dari `max(created_at)` lewat `\gset` (seperti 3-03), bukan
`NOW()`. Tulis ketiganya sebagai `sql/l1.sql`, `sql/l2.sql`, `sql/l3.sql`, tiap
berkas berisi `SELECT ... \gset` lalu `EXPLAIN (ANALYZE, BUFFERS)`. Kalau kamu
sudah menulisnya di K3 dan K4, pakai itu. Kalau berkasnya hilang, tulis ulang dari tabel di bawah.

| Berkas | Laporan | Query inti |
|---|---|---|
| `l1.sql` | Ringkasan 1 jam terakhir (dashboard) | `count(*), sum(amount)` dengan `created_at >= batas`, batas = `max(created_at) - 1 jam` |
| `l2.sql` | Transaksi `PENDING` 7 hari terakhir | `count(*), sum(amount)` dengan `status = 'PENDING'` dan `created_at >= batas`, batas = `max - 7 hari` |
| `l3.sql` | Laporan 7 hari terakhir per metode bayar | `payment_method, count(*), sum(amount)` dengan `status = 'COMPLETED'` dan `created_at >= batas` (7 hari), `GROUP BY payment_method ORDER BY payment_method` |

## Langkah
1. **Titik awal.** Pastikan `transactions` hanya punya `transactions_pkey`
   (query di `index.md`), jalankan `VACUUM (ANALYZE) transactions`, dan tulis
   tiga berkas query. Buat `INDEX.md` dengan satu tabel yang kolomnya: Query,
   Index, Node scan, Waktu (ms), Buffers (hit+read), Ukuran index, Kesimpulan.
2. **Baseline.** Jalankan `l1`, `l2`, `l3` masing-masing dua kali tanpa index.
   Catat jalan kedua. Catat juga hitungan baris yang cocok untuk tiap query
   (itu angka deterministik, bandingkan dengan teman atau mentor).
3. **Lab 3.3: single B-tree.** Buat index di `created_at`. Jalankan ketiga
   query lagi dan catat. Lalu sapu rentang: untuk rentang 1 jam, 1 hari, 7 hari,
   14 hari, 30 hari, catat persen baris yang cocok, node scan, dan waktu. Tulis di
   `INDEX.md` kira-kira di persen berapa planner pindah ke `Seq Scan` di
   mesinmu, dan satu kalimat kenapa `l2` dan `l3` hampir tidak terbantu.
4. **Lab 3.4: composite dan leftmost prefix.** Buang index tadi. Uji tiga hal
   dan catat plan serta `Index Searches`:
   - Hanya `(status, created_at)` ada. Jalankan `l1` (filter hanya `created_at`).
   - Hanya `(user_id, created_at)` ada. Jalankan `l1` lagi.
   - Untuk `l2`: bandingkan `(status, created_at)` dengan `(created_at, status)`.
   Tulis kesimpulan: pada versi referensi, kapan index dengan kolom
   `created_at` bukan di depan masih dipakai, kapan tidak, dan kenapa?
5. **Lab 3.5: covering index.** Buat `(status, created_at) INCLUDE
   (payment_method, amount)`, jalankan `VACUUM (ANALYZE)`, dan jalankan `l3`.
   Catat node, `Heap Fetches`, waktu, dan ukuran. Ulangi dengan
   `(created_at, status) INCLUDE (payment_method, amount)` (urutan di slide).
   Bandingkan, dan tulis hasil ukurmu apa pun hasilnya. Lalu jalankan `l1` dan
   `l2` di atas index covering terbaik. Catat nodenya.
6. **Satu atau tiga index?** Hitung berapa index terpisah yang kamu butuhkan
   kalau tiap laporan punya index sendiri, lawan satu covering index. Ukur
   biaya tulis: buat `trx_w` (`CREATE TABLE trx_w (LIKE transactions INCLUDING
   DEFAULTS)`), pasang index yang dibandingkan, lalu catat waktu
   `INSERT INTO trx_w SELECT * FROM transactions WHERE id <= 300000` (kosongkan
   `trx_w` dengan `TRUNCATE` tiap ulang, dan ulangi dua kali). Catat total
   ukuran index tiap pilihan.
7. **Rekomendasi.** Tulis di `INDEX.md` index apa yang kamu rekomendasikan untuk
   tiga laporan ini, satu kalimat alasannya, dan satu kondisi yang akan membuatmu
   mengubah keputusan (mis. laporan baru, atau tulis yang jauh lebih sering).
8. **Bersih.** Buang semua index percobaan dan `trx_w`. Jalankan bagian "bukti
   di database" di `review.md`. `transactions` harus kembali hanya berisi
   primary key, karena modul 3-05 mulai dari kondisi itu.

## Petunjuk khusus modul
- Langkah 2 macet: "Jalankan dua kali. Kenapa jalan pertama kadang lebih
  lambat, dan mana yang kamu catat?" (cache dingin, 3-03 K4)
- Langkah 3, `l1` malah tidak lebih cepat: "Berapa persen baris yang cocok,
  dan node apa yang dipilih? Cek `EXPLAIN` tanpa `ANALYZE` kalau ragu."
- Langkah 3, titik pindah tidak ketemu: "Tambah rentang di antara 7 dan 30 hari,
  dan jalankan tiap rentang dua kali."
- Langkah 4, `l1` memakai `(status, created_at)`: "Bukan salah catatan. Baca
  `Index Searches`. Angka berapa, dan apa hubungannya dengan jumlah nilai
  `status`?" Dengan `(user_id, ...)`: "Berapa nilai `user_id` berbeda?"
- Langkah 4, hasil `l2` hampir sama untuk dua urutan: "Berapa baris yang
  dibaca index di tiap urutan sebelum menyaring? Lihat `Heap Blocks` dan
  `Execution Time`."
- Langkah 5, `Heap Fetches` tidak nol: "Apakah `VACUUM` sudah jalan setelah
  index dibuat, dan ada `UPDATE` sesudahnya?"
- Langkah 5, dua urutan terlihat sama: "Bandingkan ukuran index dan `Execution
  Time` pada jalan kedua. Mana yang lebih kecil, mana yang lebih cepat?"
- Langkah 6 macet: "Ukur bukan menebak. Apa yang berubah dari 0 ke 1 ke 3
  index pada waktu `INSERT`?"
- Langkah 7 macet: "Bayangkan seorang teman menambah satu laporan baru
  besok. Index apa yang kamu harap sudah ada?"
