# K2. IP Address dan localhost [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** IP address adalah nomor alamat sebuah komputer di jaringan (tepatnya alamat sebuah sambungan jaringannya). `127.0.0.1`, bernama `localhost`, selalu berarti komputer yang sedang dipakai itu sendiri.
- **Mekanisme:** Data dikirim menuju IP address tujuan. Alamat yang diawali `127.` tidak keluar ke jaringan (loopback). Alamat privat seperti `192.168.x.x` atau `10.x.x.x` hanya berlaku di dalam jaringan lokalnya.
- **Analogi:** IP address seperti alamat rumah; `localhost` seperti kata "rumah saya": artinya bergantung pada siapa yang mengucapkan. Analogi berhenti di sini: alamat komputer dapat berganti saat pindah jaringan.
- **Contoh konkret:** `curl http://127.0.0.1:58105/info` menghubungi server di komputer yang sama.
- **Salah kaprah umum:** (1) "`localhost` adalah nama komputer server." (2) "IP address komputer tidak pernah berubah."
- **Pendalaman:** [S] Ada dua bentuk alamat: IPv4 (`127.0.0.1`) dan IPv6 (loopback-nya `::1`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua laptop di dua rumah berbeda sama-sama beralamat `192.168.1.5`. Mengapa keduanya tidak bertabrakan, dan dapatkah salah satunya memakai alamat itu untuk menghubungi yang lain?
- **Pertanyaan varian:** Sebuah program memanggil `127.0.0.1` karena server ada di laptop yang sama. Besok server dipindahkan ke komputer lain di ruangan. Apa yang harus diubah dan mengapa?
- **Kriteria tuntas:** Alamat privat hanya berlaku di jaringan lokal masing-masing; dari rumahnya, alamat itu menunjuk perangkat di jaringan sendiri. Varian: ganti dengan alamat komputer baru, karena `127.0.0.1` tetap menunjuk komputer tempat program berjalan.
- **Jawaban keliru yang lazim:** "Alamat yang sama berarti komputer yang sama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila Anda memanggil nama `localhost` dengan `curl -v`, alamat apa saja yang dicoba?
- **Perintah:**
  ```
  curl -v http://localhost:58105/info
  ```
- **Hasil diharapkan:** Kurang lebih: `Trying [::1]:58105...`, `Connection refused`, lalu `Trying 127.0.0.1:58105...`, `Connected to localhost`, dan akhirnya `Perpustakaan buka pukul 08.00 sampai 16.00.` Urutannya bisa berbeda di komputer lain.
- **Gerbang 2:** Mentee menjelaskan bahwa satu nama dapat memiliki dua alamat loopback dan server latihan hanya menunggu di `127.0.0.1`.
