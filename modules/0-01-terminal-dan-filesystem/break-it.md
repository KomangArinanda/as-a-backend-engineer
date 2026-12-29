# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah
lolos review hasil. Jangan beri tahu mentee isi `aset/rusak.sh` sebelum ia mendiagnosis. `R` di bawah
adalah path lengkap berkas itu: `<path-repo>/modules/0-01-terminal-dan-filesystem/aset/rusak.sh`
(apit dengan kutip bila mengandung spasi).

## Skenario 1: "Sudah dibuat, tetapi tidak ada"
- **Prasyarat:** tugas mandiri selesai, terminal berada di `~/labs/dasar/0-01`.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-01
  sh <path-repo>/modules/0-01-terminal-dan-filesystem/aset/rusak.sh 1
  cd breakit/1/kuliah/algoritma
  ```
  Ceritakan: "Teman kelompok bilang sudah membuat folder `laporan` berisi `bab1.txt` di folder
  algoritma ini. Coba baca `laporan/bab1.txt`."
- **Gejala:** `cat laporan/bab1.txt` menjawab `No such file or directory`; `ls` hanya `catatan.txt`.
- **Petunjuk 1 (penuntun):** Berkas itu tidak ada di sini, atau tidak pernah dibuat? Bagaimana membedakannya?
- **Petunjuk 2 (arah):** Naik ke folder `breakit/1` dan lihat seluruh isinya.
- **Akar masalah:** teman menjalankan perintah pembuatan saat terminalnya berada di `unduhan`, sehingga
  path relatif `laporan` dibuat di sana.
- **Perbaikan benar:**
  ```
  cd ~/labs/dasar/0-01/breakit/1
  ls -R
  mv unduhan/laporan kuliah/algoritma/
  cd kuliah/algoritma
  cat laporan/bab1.txt
  ```
  Keluaran terakhir `Bab 1: Pendahuluan`. **Bukan perbaikan:** membuat `bab1.txt` kosong yang baru.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/0-01
  sh <path-repo>/modules/0-01-terminal-dan-filesystem/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Apa yang Anda periksa sebelum membuat atau menghapus sesuatu?"

## Skenario 2: "Isinya berkas lain"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-01
  sh <path-repo>/modules/0-01-terminal-dan-filesystem/aset/rusak.sh 2
  cd breakit/2
  cat laporan akhir.txt
  ```
  Ceritakan: "Anda yakin sudah menulis versi final di berkas laporan akhir. Mengapa yang muncul ini?"
- **Gejala:** tampil `DRAF LAMA, jangan dikirim` lalu `Isi akhir: belum ditulis`, tanpa pesan error.
- **Petunjuk 1 (penuntun):** Berkas apa saja yang sebenarnya ada? Berapa yang dibaca `cat`?
- **Petunjuk 2 (arah):** Menurut shell, baris itu punya berapa argumen?
- **Akar masalah:** nama berkas `laporan akhir.txt` mengandung spasi. Tanpa kutip, shell memberi `cat` dua
  argumen, `laporan` dan `akhir.txt`, dan kebetulan keduanya ada.
- **Perbaikan benar:**
  ```
  ls -l
  cat "laporan akhir.txt"
  ```
  Keluaran: `VERSI FINAL, siap dikumpulkan`. Tambahan yang baik: ganti nama menjadi
  `mv -i "laporan akhir.txt" laporan-akhir.txt`. **Bukan perbaikan:** menimpa `laporan` atau `akhir.txt`.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/0-01
  sh <path-repo>/modules/0-01-terminal-dan-filesystem/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Bila perintahnya `rm`, apa akibatnya? Kebiasaan apa yang melindungi Anda?"

`pulih` tidak menghapus apa pun: folder `breakit` diganti nama menjadi `breakit-selesai-<angka>`.
