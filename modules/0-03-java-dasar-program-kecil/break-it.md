# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah
lolos review hasil. Jangan beri tahu mentee isi `aset/rusak.sh` sebelum ia mendiagnosis.

## Skenario 1: "Sertifikat yang tidak keluar"
- **Prasyarat:** tugas mandiri selesai, terminal berada di `~/labs/dasar/0-03`.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-03
  sh <path-repo>/modules/0-03-java-dasar-program-kecil/aset/rusak.sh 1
  cd breakit/1
  javac Sertifikat.java
  java Sertifikat
  ```
  Ceritakan: "Aturannya, rata-rata di atas 75 mendapat sertifikat. Nilai saya 75, 75, 76, tetapi ditolak."
- **Gejala:** tanpa error, tampil `Rata-rata: 75.0` dan `Belum dapat sertifikat`.
- **Petunjuk 1 (penuntun):** Hitung rata-ratanya di kalkulator. Bandingkan dengan layar.
- **Petunjuk 2 (arah):** Lihat baris yang menghitung `rata`. Apa tipe nilai di kiri dan kanan tanda `/`?
- **Akar masalah:** `jumlah` dan `nilai.length` sama-sama `int`, sehingga pecahan dibuang **sebelum**
  hasilnya disimpan ke `double`. 226 / 3 menjadi 75, lalu 75.0.
- **Perbaikan benar:** ubah salah satu sisi menjadi pecahan, misalnya
  `double rata = (double) jumlah / nilai.length;` atau `jumlah * 1.0 / nilai.length`, lalu:
  ```
  javac Sertifikat.java
  java Sertifikat
  ```
  Keluaran `Rata-rata: 75.33333333333333` dan `Dapat sertifikat`. Bentuk `(double) jumlah` berarti
  "perlakukan `jumlah` sebagai `double`"; mentor boleh menjelaskannya. **Bukan perbaikan:** mengganti
  syarat menjadi `>= 75`, atau `(double) (jumlah / nilai.length)`.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/0-03
  sh <path-repo>/modules/0-03-java-dasar-program-kecil/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Masukan uji apa yang langsung menampakkan masalah seperti ini?"

## Skenario 2: "Peserta terakhir tidak bisa dipanggil"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-03
  sh <path-repo>/modules/0-03-java-dasar-program-kecil/aset/rusak.sh 2
  cd breakit/2
  javac Panggil.java
  java Panggil 4
  ```
  Ceritakan: "Ada empat peserta bernomor 1 sampai 4. Nomor 4 membuat program berhenti."
- **Gejala:** `ArrayIndexOutOfBoundsException: Index 4 out of bounds for length 4`, menunjuk baris 5.
- **Petunjuk 1 (penuntun):** Apa dua angka di pesan itu? Index mana saja yang sah?
- **Petunjuk 2 (arah):** Jalankan `java Panggil 1`. Nama siapa yang tampil, dan nama siapa yang seharusnya?
- **Akar masalah:** nomor peserta mulai dari 1, index array mulai dari 0. Nomor lain tidak error tetapi
  memanggil orang yang salah.
- **Perbaikan benar:** `peserta[nomor - 1]`, lalu:
  ```
  javac Panggil.java
  java Panggil 4
  java Panggil 1
  ```
  Keluaran `Nomor 4: Dewa` dan `Nomor 1: Ayu`. Nilai tambah: menolak nomor di luar 1 sampai
  `peserta.length` dengan `if`. **Bukan perbaikan:** menambah nama kosong di depan atau belakang array.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/0-03
  sh <path-repo>/modules/0-03-java-dasar-program-kecil/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Mengapa masalah yang tidak memunculkan error (nomor 1 sampai 3) lebih berbahaya?"

`pulih` tidak menghapus apa pun: folder `breakit` diganti nama menjadi `breakit-selesai-<angka>`.
