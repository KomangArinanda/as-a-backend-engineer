# Review hasil

Dijalankan dari `~/labs/struktur-data/tugas`. Semua perintah **hanya membaca** (program hanya mencetak).

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls` | `Data.java`, `Laporan.java`, berkas `.class`, `catatan.md` |
| Hasil tidak usang | `find . -name '*.java' -newer Laporan.class` | tidak ada keluaran |
| Data tidak diubah | `diff Data.java <path-repo>/modules/struktur-data/aset/lab/Data.java` | tidak ada keluaran |
| Ukuran kecil | `java -Xmx256m Laporan 10000` | `Omzet         : 25125002`, `Pembeli unik  : 6231` |
| Ukuran besar | `java -Xmx256m Laporan 100000` | `Omzet         : 250152059`, `Pembeli unik  : 63120`, kedua waktu di bawah 1000 ms |
| Struktur tepat | `grep -n -e Map -e Set Laporan.java` | Map untuk mencari produk, Set untuk pembeli, dibuat di luar loop transaksi |
| Catatan | `cat catatan.md` | tabel sebelum dan sesudah, perkiraan langkah, alasan dan biaya |

Reviewer juga bertanya: mengapa `HashMap` produk dibuat sekali, dan apa yang bertambah sebagai gantinya.
