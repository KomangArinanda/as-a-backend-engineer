# K3. Membaca Pesan Error Compile [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Compile error adalah penolakan `javac` sebelum program berjalan. Pesannya menyebut berkas, nomor baris, jenis masalah, potongan baris, dan tanda `^`.
- **Mekanisme:** Baca dari error paling atas. Buka baris yang disebut; bila tampak benar, periksa baris sebelumnya. Perbaiki satu hal, compile ulang. Satu kesalahan dapat memunculkan beberapa error karena compiler kehilangan arah. Selama ada error, `.class` baru tidak dibuat.
- **Analogi:** Seperti dosen yang mengembalikan laporan dengan coretan bernomor halaman. Analogi berhenti di sini: compiler tidak menebak maksud Anda.
- **Contoh konkret:** `';' expected` (titik koma diharapkan), `cannot find symbol` (nama tidak dikenal; lihat baris `symbol:`).
- **Salah kaprah umum:** (1) "Banyak error berarti banyak yang salah." (2) "Yang harus diubah pasti tepat di bawah `^`." Penyebabnya bisa di dekat situ.
- **Pendalaman:** [S] Error saat `java` berjalan (`Exception in thread "main"`) berbeda jenisnya dari compile error.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `javac` menampilkan:
  ```
  Nilai.java:4: error: cannot find symbol
          System.out.println(totl);
                             ^
    symbol:   variable totl
    location: class Nilai
  ```
  Di baris berapa masalahnya, apa artinya, dan apa yang Anda periksa?
- **Pertanyaan varian:** `javac` selesai tanpa pesan apa pun, tetapi kalimat yang tampil di layar salah eja. Mengapa `javac` tidak menegur, dan apa langkah perbaikannya?
- **Kriteria tuntas:** Baris 4; ada nama `totl` yang tidak dikenal; periksa ejaan dan apakah nama itu sudah dibuat (mungkin seharusnya `total`). Varian: `javac` memeriksa aturan penulisan kode, bukan ejaan isi teks di antara kutip; perbaiki teks di `.java`, compile ulang, jalankan.
- **Jawaban keliru yang lazim:** "Berkas `totl` belum ada."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila tanda kutip penutup teks dihapus, apa keluhan `javac` dan di baris berapa?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-02/coba
  cp <path-repo>/modules/0-02-java-pertama/aset/HelloWorld.java .
  nano HelloWorld.java
  ```
  Hapus kutip penutup sesudah `Hello, World!`, simpan, lalu:
  ```
  javac HelloWorld.java
  ```
- **Hasil diharapkan:** `HelloWorld.java:4: error: unclosed string literal`, baris yang dimaksud, tanda `^` di kutip pembuka, lalu `1 error`. Kembalikan kutipnya dan compile lagi sampai tidak ada pesan.
- **Gerbang 2:** Mentee membacakan empat bagian pesan itu: berkas, baris, jenis masalah, posisi.
