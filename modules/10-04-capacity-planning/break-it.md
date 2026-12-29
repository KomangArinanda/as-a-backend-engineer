# Break-it

Hanya di lab (`~/labs/track10/10-04`). Jalankan skill `preflight` (kategori
Break-it) dulu. Tugas mandiri harus sudah lolos review hasil. Jangan memberi
tahu mentee isi `rusak.sh`. Jelaskan dulu: break-it berarti sesuatu sengaja
dibuat bermasalah agar Anda berlatih mencari sebabnya.

## Skenario 1: "Rata-ratanya aman"
- **Prasyarat:** review hasil lolos.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  export POOL=20; nyala
  java -Xmx128m Beban.java serentak=10 detik=5 > /dev/null
  java -Xmx128m Beban.java serentak=10 detik=10
  ```
  Beri tahu mentee: "Laporan mingguan menulis rata-rata latency di bawah 100
  milidetik, jadi dinyatakan sehat. Namun pembeli mengeluh kadang halaman produk
  lambat sekali. Buktikan siapa yang benar dan cari sebabnya."
- **Gejala:** `rata_rata` sekitar 75 milidetik, `p50` sekitar 55, tetapi `p99`
  sekitar 1.000. Antrean 0, gagal 0.
- **Petunjuk 1 (penuntun):** Angka mana di keluaran yang menggambarkan pengguna
  yang paling lama menunggu?
- **Petunjuk 2 (arah):** `grep LAMBAT app.log`. Apa persamaan nomor produknya?
- **Akar masalah:** Produk bernomor kelipatan 50 (2 dari 100) menjalankan query
  sekitar 1 detik. Bagiannya terlalu kecil untuk mengubah rata-rata banyak,
  tetapi cukup besar untuk menguasai p99.
- **Perbaikan benar:** perbaiki pekerjaan untuk produk yang lambat (di lab,
  kembalikan `ProdukService`), lalu pantau p99, bukan hanya rata-rata.
  ```
  bash rusak.sh pulih
  nyala
  java -Xmx128m Beban.java serentak=10 detik=5 > /dev/null
  java -Xmx128m Beban.java serentak=10 detik=10
  ```
  Hasil: `p99` turun ke kisaran 100 sampai 200 milidetik.
- **Pemulihan lab:**
  ```
  unset POOL; mati
  bash rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Angka apa yang harus ada di laporan mingguan?"

## Skenario 2: "Kapasitas kita turun"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 2
  export POOL=20; nyala
  java -Xmx128m Beban.java serentak=10 detik=5 > /dev/null
  java -Xmx128m Beban.java serentak=40 detik=10
  ```
  Beri tahu mentee: "Rekan tim menambahkan pemeriksaan jawaban ke alat uji. Hari
  ini hasilnya jauh di bawah kemarin, padahal aplikasi tidak diubah. Ia meminta
  pool diperbesar. Setujukah Anda?"
- **Gejala:** `throughput` sekitar 110 (tadinya ratusan lebih tinggi),
  `rata_rata` sekitar 350 milidetik, `antrean_puncak=0`, `cpu_generator` sekitar
  75 sampai 110% (jauh di atas biasanya).
- **Petunjuk 1 (penuntun):** Apakah ada yang mengantre di pool? Berapa koneksi
  yang dipakai?
- **Petunjuk 2 (arah):** Bandingkan latency menurut aplikasi dengan menurut
  generator. Aplikasi mencatatnya di sini; bagi `TOTAL_TIME` dengan `COUNT`:
  ```
  curl -s "localhost:59040/actuator/metrics/http.server.requests?tag=uri:/api/produk/%7Bid%7D"; echo
  ```
- **Akar masalah:** Generator beban menjadi bottleneck. Ia memeriksa jawaban satu
  per satu dengan menghabiskan satu CPU, dan waktu antre di generator ikut
  terhitung sebagai latency. Menurut aplikasi rata-ratanya hanya sekitar 60
  milidetik.
- **Perbaikan benar:** perbaiki alat ukurnya (di lab, kembalikan `Beban.java`),
  jangan mengubah aplikasi. Selalu periksa CPU generator dan bandingkan dengan
  waktu menurut server. Pada uji sungguhan, generator dijalankan di mesin lain.
  ```
  bash rusak.sh pulih
  java -Xmx128m Beban.java serentak=40 detik=10
  ```
  Hasil: throughput kembali ratusan per detik.
- **Pemulihan lab:**
  ```
  unset POOL; mati
  bash rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Bukti apa yang Anda minta sebelum mempercayai hasil
  uji beban?"
