# Break-it

Hanya di lab (`~/labs/track10/10-01`). Jalankan skill `preflight` (kategori Break-it) dulu. Tugas mandiri harus
sudah lolos review hasil. Jangan memberi tahu mentee isi `rusak.sh`. Jelaskan dulu: break-it berarti sesuatu
sengaja dibuat bermasalah agar Anda berlatih mencari sebabnya. Wajar bila sebabnya belum langsung ditemukan.

## Skenario 1: Laporan rusak sesudah tim katalog merapikan tabel
- **Prasyarat:** review hasil lolos, sudah ada pesanan.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  nyala
  curl -s localhost:59010/api/produk/1; echo
  curl -s -w ' %{http_code}\n' localhost:59010/api/laporan
  ```
  Beri tahu mentee: "Rekan tim 'mempercepat' laporan. Di hari yang sama tim katalog merapikan nama kolom dan
  sudah menguji service mereka. Cari mengapa laporan rusak."
- **Gejala:** Halaman produk `200`, laporan `500`.
- **Petunjuk 1 (penuntun):** Service katalog sehat. Lalu dari mana laporan mengambil nama produk?
- **Petunjuk 2 (arah):** Baca galat di `toko.log`, lalu `LaporanController.java`. Ke database mana ia tersambung?
- **Akar masalah:** `toko` membaca tabel milik katalog secara langsung. Perubahan kolom, yang aman bagi API
  katalog, merusak pembaca yang tidak diketahui pemiliknya.
- **Perbaikan benar:** Kembali bertanya lewat API.
  ```
  cp .cadangan/LaporanController.java $T/pesanan/
  nyala
  curl -s -w ' %{http_code}\n' localhost:59010/api/laporan
  ```
  Hasil: laporan `200`, walau kolom di database masih bernama `judul`. Mengembalikan nama kolom hanya menunda
  kerusakan berikutnya.
- **Pemulihan lab:**
  ```
  mati
  bash rusak.sh pulih
  ```

## Skenario 2: Satu layanan lambat, semuanya diam
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 2
  nyala
  bash ramai.sh
  ```
  Beri tahu mentee: "Pengguna melapor seluruh aplikasi macet, termasuk halaman yang tidak memakai database.
  Cari sumbernya." Skrip ini berjalan hampir satu menit.
- **Gejala:** `halo: status 000, 10` detik lalu `produk: status 000, 45` detik. `000` berarti tidak ada jawaban.
- **Petunjuk 1 (penuntun):** `/api/halo` tidak memanggil siapa pun. Apa yang tetap ia butuhkan untuk dijawab?
- **Petunjuk 2 (arah):** Ikuti rantai: `toko` menunggu siapa, dan yang ditunggu sedang menunggu siapa? Periksa
  batas waktu di kedua `application.properties`.
- **Akar masalah:** Gudang lambat, sedangkan batas waktu di kedua pemanggil 60 detik. Empat thread tiap aplikasi
  habis untuk menunggu, sehingga request lain antre.
- **Perbaikan benar:** Batas pendek berlapis, lebih pendek di yang lebih dalam.
  ```
  sed -i.bak 's/^katalog.read-timeout=.*/katalog.read-timeout=2s/' toko/src/main/resources/application.properties
  sed -i.bak 's/^gudang.read-timeout=.*/gudang.read-timeout=800ms/' katalog/src/main/resources/application.properties
  nyala
  bash ramai.sh
  curl -s localhost:59010/api/produk/1; echo
  ```
  Hasil: `halo` dan `produk` `200` dalam kurang lebih 1 sampai 2 detik, `estimasiKirim` `belum diketahui`.
  Menambah thread hanya menunda habisnya.
- **Pemulihan lab:**
  ```
  mati
  bash rusak.sh pulih
  rm -f toko/src/main/resources/*.bak katalog/src/main/resources/*.bak
  ```

## Selesai modul
Matikan dan hapus database lab: `mati`, lalu `docker compose down -v` di folder lab.
