# K1. Graceful shutdown [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Aplikasi dimatikan untuk diperbarui, padahal masih ada orang yang menunggu jawaban.
- **Inti:** *Graceful shutdown* adalah berhenti dengan sopan: tidak menerima request baru, menyelesaikan yang
  sedang berjalan, baru keluar.
- **Istilah:** *sinyal* (pesan singkat dari sistem operasi kepada proses), `SIGTERM` (permintaan berhenti),
  `SIGKILL` / `kill -9` (dimatikan paksa, tanpa bisa ditolak), *request in-flight* (sedang dikerjakan).
- **Analogi:** Warung yang menurunkan setengah pintu: tidak menerima tamu baru, tetapi tamu di dalam dilayani
  sampai selesai. Analogi berhenti di sini: program punya batas waktu tegas untuk menunggu.
- **Mekanisme:**
  1. `kill` mengirim `SIGTERM`.
  2. Aplikasi menutup pintu masuk, sehingga sambungan baru ditolak.
  3. Request yang sedang berjalan diteruskan sampai selesai.
  4. Bila melebihi `spring.lifecycle.timeout-per-shutdown-phase`, sisanya diputus.
  5. Pada seri referensi, graceful adalah pengaturan bawaan; `server.shutdown=immediate` mematikannya.
- **Salah kaprah umum:** "`kill` dan `kill -9` sama saja." "Graceful menunggu selamanya."
- **Rangkuman:** minta berhenti dengan `SIGTERM`; beri waktu lebih lama dari request terpanjang; `kill -9`
  membuang pekerjaan yang sedang berjalan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah aplikasi hanya punya satu instance, graceful shutdown menyala, dan batas waktunya cukup.
  Saat diperbarui, sebagian pengguna tetap mendapat galat. Mengapa, dan apa yang masih kurang?
- **Pertanyaan varian:** Aplikasi memakai graceful shutdown, tetapi skrip deploy mengirim `SIGTERM`, menunggu
  1 detik, lalu `kill -9`. Apakah request yang butuh 4 detik selamat?
- **Kriteria tuntas:** request yang baru datang selama berhenti dan menyala tidak ada yang menerima; perlu instance
  lain di belakang load balancer. Varian: tidak, `kill -9` mengakhiri masa tunggu.
- **Jawaban keliru yang lazim:** "Graceful sudah cukup untuk tanpa downtime."

## Hands-on
- **Persiapan penjelasan:** `--app.lama-proses=5s` membuat satu pesanan butuh 5 detik. `&` menjalankan perintah
  di latar belakang.
- **Prediksi** (tanyakan): Pesanan sedang diproses, lalu aplikasi diminta berhenti. Apa jawaban yang diterima
  pemesan? Bagaimana kalau dengan `kill -9`?
- **Perintah:**
  ```
  mati
  mulai 59020 rilis/toko-v1.jar --app.lama-proses=5s; tunggu_siap 59020
  curl -s -w ' %{http_code}\n' -X POST 'localhost:59020/api/pesanan?produk=1' & C=$!
  sleep 1; kill -TERM $(cat pid-59020); sleep 1; kode localhost:59020/api/produk/1; echo
  wait $C; hentikan 59020; grep -i graceful app-59020.log
  mulai 59020 rilis/toko-v1.jar --app.lama-proses=5s; tunggu_siap 59020
  curl -s -w ' %{http_code}\n' -X POST 'localhost:59020/api/pesanan?produk=1' & C=$!
  sleep 1; hentikan 59020 KILL; wait $C
  ```
- **Hasil diharapkan:** percobaan pertama: request baru mendapat `000`, pesanan lama tetap selesai dengan `200`,
  log memuat `Commencing graceful shutdown` dan `Graceful shutdown complete`. Percobaan kedua: `000`
  (bash juga bisa mencetak `Killed`).
- **Gerbang 2:** Sopan berarti yang sudah diterima tetap diselesaikan, sedangkan yang baru diarahkan ke tempat lain.
