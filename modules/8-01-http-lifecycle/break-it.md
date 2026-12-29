# Break-it

Hanya di lab (laptop atau VPS). Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas
mandiri sudah lolos review hasil dan fungsi bantu terdefinisi. Jangan beri tahu mentee isi `rusak.sh`
sebelum ia mendiagnosis.

## Skenario 1: "Aplikasi terasa lambat bagi pelanggan yang jauh"
- **Prasyarat:** lab berjalan dan `siap` berhasil.
- **Sabotase (perintah):**
  ```
  jarak 50ms; beban
  sh $A/rusak.sh 1
  beban
  ```
  Beri tahu mentee: "Kode aplikasi tidak berubah dan log server tetap cepat. Mengapa waktunya naik?"
- **Gejala:** total `beban` naik dari kurang lebih 0.7 menjadi kurang lebih 1.6 detik.
- **Petunjuk 1 (penuntun):** Berapa yang dilaporkan `beban` sebagai koneksi baru, dan apa biaya satu koneksi?
- **Petunjuk 2 (arah):** Bandingkan `conn=` di `docker compose logs web --tail 10`, lalu periksa
  konfigurasi di folder `nginx/`.
- **Akar masalah:** `keepalive_timeout 0`: server menutup koneksi sesudah satu request, jadi tiap request
  membayar ulang TCP dan TLS (dua RTT tambahan).
- **Perbaikan benar:**
  ```
  echo 'keepalive_timeout 65s;' > nginx/lab/koneksi.conf
  docker compose exec -T web nginx -s reload; sleep 1
  beban
  ```
  Hasilnya `koneksi-baru=1`. **Bukan perbaikan:** menambah instance atau mempercepat query.
- **Pemulihan lab:**
  ```
  sh $A/rusak.sh pulih; dekat
  ```
- **Pertanyaan pencegahan:** "Metrik apa yang akan memperlihatkan hal ini sebelum pelanggan mengeluh?"

## Skenario 2: "Harga sudah diubah, pelanggan masih melihat harga lama"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  sh $A/rusak.sh 2
  k https://toko.lab/katalog/1; echo
  k -X PUT 'https://toko.lab/api/produk/1/harga?nilai=99000'; echo
  k https://toko.lab/katalog/1; echo
  ```
  Beri tahu mentee: "Database (di sini memori aplikasi) sudah benar. Buktikan dari mana harga lama datang."
- **Gejala:** `PUT` dan `/api/produk/1` menunjukkan `99000`, `/katalog/1` tetap harga lama.
- **Petunjuk 1 (penuntun):** Apakah request katalog yang kedua sampai ke aplikasi?
- **Petunjuk 2 (arah):** Bandingkan header response (`k -D - -o /dev/null <url>`) kedua URL.
- **Akar masalah:** response dibalas `Cache-Control: public, max-age=300` (dari environment container
  `app`), jadi shared cache boleh menjawab lima menit tanpa bertanya.
- **Perbaikan benar:** kembalikan nilai header, **lalu** bersihkan salinan yang sudah tersimpan.
  ```
  mv compose.override.yaml override.lama
  docker compose up -d app; docker compose exec -T web nginx -s reload; siap
  k -D - https://toko.lab/katalog/1; echo
  docker compose up -d --force-recreate web; siap
  k -X PUT 'https://toko.lab/api/produk/1/harga?nilai=97000'; echo
  k -D - https://toko.lab/katalog/1; echo
  ```
  Response pertama masih `HIT` dengan header lama. Sesudah cache dibuang (cache Nginx di lab ikut
  container), `x-cache: MISS` dan harga `97000`. **Bukan perbaikan:** hanya memperbaiki header.
- **Pemulihan lab:**
  ```
  sh $A/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Response mana yang boleh basi, berapa lama, dan bagaimana Anda membuangnya?"
