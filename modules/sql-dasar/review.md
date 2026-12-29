# Review hasil

Dijalankan dari `~/labs/db/sql-dasar` sesudah tugas mandiri. Semua perintah **hanya membaca**: sesi dibuka
dalam mode read-only, sehingga perintah yang mengubah data akan ditolak database.

```
docker compose exec -e PGOPTIONS='-c default_transaction_read_only=on' db psql -U idp -d idplab
```

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Mode aman | `SHOW default_transaction_read_only;` | `on` |
| Nomor 3 | `SELECT nama, jurusan, angkatan FROM mahasiswa WHERE nama = 'Fajar Nugroho';` | tepat 1 baris: Informatika, 2026 |
| Nomor 4 | `SELECT nama, stok FROM produk WHERE nama = 'Buku Catatan';` | `80` |
| Nomor 4, tidak meluas | `SELECT sum(stok) FROM produk;` | `513` |
| Nomor 5 | `SELECT count(*) FROM produk;` | `7` |
| Nomor 5 | `SELECT nama FROM produk WHERE nama = 'Stiker Kampus';` | 0 baris |
| Harga utuh | `SELECT sum(harga) FROM produk;` | `335000` |

Untuk nomor 1, 2, 6, dan 7, minta mentee menempelkan query-nya dari `sql/tugas.sql` ke sesi read-only ini:

| Nomor | Hasil yang diharapkan |
|---|---|
| 1 | Pulpen 4000, Buku Gambar 9000 |
| 2 | Jaket Kampus, Kaos Kampus, Buku Catatan |
| 6 | 3 baris: Pulpen 3, Buku Catatan 1, Kopi Botol 2 |
| 7 | Budi Santoso 85000, Ayu Lestari 46000, Citra Dewi 35000, Dimas Pratama 24000 |

Reviewer juga bertanya: apa primary key tiap tabel pada nomor 6, mengapa nomor 7 mengelompokkan menurut
`id` di samping nama, dan apa yang dilihat mentee sebelum mengetik `COMMIT`.
