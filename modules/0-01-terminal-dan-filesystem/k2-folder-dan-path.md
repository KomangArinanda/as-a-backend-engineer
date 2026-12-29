# K2. Folder, Berkas, dan Path [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Filesystem menyusun berkas (file) di dalam folder (directory) yang bertingkat seperti pohon, berpangkal di `/`. Path adalah alamat menuju satu berkas atau folder. Shell selalu berada di satu folder, disebut working directory.
- **Mekanisme:** Path absolut diawali `/` dan dibaca dari pangkal, jadi artinya sama di mana pun Anda berada. Path relatif tidak diawali `/` dan dibaca dari working directory. `.` berarti folder ini, `..` folder induk, `~` folder rumah Anda (diganti shell menjadi path absolut). `pwd` menampilkan posisi, `ls` isi folder, `cd` berpindah, `mkdir` membuat folder.
- **Analogi:** Path absolut seperti alamat lengkap dengan kota; path relatif seperti "rumah sebelah kiri", yang tergantung Anda berdiri di mana.
- **Contoh konkret:** Dari `~/labs/dasar/0-01/latihan`, `kuliah/algoritma` menunjuk folder yang sama dengan `~/labs/dasar/0-01/latihan/kuliah/algoritma`.
- **Salah kaprah umum:** (1) "Path relatif menunjuk tempat yang tetap." (2) "`cd` memindahkan berkas." `cd` hanya memindahkan posisi shell.
- **Pendalaman:** [S] `cd -` kembali ke folder sebelumnya. Nama berawalan titik tersembunyi dari `ls`; `ls -a` menampilkannya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda berada di `/home/ani/foto/2025`. Ke folder mana `cd ../../musik` membawa Anda, dan mengapa?
- **Pertanyaan varian:** Dari folder yang sama, ke mana `cd ./..` membawa Anda?
- **Kriteria tuntas:** Menyebut `/home/ani/musik` dengan menjelaskan tiap `..` naik satu tingkat dari working directory, lalu turun ke `musik`. Varian: `/home/ani/foto` karena `.` tidak memindahkan apa pun.
- **Jawaban keliru yang lazim:** "`/musik`" atau menghitung dari pangkal.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah `cd ../..` dari folder `algoritma`, menurut Anda `pwd` menampilkan apa?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/0-01/latihan
  cd ~/labs/dasar/0-01/latihan
  pwd
  mkdir kuliah
  mkdir kuliah/algoritma
  ls
  ls -R
  cd kuliah/algoritma
  pwd
  cd ../..
  pwd
  cd /
  pwd
  cd
  pwd
  ```
- **Hasil diharapkan:** `pwd` pertama berakhir `/labs/dasar/0-01/latihan`; `ls` menampilkan `kuliah`; `ls -R` menampilkan `.:`, `kuliah`, `./kuliah:`, `algoritma`, lalu `./kuliah/algoritma:` (tampilan macOS bisa sedikit berbeda, TODO(verify)); `pwd` berikutnya berakhir `/latihan/kuliah/algoritma`, lalu `/latihan`, lalu `/`, lalu folder rumah Anda.
- **Gerbang 2:** Mentee menjelaskan setiap perpindahan dengan menyebut titik awalnya.
