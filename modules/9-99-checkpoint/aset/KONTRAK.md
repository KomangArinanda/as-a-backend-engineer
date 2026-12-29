# Janji layanan toko

Toko berjalan dalam dua salinan (instance). Setiap janji berlaku di instance mana pun.

| No | Janji |
|---|---|
| J1 | Sesudah admin mengubah harga, halaman produk langsung menampilkan harga baru (paling lama 1 detik). |
| J2 | Pesanan yang baru berhasil dibuat langsung terlihat di daftar pesanan pemiliknya. |
| J3 | Satu pembeli mendapat paling banyak 5 voucher per menit, walaupun permintaannya datang serentak. |
| J4 | Rekap harian tercatat tepat satu baris per tanggal, walaupun diminta ke dua instance bersamaan. |
| J5 | Saat layanan pembayaran lambat, halaman stok tetap menjawab dalam 1 detik, dan tidak ada koneksi database yang menunggu pembayaran di dalam transaksi. |
| J6 | Bila salinan sementara halaman produk hilang lalu 30 orang membukanya serentak, hitungan berat dijalankan paling banyak 2 kali. |
| J7 | Halaman produk yang sama tidak dihitung ulang pada pembukaan berikutnya, dan laporan penjualan tetap dibaca dari replica. |

Keterlambatan replica berasal dari beban server latihan dan berada di luar kendali Anda.
