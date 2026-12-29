# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja
`~/labs/track9/9-01/`, data dari "Persiapan lab" di `index.md`. Latihan `lat_*`
sudah dihapus.

## Hasil akhir
Lima pola akses terpetakan ke jenis store (`POLA-AKSES.md`), dua di antaranya
dibuktikan di PostgreSQL (tabel vs `jsonb`, `sql/dokumen.sql`, `sql/bukti.sql`,
`HASIL.md`), dan satu ADR (`docs/adr/0001-penyimpanan-pesanan.md`).

## Lima pola akses aplikasi transaksi
| Id | Pola akses |
|---|---|
| A1 | Bayar pesanan: status pesanan, stok, dan catatan pembayaran berubah bersama atau tidak sama sekali. |
| A2 | Setiap request memeriksa sesi login dari token. Sesi hilang sendiri setelah 30 menit. |
| A3 | Layar detail menampilkan struk lengkap, persis seperti saat dibeli. Sering dibaca, tidak pernah diubah. |
| A4 | Finance meminta omzet per produk, lalu minggu depan pertanyaan lain yang belum diketahui. |
| A5 | Pembeli mengetik nama produk, sering salah ketik, dan ingin hasil terurut menurut relevansi. |

## Langkah
1. **Petakan (`POLA-AKSES.md`).** Satu tabel, satu baris per pola, baris diawali
   `| A1 |` sampai `| A5 |`, dengan kolom: id, jenis store (tulis `relasional`,
   `key-value`, `dokumen`, `wide-column`, atau `search`), alasan dari pola
   aksesnya, kebutuhan konsistensi, dan kebutuhan join. Di bawah tabel, tulis
   store mana yang benar-benar perlu dipasang hari ini dan mengapa.
2. **Bangun dokumen (`sql/dokumen.sql`).** Satu transaksi yang membuat
   `pesanan_doc (id bigint primary key, kode text unique, doc jsonb not null)`
   dan mengisinya dari tabel. Bentuk `doc`: `kode`, `status`, `dibuat_pada`,
   `pelanggan` (`id`, `nama`), `toko` (`id`, `nama`), `items` (larik berisi
   `produk_id`, `nama`, `jumlah`, `harga_satuan`), `total`. Jalankan dengan
   `pm -f /sql/dokumen.sql`.
3. **Buktikan dua pola (`sql/bukti.sql`, hanya membaca).**
   - A3: tampilkan struk `PSN-012347` dari tabel (dengan join) dan dari dokumen.
   - A4: lima produk beromzet tertinggi dari pesanan `PAID`, dari tabel dan dari
     dokumen (`jsonb_array_elements`). Kedua hasil harus sama.
   - Beri `EXPLAIN (ANALYZE, BUFFERS)` pada keempat query.
4. **Hitung dampak perubahan.** Berapa baris yang harus diubah bila produk `8`
   berganti nama, di tabel dan di dokumen? Jawab dengan `SELECT count(*)`,
   jangan mengubah data. Putuskan: nama di struk itu snapshot atau harus ikut
   berubah?
5. **`HASIL.md`.** Salin angka `Buffers` dan `Execution Time` keempat query,
   jumlah baris terdampak, dan 3 sampai 5 kalimat: kapan dokumen menang, kapan
   tabel menang, dan apa yang tidak dibuktikan percobaan ini.
6. **ADR (`docs/adr/0001-penyimpanan-pesanan.md`).** Putuskan penyimpanan
   pesanan dan struk. Bagian `##`: Status, Konteks, Keputusan, Alternatif,
   Konsekuensi, Kapan ditinjau ulang. Konteks memuat angka dari `HASIL.md`.

## Petunjuk khusus modul
- Langkah 1 macet: "Untuk tiap pola, apa kunci pencariannya, apa yang harus
  berubah bersama, dan apakah data boleh hilang?"
- Langkah 2 macet: "`jsonb_build_object` membuat satu objek, `jsonb_agg`
  mengumpulkan baris item menjadi larik. Gunakan subquery per pesanan."
- Langkah 3, angka omzet beda: "Apakah status disaring di kedua query? Apakah
  `->>` sudah diubah ke angka sebelum dikalikan?"
- Langkah 4 macet: "Operator `@>` memeriksa apakah dokumen memuat potongan
  tertentu."
