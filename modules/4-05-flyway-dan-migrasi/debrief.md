# Debrief

## Jelaskan balik
1. Apa yang dicatat `flyway_schema_history`, dan apa yang **tidak** ia ketahui tentang skemamu?
2. Kenapa skrip yang sudah jalan tidak diubah? Apa yang `repair` lakukan dan tidak lakukan?
3. Apa arti expand/contract untuk dua versi aplikasi yang hidup bersamaan?
4. Kenapa `ddl-auto=update`, `baseline-on-migrate`, dan `clean` berbahaya, masing-masing satu kalimat?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "`customers` berisi 3 juta baris dan dipakai terus. Alamat sekarang ada di kolom
  `address_line` dan `city`. Produk minta satu pelanggan bisa punya banyak alamat, tepat satu yang
  utama, di tabel baru `customer_addresses`. Deploy bergulir, dan aplikasi harus bisa di-rollback
  satu rilis. Rekan mengusulkan satu migrasi: buat tabel, salin semua alamat, buat index unik
  dengan `CONCURRENTLY`, hapus dua kolom lama." Jelaskan apa yang salah, rancang urutan rilisnya,
  dan sebutkan yang kamu pantau dan lakukan kalau ada langkah yang gagal.
- **Kriteria tuntas:** (1) Masalah: menghapus kolom mematahkan kode lama dan rollback; salin
  jutaan baris dalam migrasi memperlama start dan menahan transaksi panjang; `CONCURRENTLY` tidak
  bisa dicampur statement lain. (2) Urutan: buat tabel **beserta** index unik parsial
  (`WHERE is_primary`) selagi tabel kosong, jadi index biasa cukup; kode menulis ke dua tempat,
  termasuk saat alamat diubah; backfill di luar Flyway per potongan, idempoten, tidak menimpa data
  yang lebih baru; cocokkan data; pindahkan pembacaan; berhenti menulis kolom lama (lepas
  `NOT NULL` dulu kalau ada); hapus di rilis belakangan. (3) Pantau jumlah pelanggan yang belum
  atau tidak cocok, lock, umur transaksi, keterlambatan replika (kalau ada). (4) Gagal: hentikan backfill,
  roll forward; rollback aplikasi aman selama kolom lama masih ditulis. TODO(mentor): bobot tiap
  poin dan batas "cukup".
