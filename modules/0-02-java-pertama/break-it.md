# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah
lolos review hasil. Jangan beri tahu mentee isi `aset/rusak.sh` sebelum ia mendiagnosis.

## Skenario 1: "Kiriman teman ditolak"
- **Prasyarat:** tugas mandiri selesai, terminal berada di `~/labs/dasar/0-02`.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-02
  sh <path-repo>/modules/0-02-java-pertama/aset/rusak.sh 1
  cd breakit/1
  javac HelloWorld.java
  ```
  Ceritakan: "Teman mengirim program pengingat tugas. Jalankanlah."
- **Gejala:** `javac` menolak: `class Helloworld is public, should be declared in a file named
  Helloworld.java`. Tidak ada `.class`.
- **Petunjuk 1 (penuntun):** Terjemahkan pesannya kata demi kata. Dua nama apa yang dibandingkan?
- **Petunjuk 2 (arah):** Bandingkan hasil `ls` dengan baris pertama isi berkas, huruf demi huruf.
- **Akar masalah:** nama class `public` (`Helloworld`) tidak sama persis dengan nama berkas
  (`HelloWorld.java`); huruf `w` berbeda besar kecilnya.
- **Perbaikan benar:** ubah nama class menjadi `HelloWorld` dengan `nano HelloWorld.java`, lalu:
  ```
  javac HelloWorld.java
  java HelloWorld
  ```
  Keluaran `Kirim tugas sebelum Jumat!`. Mengganti nama berkas menjadi `Helloworld.java` juga sah bila
  mentee menjelaskan alasannya. **Bukan perbaikan:** menghapus kata `public` lalu menganggap selesai.
  TODO(verify): perilaku di macOS, yang biasanya tidak membedakan huruf pada nama berkas.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/0-02
  sh <path-repo>/modules/0-02-java-pertama/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Apa yang Anda cocokkan setiap membuat berkas Java baru?"

## Skenario 2: "Sudah diperbaiki, kok belum berubah"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-02
  sh <path-repo>/modules/0-02-java-pertama/aset/rusak.sh 2
  cd breakit/2
  cat Pengumuman.java
  java Pengumuman
  ```
  Ceritakan: "Panitia sudah memindahkan ujian ke ruang yang tertulis di kode. Mengapa layar masih
  menyuruh mahasiswa ke ruang lain?"
- **Gejala:** berkas `.java` menyebut `B204`, program menampilkan `Ruang ujian: A101`, tanpa error.
- **Petunjuk 1 (penuntun):** Berkas mana yang dibaca `java`? Siapa yang membuatnya, dan kapan?
- **Petunjuk 2 (arah):** Jalankan `ls -l --time-style=+%T` (di macOS `ls -lT`) dan bandingkan waktu kedua
  berkas.
- **Akar masalah:** source diubah tetapi tidak di-compile ulang, sehingga `.class` masih versi lama.
- **Perbaikan benar:**
  ```
  javac Pengumuman.java
  java Pengumuman
  ```
  Keluaran `Ruang ujian: B204`. **Bukan perbaikan:** mengubah teks di `.java` sekali lagi.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/0-02
  sh <path-repo>/modules/0-02-java-pertama/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Kebiasaan apa sesudah mengubah kode agar ini tidak terulang?"

`pulih` tidak menghapus apa pun: folder `breakit` diganti nama menjadi `breakit-selesai-<angka>`.
TODO(verify): `ls -lT` di macOS.
