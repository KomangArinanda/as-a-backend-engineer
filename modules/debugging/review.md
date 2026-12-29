# Review hasil

Dijalankan dari `~/labs/dasar/debugging/tugas` sesudah tugas mandiri selesai. Semua perintah **hanya membaca**.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls` | `Kasir.java`, `Pesanan.java`, `.class` keduanya, `catatan.md` |
| Hasil tidak usang | `find . -name '*.java' -newer Kasir.class` | tidak ada keluaran |
| Pembeli umum | `java Kasir` | 4 baris pesanan, `Subtotal: 64000`, `Diskon: 0`, `Total bayar: 64000` |
| Member | `java Kasir member` | `Subtotal: 64000`, `Diskon: 6400`, `Total bayar: 57600` |
| Data tidak diubah | `grep 'Es teh' Kasir.java` | `"Es teh;4000; 3",` (spasi tetap ada) |
| Catatan bug | `cat catatan.md` | tiap bug punya gejala, bukti, akar masalah, perbaikan |

Ada empat bug: spasi pada angka membuat `parseInt` gagal; loop subtotal melewati data pertama; teks
dibandingkan dengan `==`; `10 / 100` pada bilangan bulat menghasilkan 0. Jangan bacakan daftar ini ke mentee.

Reviewer juga bertanya: bug mana yang tidak menimbulkan error dan bagaimana mentee mengetahuinya, serta
mengapa dua bug pada potongan member harus dua-duanya diperbaiki sebelum angkanya berubah.
