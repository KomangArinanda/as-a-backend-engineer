# K3. Membuat, Menyalin, Memindah, dan Menghapus dengan Aman [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `cp` menyalin (asli tetap), `mv` memindah atau mengganti nama (asli hilang dari tempat lama), `rm` menghapus berkas, `rmdir` menghapus folder kosong. Penghapusan lewat terminal tidak masuk tempat sampah.
- **Mekanisme:** `cp` dan `mv` membaca argumen terakhir sebagai tujuan. Jika tujuan adalah folder yang sudah ada, berkas masuk ke dalamnya; jika bukan, ia menjadi nama baru. Bila nama tujuan sudah dipakai berkas, isinya ditimpa tanpa bertanya; `-i` membuat perintah bertanya dulu. `echo teks > berkas` menulis (menimpa), `>>` menambah di akhir.
- **Analogi:** `cp` seperti memfotokopi, `mv` seperti memindahkan map ke laci lain. Bedanya: fotokopi tidak pernah menghancurkan kertas lain, `cp` bisa menimpa berkas tujuan.
- **Contoh konkret:** `cp catatan.txt salinan.txt` lalu `mv salinan.txt kuliah/`.
- **Salah kaprah umum:** (1) "Terminal pasti bertanya sebelum menimpa." (2) "`rm` bisa dibatalkan." (3) "`>` dan `>>` sama."
- **Pendalaman:** [S] `rm -r` menghapus folder beserta seluruh isinya; periksa dengan `pwd` dan `ls` dulu, dan hindari `rm -rf`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda ingin mengganti nama folder `tugas` menjadi `tugas-lama` dengan `mv tugas tugas-lama`, padahal folder `tugas-lama` sudah ada. Di mana isi `tugas` berada sesudahnya, dan bagaimana memeriksanya?
- **Pertanyaan varian:** Bagaimana hasilnya bila `tugas-lama` belum ada?
- **Kriteria tuntas:** `tugas` masuk ke dalam `tugas-lama` (menjadi `tugas-lama/tugas`) karena tujuan yang berupa folder menerima isinya, bukan menjadi nama baru; diperiksa dengan `ls -R` atau `ls tugas-lama`. Varian: folder hanya berganti nama.
- **Jawaban keliru yang lazim:** "Muncul error karena nama sudah dipakai."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa yang terjadi bila `rmdir` dipakai pada folder yang masih berisi?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/0-01/latihan/kuliah
  cd ~/labs/dasar/0-01/latihan
  echo "Bab 1: variabel" > catatan.txt
  cat catatan.txt
  cp catatan.txt salinan.txt
  mv salinan.txt kuliah/
  mv kuliah/salinan.txt kuliah/cadangan.txt
  ls kuliah
  echo "Bab 2: loop" >> catatan.txt
  cat catatan.txt
  rmdir kuliah
  rm -i kuliah/cadangan.txt
  mkdir kosong
  rmdir kosong
  ls
  ```
- **Hasil diharapkan:** `cat` pertama `Bab 1: variabel`; `ls kuliah` memuat `cadangan.txt` (juga `algoritma` jika hands-on K2 sudah dijalankan); `cat` kedua dua baris; `rmdir kuliah` gagal dengan `Directory not empty`; `rm -i` bertanya (jawab `y` lalu Enter); `ls` akhir menampilkan `catatan.txt` dan `kuliah`, tanpa `kosong`.
- **Gerbang 2:** Mentee menjelaskan mengapa penolakan `rmdir` adalah pengaman.
