# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja
`~/labs/track9/9-01/`, data dari "Persiapan lab" di `index.md`. Latihan `lat_*`
sudah dihapus.

## Ceritanya
Sebuah toko daring ingin menata penyimpanan datanya. Anda diminta menuliskan lima
cara aplikasi memakai data, mencoba dua di antaranya, lalu mencatat keputusan.
Kerjakan satu langkah, periksa hasilnya, baru lanjut.

Kata yang dipakai di bawah: **request** adalah satu permintaan dari aplikasi
pengguna; **sesi login** adalah catatan bahwa seseorang sudah masuk; **token**
adalah kode acak penanda sesi; **stok** adalah sisa barang; **omzet** adalah total
nilai penjualan; `PAID` berarti sudah dibayar. Berkas berakhiran `.md` adalah teks
biasa, berakhiran `.sql` berisi perintah database. Buat dengan editor teks; buat
dulu foldernya dengan `mkdir -p sql docs/adr`.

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

### 1. Petakan (`POLA-AKSES.md`)
- Buat satu tabel Markdown (kolom dipisah tanda `|`), satu baris per pola. Tiap
  baris diawali `| A1 |` sampai `| A5 |`.
- Kolom: id, jenis store (tulis `relasional`, `key-value`, `dokumen`,
  `wide-column`, atau `search`; **store** berarti tempat menyimpan), alasan,
  apa yang harus selalu benar (konsistensi), dan perlu join atau tidak.
- Di bawah tabel, tulis store mana yang benar-benar perlu dipasang hari ini.

### 2. Bangun dokumen (`sql/dokumen.sql`)
- Buat tabel `pesanan_doc` dengan kolom `id bigint primary key`,
  `kode text unique`, dan `doc jsonb not null`.
- Isi satu baris per pesanan dari tabel yang sudah ada. Isi `doc`: `kode`,
  `status`, `dibuat_pada`, `pelanggan` (`id`, `nama`), `toko` (`id`, `nama`),
  `items` (daftar berisi `produk_id`, `nama`, `jumlah`, `harga_satuan`), `total`.
- Apit semuanya dengan `BEGIN;` dan `COMMIT;` agar jadi utuh atau batal semua.
- Jalankan: `pm -f /sql/dokumen.sql`.

### 3. Buktikan dua pola (`sql/bukti.sql`, hanya membaca)
- A3: tampilkan struk `PSN-012347` dari tabel (dengan join), lalu dari dokumen.
- A4: lima produk beromzet tertinggi dari pesanan `PAID`, dari tabel lalu dari
  dokumen (`jsonb_array_elements` memecah daftar menjadi baris). Hasil harus sama.
- Tulis `EXPLAIN (ANALYZE, BUFFERS)` di depan keempat query. `ANALYZE` menjalankan
  query dan mengukur waktunya (`Execution Time`). `Buffers` menunjukkan berapa
  halaman data, yaitu potongan berkas database, yang dibaca.
- Jalankan: `pm -f /sql/bukti.sql`.

### 4. Hitung dampak perubahan
- Bila produk `8` berganti nama, berapa baris yang harus diubah di tabel, dan
  berapa di dokumen? Jawab dengan `SELECT count(*)`, jangan mengubah data.
- Putuskan: nama di struk harus tetap seperti saat dibeli, atau ikut berubah?

### 5. Catat (`HASIL.md`)
- Salin `Buffers` dan `Execution Time` keempat query serta jumlah baris terdampak.
- Tulis 3 sampai 5 kalimat: kapan dokumen lebih baik, kapan tabel lebih baik, dan
  apa yang tidak dibuktikan percobaan ini.

### 6. ADR (`docs/adr/0001-penyimpanan-pesanan.md`)
- Putuskan cara menyimpan pesanan dan struk.
- Judul bagian diawali `## `: Status, Konteks, Keputusan, Alternatif,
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
