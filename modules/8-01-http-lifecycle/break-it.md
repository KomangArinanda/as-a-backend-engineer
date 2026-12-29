# Break-it

Di bagian ini sesuatu sengaja dirusak, lalu Anda mencari sebabnya. Hanya di komputer lab. Mentor
menjalankan skill `preflight` (kategori Break-it) dulu, memastikan tugas mandiri sudah lolos review hasil
dan fungsi bantu sudah diketik. Jangan membuka `rusak.sh` sebelum selesai mendiagnosis.

## Skenario 1: "Menu lambat dibuka dari jauh"
- **Prasyarat:** lab menyala dan `siap` berhasil.
- **Sabotase (perintah):** baris pertama mengukur keadaan normal dengan jarak buatan.
  ```
  jarak 50ms; beban
  sh $A/rusak.sh 1
  beban
  ```
  Pertanyaan: "Program aplikasi tidak diubah dan tetap bekerja cepat. Mengapa 10 request jadi lebih lama?"
- **Gejala:** total `beban` naik dari kurang lebih 0.7 menjadi kurang lebih 1.6 detik.
- **Petunjuk 1 (penuntun):** Apa arti angka `koneksi-baru` pada kedua hasil, dan apa biaya satu koneksi?
- **Petunjuk 2 (arah):** Jalankan `docker compose logs web --no-log-prefix --tail 10`, baca `conn=` dan `ke=`.
  Pengaturan Nginx ada di folder `nginx/`.
- **Akar masalah:** `keepalive_timeout 0`: Nginx menutup koneksi sesudah satu request, sehingga tiap request
  membayar lagi TCP dan TLS (dua RTT tambahan).
- **Perbaikan benar:** baris pertama menulis ulang pengaturan, baris kedua meminta Nginx membacanya.
  ```
  echo 'keepalive_timeout 65s;' > nginx/lab/koneksi.conf
  docker compose exec -T web nginx -s reload; sleep 1
  beban
  ```
  Hasilnya `koneksi-baru=1`. **Bukan perbaikan:** menambah server atau mempercepat program.
- **Pemulihan lab:**
  ```
  sh $A/rusak.sh pulih; dekat
  ```
- **Pertanyaan pencegahan:** "Angka apa yang bisa Anda catat secara rutin supaya masalah ini ketahuan sebelum
  ada yang mengeluh?"

## Skenario 2: "Harga sudah diganti, layar masih menampilkan harga lama"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):** baca katalog, ganti harga, lalu baca katalog lagi.
  ```
  sh $A/rusak.sh 2
  k https://toko.lab/katalog/1; echo
  k -X PUT 'https://toko.lab/api/produk/1/harga?nilai=99000'; echo
  k https://toko.lab/katalog/1; echo
  ```
  Pertanyaan: "Aplikasi sudah menerima harga baru. Buktikan dari mana harga lama datang."
- **Gejala:** jawaban `PUT` menunjukkan `99000`, tetapi `/katalog/1` tetap harga lama.
- **Petunjuk 1 (penuntun):** Apakah request katalog yang kedua sampai ke aplikasi? Lihat catatan `app`.
- **Petunjuk 2 (arah):** Bandingkan header jawaban `/api/produk/1` dan `/katalog/1` dengan `k -D - -o /dev/null`
  diikuti alamatnya.
- **Akar masalah:** jawaban dikirim dengan `Cache-Control: public, max-age=300` (dari pengaturan container
  `app`), sehingga shared cache boleh menjawab selama lima menit tanpa bertanya.
- **Perbaikan benar:** kembalikan nilai header, **lalu** buang salinan yang sudah tersimpan. Kerjakan baris
  demi baris dan baca tiap hasil.
  ```
  mv compose.override.yaml override.lama
  docker compose up -d app; docker compose exec -T web nginx -s reload; siap
  k -D - https://toko.lab/katalog/1; echo
  docker compose up -d --force-recreate web; siap
  k -X PUT 'https://toko.lab/api/produk/1/harga?nilai=97000'; echo
  k -D - https://toko.lab/katalog/1; echo
  ```
  Baris 1 menyingkirkan pengaturan yang salah, baris 2 menyalakan ulang aplikasi. Baris 3 masih `HIT` (dari
  salinan) dengan header lama. Baris 4 membuat ulang Nginx, dan salinannya ikut hilang. Sesudahnya
  `x-cache: MISS` dan harga `97000`. **Bukan perbaikan:** hanya memperbaiki header.
- **Pemulihan lab:**
  ```
  sh $A/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Jawaban mana di aplikasi ini yang boleh basi, berapa lama, dan bagaimana
  salinannya dibuang?"
