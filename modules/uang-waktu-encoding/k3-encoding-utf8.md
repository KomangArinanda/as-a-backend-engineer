# K3. Teks: charset, byte, dan UTF-8 [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Komputer menyimpan teks sebagai byte. Charset adalah aturan yang menghubungkan karakter dengan byte. Penulis dan pembaca harus memakai aturan yang sama; pilihan yang umum adalah UTF-8.
- **Mekanisme:** Unicode memberi tiap karakter nomor (code point). UTF-8 menyimpannya dalam 1 sampai 4 byte. `String.length()` di Java menghitung unit 16 bit, bukan byte dan bukan selalu jumlah karakter. Sebutkan charset di pintu masuk dan keluar: `getBytes(StandardCharsets.UTF_8)`, `new String(byte, charset)`, `Files.readAllLines(berkas, charset)`.
- **Analogi:** byte seperti kode sandi, charset seperti buku kodenya. Buku yang salah menghasilkan pesan aneh walaupun sandinya utuh. Analogi berhenti saat teks ditulis ulang dengan buku yang tidak punya karakternya: informasi hilang dan tidak bisa dipulihkan.
- **Salah kaprah umum:** (1) "Satu karakter sama dengan satu byte." (2) "Teks biasa tidak punya encoding." (3) "Kalau tampil aneh, ganti font."

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sistem lain membatasi kolom nama 20 byte. Nama sepanjang 18 karakter ditolak. Mengapa bisa, dan apa yang harus Anda perhatikan bila memutuskan memotong teks?
- **Pertanyaan varian:** Program memberi tahu penerima ukuran pesan dengan `pesan.length()`, lalu mengirim byte UTF-8. Untuk pesan tertentu penerima hanya mendapat sebagian. Mengapa?
- **Kriteria tuntas:** Pertama: karakter di luar ASCII memakai lebih dari satu byte; ukur dengan `getBytes(UTF_8).length`; potong di batas code point, bukan di tengah byte. Varian: `length()` bukan jumlah byte; hitung panjang dari hasil `getBytes`.
- **Jawaban keliru yang lazim:** "Kolomnya rusak." "Ubah nama menjadi huruf biasa saja."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk `☕` dan `😀`, berapa `length()`, jumlah code point, dan jumlah byte UTF-8 masing-masing?
- **Perintah:**
  ```
  cd ~/labs/uang-waktu-encoding/coba
  cp <path-repo>/modules/uang-waktu-encoding/aset/contoh/Teks.java .
  java -Xmx256m Teks.java
  ```
- **Hasil diharapkan:** `☕` `length=1  codePoint=1  byte=3`; `😀` `length=2  codePoint=1  byte=4`; `dibaca ISO-8859-1 : CafÃ© â` diikuti karakter kendali yang tidak tampak; `ditulis ASCII     : Caf?`.
- **Gerbang 2:** Mentee menjelaskan beda dua baris rusak itu: mana yang byte-nya masih utuh, mana yang sudah hilang.
