# K1. Uang: `double`, `BigDecimal`, dan pembulatan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `double` menyimpan pecahan dalam basis dua, sehingga sebagian besar pecahan desimal hanya disimpan sebagai nilai terdekat. Untuk uang, gunakan `BigDecimal` yang dibuat dari teks, atau `long` dalam satuan terkecil. Setiap hasil yang lebih halus daripada satuan uang harus dibulatkan dengan aturan yang disebut secara eksplisit.
- **Mekanisme:** `BigDecimal` menyimpan bilangan bulat beserta `scale` (banyaknya angka di belakang koma). Operasinya mengembalikan objek baru. `setScale(n, RoundingMode)` membulatkan; `divide` membutuhkan aturan bila hasilnya tidak berhenti. Bandingkan nilai dengan `compareTo`, karena `equals` ikut membandingkan scale.
- **Analogi:** `double` seperti menulis sepertiga dengan kertas yang lebarnya terbatas. `BigDecimal` seperti buku kas: angka ditulis persis, dan bila harus dipotong, Anda menentukan aturannya. Analogi berhenti pada kecepatan: `BigDecimal` lebih lambat dan memakai lebih banyak memori.
- **Salah kaprah umum:** (1) "Selisihnya kecil, tidak apa-apa." Selisih menumpuk dan perbandingan `==` gagal. (2) "`new BigDecimal(0.1)` sama dengan `new BigDecimal(\"0.1\")`." (3) "Pembulatan hanya urusan tampilan."

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua aplikasi menghitung bonus 10% untuk tiga transaksi Rp25, Rp35, dan Rp65, dibulatkan ke rupiah per transaksi. Aplikasi A melaporkan total Rp14, aplikasi B Rp12. Keduanya tanpa error. Bagaimana ini bisa terjadi, dan apa yang harus disepakati?
- **Pertanyaan varian:** Aplikasi dompet menyimpan saldo sebagai `long` dalam rupiah. Fitur baru memberi bonus 0,25% dari saldo setiap hari. Di mana pecahan muncul, dan keputusan apa yang harus dibuat?
- **Kriteria tuntas:** Pertama: hasil per transaksi tepat di tengah (2,5; 3,5; 6,5); A memakai `HALF_UP` (3+4+7), B `HALF_EVEN` (2+4+6); mode pembulatan adalah aturan yang harus disepakati dan ditulis di kode. Varian: hasil perkalian bisa tidak bulat; tetapkan mode dan kapan membulatkan (harian atau akumulasi), tanpa `double`.
- **Jawaban keliru yang lazim:** "Salah satu aplikasi pasti rusak." "Pakai `double` supaya tidak perlu membulatkan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Program menjumlahkan `double` 0.10 sebanyak 100 kali. Apakah hasilnya `== 10.0`? Berapa hasil `(long) (0.29 * 100)`? Berapa `-2.5` dibulatkan ke bilangan bulat dengan `HALF_UP` dan `HALF_EVEN`?
- **Perintah:**
  ```
  mkdir -p ~/labs/uang-waktu-encoding/coba
  cd ~/labs/uang-waktu-encoding/coba
  cp <path-repo>/modules/uang-waktu-encoding/aset/contoh/Uang.java .
  java -Xmx256m Uang.java
  ```
- **Hasil diharapkan:** `double 100 x 0.10   : 9.99999999999998`, `false`, `28`, `BigDecimal          : 10.00`, `equals              : false`, `compareTo == 0      : true`, `-2.5 HALF_UP=-3 HALF_EVEN=-2 DOWN=-2`, dan `ArithmeticException` untuk `1 / 3` tanpa aturan.
- **Gerbang 2:** Mentee menambahkan angka `0.5` dan `1.5` ke daftar, memprediksi hasil `HALF_EVEN` lebih dulu (`0` dan `2`), lalu menjelaskan aturannya.
