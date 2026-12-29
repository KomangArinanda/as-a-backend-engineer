# K1. Dari Source Code sampai Program Berjalan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Source code adalah teks yang ditulis manusia. Compiler (`javac`) menerjemahkannya menjadi bytecode di berkas `.class`. JVM (dijalankan dengan `java`) membaca bytecode itu dan menjalankannya. JDK adalah paket berisi compiler, JVM, dan alat lain.
- **Mekanisme:** Prosesor hanya menjalankan instruksinya sendiri, bukan teks. `javac` memeriksa aturan penulisan lalu menghasilkan bytecode. Bytecode bukan instruksi prosesor tertentu; JVM di tiap sistem yang menerjemahkannya, sehingga berkas `.class` yang sama dapat dipakai di sistem berbeda. Versi JVM tidak boleh lebih lama daripada compiler yang membuat berkas itu.
- **Analogi:** Resep tulisan tangan (source) disalin ke format baku (bytecode) yang dipahami juru masak di dapur mana pun (JVM). Analogi berhenti di sini: juru masak bisa menafsirkan resep yang kurang jelas, `javac` menolaknya.
- **Contoh konkret:** `HelloWorld.java` lalu `javac HelloWorld.java` menghasilkan `HelloWorld.class`, lalu `java HelloWorld`.
- **Salah kaprah umum:** (1) "`java` selalu diberi nama berkas." Sesudah compile, `java` diberi nama class. (2) "JVM dan JDK sama." JVM hanya menjalankan; JDK juga berisi compiler.
- **Pendalaman:** [S] `java HelloWorld.java` (dengan akhiran) meng-compile di memori lalu menjalankan tanpa membuat `.class`. Modul ini sengaja memakai dua langkah agar terlihat. [B] `javap -c HelloWorld` menampilkan bytecode.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Teman mengirim hanya `HelloWorld.class`, tanpa `.java`. Komputer Anda punya JDK yang sesuai. Bisakah program dijalankan, dengan perintah apa, dan bisakah kalimatnya Anda ubah dengan mudah?
- **Pertanyaan varian:** Sebuah komputer hanya punya JVM, tanpa compiler. Berkas apa yang harus Anda kirim ke sana, dan mengapa?
- **Kriteria tuntas:** Bisa, `java HelloWorld` (JVM membaca bytecode). Mengubahnya perlu source code karena `.class` bukan teks untuk dibaca manusia. Varian: kirim `.class`, karena tanpa compiler `.java` tidak bisa diterjemahkan di sana.
- **Jawaban keliru yang lazim:** "Harus di-compile ulang di komputer saya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Menurut Anda, apa yang tampil bila `.class` dibuka dengan `cat`?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/0-02/coba
  cd ~/labs/dasar/0-02/coba
  cp <path-repo>/modules/0-02-java-pertama/aset/HelloWorld.java .
  ls
  javac HelloWorld.java
  ls
  cat HelloWorld.class
  ```
- **Hasil diharapkan:** `ls` pertama hanya `HelloWorld.java`; `javac` diam bila berhasil; `ls` kedua `HelloWorld.class  HelloWorld.java`; `cat` menampilkan karakter acak bercampur potongan nama seperti `java/lang/Object`. Bila tampilan terminal menjadi aneh sesudahnya, ketik `reset` lalu `Enter`.
- **Gerbang 2:** Mentee menunjuk mana berkas yang ditulis manusia, mana yang dibuat compiler, dan siapa yang membaca masing-masing.
