# Review hasil

Dijalankan dari `~/labs/dasar/0-02/tugas` sesudah tugas mandiri selesai. Semua perintah **hanya membaca**:
tidak ada yang meng-compile atau mengubah berkas.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls` | `HelloWorld.class`, `HelloWorld.java`, `Sapa.class`, `Sapa.java` |
| Kalimat diubah | `grep println HelloWorld.java` | kalimat buatan mentee, bukan `Hello, World!` |
| Program berjalan | `java HelloWorld` | sama dengan kalimat pada baris di atas |
| `HelloWorld.class` tidak usang | `find . -name HelloWorld.java -newer HelloWorld.class` | tidak ada keluaran |
| `Sapa.class` tidak usang | `find . -name Sapa.java -newer Sapa.class` | tidak ada keluaran |
| Satu argumen | `java Sapa Rina` | `Halo, Rina!` |
| Argumen berspasi | `java Sapa "Budi Santoso"` | `Halo, Budi Santoso!` |
| Tanpa argumen | `java Sapa` | `Halo, siapa pun Anda!` |

`grep` menampilkan baris yang memuat suatu kata. `find ... -newer` menampilkan berkas yang diubah sesudah
berkas pembanding.

Reviewer juga bertanya: apa yang ditulis sesudah `javac` dan sesudah `java` beserta alasannya, mengapa
`Sapa` perlu memeriksa `args.length`, dan kapan `javac` harus dijalankan lagi.
