# Review hasil

Dijalankan dari `~/labs/dasar/0-03/tugas` sesudah tugas mandiri selesai. Semua perintah **hanya membaca**:
tidak ada yang meng-compile atau mengubah berkas.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls` | `Barang.class`, `Kasir.class`, `Kasir.java` |
| `.class` tidak usang | `find . -name Kasir.java -newer Kasir.class` | tidak ada keluaran |
| Dengan potongan | `java Kasir 2 3 1 50000` | sama dengan contoh pertama di `lab.md`; `Kembalian: 10400` |
| Uang kurang | `java Kasir 1 0 0 10000` | tanpa baris teh dan kerupuk; `Uang kurang: 5000` |
| Tepat di batas | `java Kasir 0 10 0 40000` | `Total: 40000`, `Potongan: 4000`, `Kembalian: 4000` |
| Tepat di bawah batas | `java Kasir 0 9 1 38000` | `Total: 38000`, `Potongan: 0`, `Kembalian: 0` |
| Argumen kurang | `java Kasir 1 2` | hanya baris cara pakai |
| Class dan array | `grep -n -e "class Barang" -e "\[\]" Kasir.java` | ada `class Barang` dan deklarasi array |
| Loop | `grep -n -e "for (" -e "while (" Kasir.java` | minimal satu baris |
| Method dengan hasil | `grep -n "return " Kasir.java` | minimal satu `return` yang memberi nilai |

`grep -n` menampilkan baris yang memuat suatu teks beserta nomornya.

Reviewer juga bertanya: di mana potongan dihitung dan mengapa urutannya kali lalu bagi, apa yang berubah
bila menu bertambah satu, dan apa beda `Barang` dengan `menu[0]`.
