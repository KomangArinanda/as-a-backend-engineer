# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah
lolos review hasil. Jangan beri tahu mentee isi `aset/rusak.sh` sebelum ia mendiagnosis.

## Skenario 1: "Laporannya tidak mau jalan"
- **Prasyarat:** tugas mandiri selesai dan sudah di-review.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-06
  sh <path-repo>/modules/0-06-linux-dan-ssh/aset/rusak.sh 1
  cd breakit/1
  ./laporan.sh
  ```
  Ceritakan: "Skrip laporan ini disalin dari komputer lain. Tolong buat bisa dijalankan."
- **Gejala:** `./laporan.sh: Permission denied` (awalan barisnya bergantung pada shell).
- **Petunjuk 1 (penuntun):** Apakah berkasnya ada? Apa yang ditolak: membaca atau menjalankan?
- **Petunjuk 2 (arah):** Lihat `ls -l laporan.sh` dan baca tiga huruf pertama sesudah jenis berkas.
- **Akar masalah:** pemilik tidak mempunyai hak `x`, sehingga berkas tidak boleh dijalankan langsung.
- **Perbaikan benar:** `chmod u+x laporan.sh`, lalu `./laporan.sh` mencetak
  `Laporan harian: 12 pesanan selesai.` `sh laporan.sh` hanya jalan memutar: tidak memperbaiki hak.
  `chmod 777` **bukan** perbaikan karena memberi semua orang hak mengubah skrip yang Anda jalankan.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/0-06
  sh <path-repo>/modules/0-06-linux-dan-ssh/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Sesudah menyalin skrip ke komputer lain, apa yang Anda periksa lebih dulu?"

## Skenario 2: "Tadi jalan, sekarang tidak"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):** di terminal A:
  ```
  cd ~/labs/dasar/0-06
  sh <path-repo>/modules/0-06-linux-dan-ssh/aset/rusak.sh 2
  cd breakit/2
  export NAMA_KANTIN="Kantin Teknik"
  ./kantin.sh
  ```
  Lalu minta mentee membuka **jendela terminal baru** (terminal B; pada VPS, sambungan SSH baru) dan
  menjalankan:
  ```
  cd ~/labs/dasar/0-06/breakit/2
  ./kantin.sh
  ```
  Ceritakan: "Skripnya sama, foldernya sama, tetapi sekarang gagal."
- **Gejala:** terminal A mencetak `Menu hari ini di Kantin Teknik: soto ayam.`; terminal B mencetak
  `Galat: NAMA_KANTIN belum diisi.`
- **Petunjuk 1 (penuntun):** Apa yang berbeda antara dua terminal itu? Bandingkan, jangan menebak.
- **Petunjuk 2 (arah):** Jalankan `printenv NAMA_KANTIN` di kedua terminal.
- **Akar masalah:** `export` hanya mengubah shell tempat perintah itu diketik beserta process anaknya.
  Terminal B adalah shell lain yang tidak pernah menerima nilai itu.
- **Perbaikan benar:** simpan di berkas yang dimuat tiap kali diperlukan:
  ```
  echo 'export NAMA_KANTIN="Kantin Teknik"' > env.sh
  . ./env.sh
  ./kantin.sh
  ```
  Menambahkan baris `export` ke `~/.bashrc` (zsh: `~/.zshrc`) juga sah bila mentee sadar itu mengubah
  semua terminal baru miliknya, lalu menghapusnya sesudah latihan. **Bukan perbaikan:** menulis nama
  kantin langsung di dalam `kantin.sh`, atau menjalankan `sh env.sh` (nilainya hilang bersama process anak).
- **Pemulihan lab:** di kedua terminal jalankan `unset NAMA_KANTIN`, lalu:
  ```
  cd ~/labs/dasar/0-06
  sh <path-repo>/modules/0-06-linux-dan-ssh/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Bagaimana rekan tim tahu variabel apa saja yang harus diisi sebelum program ini dijalankan?"

`pulih` hanya mengganti nama folder `breakit` menjadi `breakit-selesai-<angka>`. Tidak ada yang dihapus.
