# K1. Membaca Stack Trace [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Saat program berjalan lalu gagal, Java mencetak jenis exception, pesannya, dan daftar method yang sedang dikerjakan saat itu beserta nomor baris.
- **Mekanisme:** Baris pertama: apa yang salah. Baris `at` paling atas: tempat kejadian; baris di bawahnya: pemanggilnya, sampai `main`. Buka baris `at` teratas yang merupakan berkas Anda sendiri. Lalu tanyakan dari mana nilai yang bermasalah berasal.
- **Analogi:** Seperti riwayat pelacakan paket: tampak urutan tempat yang dilewati. Analogi berhenti di sini: trace hanya memuat method yang belum selesai, bukan semua yang pernah dijalankan.
- **Contoh konkret:** `ArrayIndexOutOfBoundsException`, `ArithmeticException`, `NumberFormatException`, `NullPointerException`.
- **Salah kaprah umum:** (1) "Trace panjang berarti kerusakannya parah." (2) "Baris yang disebut pasti baris yang harus diubah."
- **Pendalaman:** [S] `Caused by:` menunjukkan exception asal yang dibungkus exception lain; baca juga bagian itu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Apa baris pertama yang Anda buka, dan apa yang Anda periksa di sana?
  ```
  Exception in thread "main" java.lang.NumberFormatException: For input string: "12rb"
          at java.base/java.lang.NumberFormatException.forInputString(NumberFormatException.java:67)
          at java.base/java.lang.Integer.parseInt(Integer.java:778)
          at Toko.harga(Toko.java:12)
          at Toko.main(Toko.java:6)
  ```
- **Pertanyaan varian:** Sebuah program mencetak tiga hasil dengan benar, lalu berhenti dengan exception di method yang sama dengan yang menghasilkan tiga hasil itu. Apa dugaan pertama Anda?
- **Kriteria tuntas:** Membuka `Toko.java` baris 12 (baris teratas milik sendiri); teks `12rb` diubah menjadi angka dan gagal; menelusuri dari mana teks itu (baris 6 atau sumber data). Varian: methodnya kemungkinan benar untuk data biasa; periksa data keempat.
- **Jawaban keliru yang lazim:** "Yang rusak `Integer.java`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Program `Inisial` mencetak inisial empat nama. Menurut Anda, berapa nama yang akan tercetak, dan adakah yang bermasalah? Baca kodenya dengan `cat Inisial.java` dulu.
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/debugging/coba
  cd ~/labs/dasar/debugging/coba
  cp <path-repo>/modules/debugging/aset/contoh/Inisial.java .
  javac -g Inisial.java
  java Inisial
  ```
- **Hasil diharapkan:** `AL (Ayu)`, `BS (Budi)`, lalu `StringIndexOutOfBoundsException` dengan beberapa baris `java.base/...`, diikuti `Inisial.inisial(Inisial.java:17)`, `Inisial.cetakSemua(Inisial.java:9)`, `Inisial.main(Inisial.java:4)`. Penyebab: nama `Sukarno` tidak memiliki spasi, sehingga `indexOf` memberi `-1`.
- **Gerbang 2:** Mentee menunjuk baris milik sendiri teratas, menyebut data pemicu, dan menjelaskan urutan pemanggilan dari `main`.
