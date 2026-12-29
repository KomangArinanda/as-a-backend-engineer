# K1. Menyimpan password: hash, salt, BCrypt [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Server tidak menyimpan password, hanya hash bersalt dari fungsi yang sengaja lambat. Saat login, password yang diketik dihitung lagi lalu dicocokkan.
- **Mekanisme:** Hash searah. Salt acak per akun membuat password yang sama menghasilkan hash berbeda. Work factor BCrypt (angka `10` di `$2a$10$`) menentukan jumlah putaran; naik satu berarti kira-kira dua kali lebih lama. Argon2id juga menuntut banyak memori.
- **Analogi:** Sidik jari: bisa dicocokkan, tidak bisa diubah kembali menjadi orangnya. Berhenti di sini: password yang lemah tetap bisa ditebak lalu dicocokkan.
- **Contoh konkret:** `$2a$10$<22 karakter salt><31 karakter hash>`.
- **Salah kaprah umum:** (1) "Dienkripsi saja sudah aman." Enkripsi bisa dibalik dengan kunci. (2) "SHA-256 cukup." Terlalu cepat, dan tanpa salt hasilnya seragam.
- **Pendalaman:** [S] BCrypt hanya menerima 72 byte. [B] pepper (rahasia tambahan di luar database).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Server Anda diganti dengan yang jauh lebih cepat. Apa pengaruhnya pada keamanan hash lama, dan apa yang bisa diubah?
- **Pertanyaan varian:** Tim ingin fitur "kirim password saya lewat email". Bisakah dipenuhi bila penyimpanannya benar, dan apa gantinya?
- **Kriteria tuntas:** Penyerang juga makin cepat menebak; naikkan work factor untuk hash baru dan hitung ulang hash lama saat pemiliknya login. Varian: tidak bisa, karena password asli tidak ada; kirim tautan reset yang sekali pakai dan cepat kedaluwarsa.
- **Jawaban keliru yang lazim:** "Server didekripsi dulu lalu dikirim."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila teks yang sama di-hash dua kali, samakah hasilnya? Bagaimana bila diberi tambahan di depannya?
- **Perintah:** (macOS: ganti `sha256sum` dengan `shasum -a 256`)
  ```
  printf 'kucing-oren-99' | sha256sum
  printf 'kucing-oren-99' | sha256sum
  printf 'x7Qp:kucing-oren-99' | sha256sum
  ```
- **Hasil diharapkan:** Dua baris pertama persis sama (diawali `3bfaf1f8`), baris ketiga sama sekali berbeda.
- **Gerbang 2:** Mentee menjelaskan mengapa SHA-256 di sini hanya alat peraga, bukan cara menyimpan password.
