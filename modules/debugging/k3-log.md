# K3. Log [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Log adalah catatan yang ditulis program selama berjalan, agar kejadiannya bisa dibaca kemudian.
- **Mekanisme:** Tulis catatan di titik penting: masukan method, keputusan, hasil. Sertakan nilai. `java.util.logging` memberi level (`severe`, `warning`, `info`, `fine`) sehingga catatan bisa disaring. Log keluar ke saluran error dan dapat disimpan dengan `2> berkas`.
- **Analogi:** Seperti buku catatan kasir. Analogi berhenti di sini: log hanya berisi hal yang sengaja Anda tulis.
- **Contoh konkret:** `log.info("jamMasuk=" + jamMasuk);`
- **Salah kaprah umum:** (1) "Semakin banyak log semakin baik." (2) "Log `masuk method` sudah cukup" tanpa nilai.
- **Pendalaman:** [S] Data rahasia (kata sandi, token) tidak boleh masuk log.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Catatan di program pembayaran hanya berbunyi `gagal`. Tulis ulang agar berguna untuk orang yang membacanya besok.
- **Pertanyaan varian:** Program selesai dan mencetak hasil, tetapi catatan yang Anda pasang di awal sebuah method tidak muncul sama sekali, sementara catatan lain dengan level sama muncul. Apa kesimpulan Anda?
- **Kriteria tuntas:** Memuat apa yang gagal, data pengenal (mis. nomor pesanan), nilai terkait, dan alasan; level `warning` atau `severe`; tanpa data rahasia. Varian: method itu tidak dipanggil (atau yang berjalan versi lama karena belum di-compile ulang).
- **Jawaban keliru yang lazim:** "gagal banget" atau menambah log yang sama di banyak tempat.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Program `Stok` mulai dengan 20, menjual 5, lalu menambah 10. Berapa sisa yang akan tercetak? Jalankan, lalu tambahkan log untuk mencari selisihnya.
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/debugging/coba
  cd ~/labs/dasar/debugging/coba
  cp <path-repo>/modules/debugging/aset/contoh/Stok.java .
  javac -g Stok.java
  java Stok
  nano Stok.java
  ```
- **Hasil diharapkan:** Tercetak `Sisa stok: 30`, padahal harapan 25. Tambahkan `System.err.println("sesudah jual, stok=" + stok);` sesudah pemanggilan `jual`: nilainya masih 20. Perbaikan `stok = jual(stok, 5);`, hasil `Sisa stok: 25`. Compile ulang tiap mengubah kode.
- **Gerbang 2:** Mentee menunjuk catatan yang membuktikan stok tidak berubah, lalu menjelaskan alasannya.
