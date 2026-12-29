# K3. Rolling dan blue-green [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Dengan satu instance, mengganti versi selalu berarti ada jeda tanpa pelayan.
- **Inti:** Sediakan lebih dari satu instance di belakang load balancer, lalu ganti tanpa pernah mengosongkan.
  *Rolling* mengganti satu per satu. *Blue-green* menyiapkan satu set baru lengkap, lalu memindahkan arus.
- **Istilah:** *upstream* (daftar instance tujuan di Nginx), *drain* (berhenti mengirim request baru ke satu
  instance), *reload* (Nginx membaca ulang pengaturan tanpa berhenti).
- **Analogi:** Mengganti kasir satu loket demi satu (rolling), atau membuka deretan loket baru lalu memindahkan
  antrean (blue-green). Analogi berhenti di sini: kedua versi membaca database yang sama.
- **Mekanisme (rolling):**
  1. Drain: tandai `down`, reload.
  2. Hentikan dengan sopan.
  3. Nyalakan versi baru, tunggu readiness.
  4. Masukkan lagi, reload. Ulangi untuk instance berikutnya.
- **Perbandingan:** rolling hemat sumber daya, tetapi dua versi hidup bersamaan selama deploy; blue-green butuh
  kapasitas dua kali, tetapi kembali ke versi lama cepat. Keduanya tetap butuh tabel yang cocok untuk dua versi.
- **Salah kaprah umum:** "Semua instance diganti sekaligus supaya cepat." "Blue-green membuat database aman."
- **Rangkuman:** selalu sisakan pelayan; drain sebelum berhenti; tunggu siap sebelum mengembalikan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Ada 6 instance, diganti satu per satu, dan tiap instance butuh 40 detik sampai siap. Kurang
  lebih berapa lama deploy, dan pada detik ke-60 berapa instance yang sudah versi baru dan siap?
- **Pertanyaan varian:** Server hanya muat 3 instance, sedangkan aplikasi butuh 2 instance untuk menahan beban.
  Bisakah blue-green? Bagaimana dengan rolling?
- **Kriteria tuntas:** kurang lebih 240 detik; 1 sudah siap (yang kedua sedang diganti). Varian: blue-green butuh
  4, tidak muat; rolling bisa dengan menambah satu instance baru dulu, baru mengurangi yang lama.
- **Jawaban keliru yang lazim:** "Matikan semua dulu."

## Hands-on
- **Persiapan penjelasan:** Kedua instance di sini sama-sama versi 1, sehingga `port` menunjukkan siapa yang
  menjawab. Anggap `59020` sebagai "blue" dan `59021` sebagai "green".
- **Prediksi** (tanyakan): Bila green ditandai `down`, siapa yang menjawab tiga request berikutnya?
- **Perintah:**
  ```
  nyala; atur 59021 down
  for i in 1 2 3; do curl -s localhost:59028/api/produk/1; echo; done
  atur 59021 aktif; atur 59020 down
  for i in 1 2 3; do curl -s localhost:59028/api/produk/1; echo; done
  atur 59020 aktif
  docker compose logs nginx | tail -3
  ```
- **Hasil diharapkan:** tiga jawaban `"port":59020`, lalu tiga jawaban `"port":59021`; log Nginx menulis
  `instance=127.0.0.1:...` untuk tiap request.
- **Gerbang 2:** Memindahkan arus hanya mengubah daftar tujuan; pengguna tetap memakai alamat yang sama.
