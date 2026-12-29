# Break-it

Hanya di lab (`~/labs/track9/9-06`). Jalankan skill `preflight` (kategori
Break-it) dulu. Tugas mandiri harus sudah lolos review hasil. Jangan memberi
tahu mentee isi `rusak.sh`. Jelaskan dulu: break-it berarti sesuatu sengaja
dibuat bermasalah agar Anda berlatih mencari sebabnya.

## Skenario 1: Menu ikut mati
- **Prasyarat:** review hasil lolos.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  nyala
  python3 beban.py /api/bayar 40 10 > bayar.txt & BP=$!
  sleep 1
  python3 beban.py /api/produk 20 5
  wait $BP; cat bayar.txt
  ```
  Beri tahu mentee: "Saat banyak orang membayar, daftar menu ikut gagal, padahal
  menu tidak berhubungan dengan pembayaran. Cari penyebabnya."
- **Gejala:** `produk` banyak `500` (di mesin uji 14 dari 20). Pembayaran sendiri
  berhasil semua. Angka mentee bisa berbeda.
- **Petunjuk 1 (penuntun):** Menu dan pembayaran berbagi apa? Baca angka di pesan
  `Connection is not available`.
- **Petunjuk 2 (arah):** Cari `Apparent connection leak` di `a.log`. Method mana
  yang meminjam, dan apa yang ia lakukan selama memegang koneksi?
- **Akar masalah:** Seluruh method pembayaran menjadi satu transaksi, termasuk
  panggilan ke layanan luar yang lambat. Koneksi dipinjam sejak transaksi mulai
  dan baru kembali saat selesai, sehingga 10 pembayaran menahan seluruh pool.
- **Perbaikan benar:** panggil layanan luar di luar transaksi; transaksi hanya
  membungkus pekerjaan database.
  ```
  cp .cadangan/BayarService.java src/main/java/lab/idp/kasir/
  nyala
  ```
  Ulangi beban: `produk` `sukses=20 gagal=0`. Memperbesar pool atau timeout hanya
  menunda kegagalan. Catatan: di lab, data ditulis sesudah penagihan; sistem
  nyata memerlukan status "menunggu" agar kegagalan di tengah bisa dilacak.
- **Pemulihan lab:**
  ```
  mati
  bash rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Metrik atau peringatan apa yang memberi tahu ini
  sebelum menu gagal?"

## Skenario 2: Instance kedua tidak mau menyala
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 2
  nyala2
  ```
  Beri tahu mentee: "Rekan tim 'menyetel' konfigurasi agar lebih cepat. Satu
  instance baik-baik saja, instance kedua gagal. Cari penyebabnya."
- **Gejala:** `instance A siap`, lalu `gagal start, lihat b.log`. Instance A
  tetap melayani.
- **Petunjuk 1 (penuntun):** Baca baris `Caused by` terakhir di `b.log`. Siapa
  yang menolak, aplikasi atau database?
- **Petunjuk 2 (arah):** Hitung koneksi per `application_name` di
  `pg_stat_activity`, lalu bandingkan dengan `SHOW max_connections`.
- **Akar masalah:** Ukuran pool per instance dinaikkan menjadi 20. Instance A
  mengambil seluruh 17 koneksi yang boleh dipakai pengguna biasa.
- **Perbaikan benar:** tetapkan pool dari jatah: instance terbanyak x pool,
  ditambah cadangan, tidak melewati batas.
  ```
  cp .cadangan/application.properties src/main/resources/
  export POOL=<jatah per instance>; nyala2
  ```
  Hasil: kedua instance siap. Menaikkan `max_connections` tanpa menghitung
  memori database hanya memindahkan masalah.
- **Pemulihan lab:**
  ```
  unset POOL; mati
  bash rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Siapa yang harus tahu jumlah instance paling banyak
  sebelum ukuran pool diubah?"
