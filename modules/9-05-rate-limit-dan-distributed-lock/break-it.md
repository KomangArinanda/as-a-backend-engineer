# Break-it

Hanya di lab (`~/labs/track9/9-05`). Jalankan skill `preflight` (kategori
Break-it) dulu. Tugas mandiri harus sudah lolos review hasil. Jangan memberi
tahu mentee isi `rusak.sh`. Jelaskan dulu: break-it berarti sesuatu sengaja
dibuat bermasalah agar Anda berlatih mencari sebabnya. Wajar bila sebabnya belum
langsung ditemukan.

## Skenario 1: Jatah yang bocor
- **Prasyarat:** review hasil lolos.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  nyala
  python3 tembak.py uji1
  ```
  Beri tahu mentee: "Rekan tim 'menyederhanakan' kode pembatas. Saat dicoba satu
  per satu semuanya tampak benar, tetapi jatah jebol ketika ramai. Cari
  penyebabnya."
- **Gejala:** Tidak ada error. `lolos` jauh di atas 10 (di mesin uji `lolos=50
  ditolak=0`). Request yang dikirim satu per satu tetap dibatasi dengan benar.
  Angka mentee bisa berbeda.
- **Petunjuk 1 (penuntun):** Ikuti dua request yang datang pada saat yang sama.
  Berapa sisa token yang dilihat masing-masing?
- **Petunjuk 2 (arah):** Buka `PembatasService.java`. Berapa kali ia berbicara
  dengan Redis untuk satu keputusan, dan siapa yang bisa menyela di antaranya?
- **Akar masalah:** Membaca, menghitung, lalu menulis dilakukan sebagai langkah
  terpisah. Banyak request membaca sisa token yang sama sebelum ada yang menulis,
  sehingga semuanya merasa masih punya jatah.
- **Perbaikan benar:** Kembalikan keputusan ke dalam satu script di Redis, yaitu
  `ember.lua` yang dipanggil `PembatasService` semula.
  ```
  cp .cadangan/PembatasService.java src/main/java/lab/idp/kuota/
  nyala
  python3 tembak.py uji2
  ```
  Hasil: `lolos=10 ditolak=40`. `synchronized` di Java tidak cukup karena hanya
  berlaku di satu instance. Memperkecil kapasitas juga tidak memperbaiki apa pun.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  nyala
  ```
- **Pertanyaan pencegahan:** "Pengujian seperti apa yang akan menangkap masalah
  ini sebelum dipakai pengguna?"

## Skenario 2: Rekap yang mundur
- **Prasyarat:** kode lab semula (`rekap` belum memakai `fence`), kedua instance
  jalan (`nyala`).
- **Sabotase (perintah):** Skrip menjalankan dua job dan menambah penjualan di
  antaranya.
  ```
  bash rusak.sh 2
  pm -c 'SELECT total, oleh FROM rekap'
  pm -c 'SELECT sum(jumlah) FROM penjualan'
  ```
  Beri tahu mentee: "Kedua job melaporkan sukses, padahal sudah ada lock. Tetapi
  rekap lebih kecil daripada penjualan. Cari penyebabnya."
- **Gejala:** Job kedua `disimpan` dengan `total` 120, job pertama juga
  `disimpan` dengan `total` 100. Rekap akhirnya `100`, jumlah penjualan `120`.
- **Petunjuk 1 (penuntun):** Urutkan kejadian dengan `grep -h token a.log b.log`.
  Kapan masing-masing membaca, dan kapan menulis?
- **Petunjuk 2 (arah):** Bandingkan lama job pertama dengan `lab.lock.ttl`.
- **Akar masalah:** Lock habis umurnya saat job pertama masih bekerja. Job kedua
  mendapat lock dan menulis hasil baru. Job pertama kemudian menimpanya dengan
  data lama. Database menerima tulisan dari siapa saja.
- **Perbaikan benar:** Database memeriksa nomor token. Di `RekapService.java`,
  ganti baris `jdbc.update` menjadi:
  ```
  int baris = jdbc.update("UPDATE rekap SET total = ?, oleh = ?, fence = ? WHERE id = 1 AND fence < ?", total, instance, token, token);
  ```
  Lalu:
  ```
  nyala
  bash rusak.sh 2
  pm -c 'SELECT total, oleh, fence FROM rekap'
  ```
  Hasil: job pertama `ditolak`, rekap `120 | 58951 | 2`. Memperpanjang TTL hanya
  membuat kejadian ini lebih jarang, dan lock milik instance yang mati menjadi
  lebih lama tertahan.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  mati
  ```
  Kode perbaikan boleh dipertahankan.
- **Pertanyaan pencegahan:** "Untuk job Anda, apa akibatnya bila dua salinan
  jalan bersamaan, dan siapa yang akan menolaknya?"
