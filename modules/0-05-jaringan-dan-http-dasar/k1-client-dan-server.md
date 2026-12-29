# K1. Client dan Server [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Client adalah program yang meminta sesuatu. Server adalah program yang menunggu permintaan lalu menjawabnya. Keduanya peran dalam satu percakapan, bukan jenis mesin.
- **Mekanisme:** Server dinyalakan lebih dahulu dan menunggu. Client memulai dengan mengirim request (permintaan). Server mengirim response (jawaban), lalu kembali menunggu. Bila server tidak menyala, tidak ada yang menjawab.
- **Analogi:** Loket akademik yang buka dan mahasiswa yang datang bertanya. Analogi berhenti di sini: program server dapat melayani sangat banyak client dalam waktu singkat.
- **Contoh konkret:** `java ServerKampus` adalah server; `curl` dan browser adalah client.
- **Salah kaprah umum:** (1) "Server itu pasti komputer besar di ruang khusus." Laptop pun dapat menjalankan program server. (2) "Server mengirim data sendiri ke client." Pada bentuk dasar HTTP, client yang memulai.
- **Pendalaman:** [S] Kata "server" juga sering dipakai untuk komputer yang tugasnya menjalankan program server.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dalam sebuah gim, laptop Anda menjalankan program "ruang permainan" sekaligus program gimnya, sedangkan laptop teman hanya menjalankan program gim. Program mana yang client dan mana yang server, dan apa akibatnya bila ruang permainan ditutup?
- **Pertanyaan varian:** Laptop mahasiswa mengirim dokumen ke printer jaringan di lab. Siapa client, siapa yang berperan sebagai server, dan apa yang terjadi bila printer dimatikan?
- **Kriteria tuntas:** Ruang permainan adalah server; kedua program gim adalah client, termasuk yang satu laptop dengan server. Bila ditutup, permintaan kedua client tidak terjawab. Varian: laptop client; program di printer berperan server; bila mati, permintaan tidak terjawab.
- **Jawaban keliru yang lazim:** "Laptop saya server, jadi gim saya bukan client."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Server sudah menyala dan belum ada yang memanggil. Sesudah satu kali `curl`, apa yang berubah di Terminal A, dan apakah prompt-nya kembali?
- **Perintah:**
  ```
  # Terminal A
  java ServerKampus
  # Terminal B
  curl http://127.0.0.1:58105/
  ```
- **Hasil diharapkan:** Terminal A: `Server menyala di 127.0.0.1 port 58105. Tekan Ctrl+C untuk berhenti.` lalu `GET / -> 200`; prompt belum kembali. Terminal B: `Halo dari Server Kampus!`.
- **Gerbang 2:** Mentee menunjuk client dan server pada kedua terminal dan menjelaskan mengapa server belum selesai.
