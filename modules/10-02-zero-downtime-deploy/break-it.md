# Break-it

Hanya di lab (`~/labs/track10/10-02`). Jalankan skill `preflight` (kategori Break-it) dulu. Tugas mandiri harus
sudah lolos review hasil. Jangan memberi tahu mentee isi `rusak.sh`. Jelaskan dulu: break-it berarti sesuatu
sengaja dibuat bermasalah agar Anda berlatih mencari sebabnya. Wajar bila sebabnya belum langsung ditemukan.

## Skenario 1: Deploy rutin, sebagian request gagal
- **Prasyarat:** review hasil lolos, terminal sudah memuat `. ./alat.sh`.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  export DB_NAME=rusak
  nyala
  python3 beban.py > beban.log & B=$!
  sleep 3; bash deploy.sh 59020 rilis/toko-rapikan.jar
  sleep 5; touch beban.stop; wait $B; cat beban.log
  ```
  Beri tahu mentee: "Rekan tim merapikan aplikasi dan meminta Anda memasangnya. Ia sudah mengujinya sendiri. Deploy
  baru setengah jalan, dan ada keluhan. Cari sebabnya sebelum melanjutkan." Skenario ini memakai database
  terpisah bernama `rusak`.
- **Gejala:** sebagian `gagal GET 500`; `ok rapi` dan `ok v1` bercampur.
- **Petunjuk 1 (penuntun):** Instance mana yang gagal: yang baru atau yang lama? Tanyakan langsung ke
  `localhost:59020` dan `localhost:59021`.
- **Petunjuk 2 (arah):** Cari `ERROR` di `app-59021.log`. Lalu lihat `flyway_schema_history` di database `rusak`.
- **Akar masalah:** Migration versi baru mengganti nama kolom `nama` menjadi `nama_produk` sekali jalan. Versi lama
  yang masih melayani tetap meminta `nama`. Rollback jar tidak menolong, karena tabelnya sudah berubah: coba
  `bash deploy.sh 59020 rilis/toko-v1.jar`, instance itu pun menjawab `500`.
- **Perbaikan benar:** Kembalikan kolom lama berdampingan dengan yang baru (expand), lalu baru deploy:
  ```
  pm -d rusak -q -c 'ALTER TABLE produk ADD COLUMN nama TEXT' -c 'UPDATE produk SET nama = nama_produk'
  sed -n '/^CREATE FUNCTION/,$p' v2/V2__tambah_nama_produk.sql | pm -d rusak -q
  for p in 59020 59021; do kode localhost:$p/api/produk/1; echo; done
  ```
  Hasil: `200` dua kali, dan deploy `rilis/toko-rapikan.jar` berikutnya berjalan dengan `gagal: 0`.
  Perubahan yang dibuat dengan tangan ini kemudian perlu ditulis sebagai migration.
- **Pemulihan lab:**
  ```
  unset DB_NAME
  bash rusak.sh pulih
  ```

## Skenario 2: Pesanan hilang setiap kali deploy
- **Prasyarat:** skenario 1 sudah dipulihkan, `deploy.sh` yang sama dengan tugas mandiri.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 2
  nyala
  python3 beban.py > beban.log & B=$!
  sleep 4; bash deploy.sh 59020 rilis/toko-v2.jar && bash deploy.sh 59021 rilis/toko-v2.jar
  sleep 4; touch beban.stop; wait $B; cat beban.log
  ```
  Beri tahu mentee: "Skrip deploy Anda tidak berubah, tetapi hari ini kasir melapor ada pesanan yang gagal setiap
  kali deploy. Cari sebabnya."
- **Gejala:** beberapa `gagal POST 502`; `GET` aman. Jumlahnya bisa berbeda.
- **Petunjuk 1 (penuntun):** Mengapa hanya pesanan, bukan halaman produk? Apa beda keduanya?
- **Petunjuk 2 (arah):** `docker compose logs nginx | grep prematurely`. Lalu cari pengaturan yang dibaca aplikasi
  selain yang ada di dalam jar: lihat isi folder lab, dan cari `graceful` di `app-59020.lama.log` sesudah satu
  kali deploy.
- **Akar masalah:** `config/application.properties` di folder lab berisi `server.shutdown=immediate`, sehingga
  instance mati saat pesanan (kini butuh 3 detik) masih berjalan. Nginx tidak mengulang `POST` yang sudah
  terkirim, karena bisa membuat pesanan ganda.
- **Perbaikan benar:** hapus baris itu, biarkan pesanan tetap lambat. Instance yang sedang berjalan masih memakai
  pengaturan lama, jadi nyalakan ulang dulu selagi tidak ada beban.
  ```
  sed -i.bak '/server.shutdown/d' config/application.properties
  nyala
  python3 beban.py > beban.log & B=$!
  sleep 4; bash deploy.sh 59020 rilis/toko-v2.jar && bash deploy.sh 59021 rilis/toko-v2.jar
  sleep 4; touch beban.stop; wait $B; cat beban.log
  ```
  Hasil: `gagal: 0`, walau pesanan tetap butuh 3 detik.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  ```

## Selesai modul
Matikan dan hapus database lab: `mati`, lalu `docker compose down -v` di folder lab.
