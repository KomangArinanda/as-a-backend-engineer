# K4. API gateway: routing, header, batas [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Setiap ruang di gedung memeriksa tamunya sendiri. Ada yang lupa, ada yang aturannya berbeda.
- **Inti:** Satu pintu masuk yang menerapkan aturan sebelum request sampai ke aplikasi disebut API gateway.
- **Istilah baru:** API gateway, routing, header; rate limit, burst, spoofing.
- **Mekanisme:** Routing memilih tujuan dari path. Header yang dipercaya aplikasi harus ditulis ulang oleh gateway, karena klien bisa menulis apa saja. Batas ukuran (`413`), laju (`429`), dan waktu (`504`) menolak lebih awal supaya aplikasi tidak terbebani.
- **Analogi:** Meja satpam di lobi. Analogi berhenti bila ada pintu belakang: aturan gateway tidak berlaku bagi request yang tidak melewatinya.
- **Salah kaprah umum:** (1) "Sudah lewat gateway, berarti header benar." Hanya yang ditulis ulang gateway. (2) "Batas laju berlaku di semua tempat." Hitungannya milik satu Nginx.
- **Pendalaman:** [S] `$proxy_add_x_forwarded_for`. [B] Service mesh.

## Cek pemahaman (gerbang 1)
Ajukan sesudah penjelasan. Jangan bacakan kriteria tuntas.
- **Pertanyaan:** Gateway memakai `rate=1r/s` dan `burst=2 nodelay` per alamat. Tiga puluh mahasiswa di satu Wi-Fi (satu alamat) menekan tombol "kirim ulasan" pada detik yang sama. Berapa kurang lebih yang berhasil, mengapa, dan apa usul Anda?
- **Pertanyaan varian:** Seseorang mengirim 1 ulasan per detik dari 30 alamat berbeda. Apakah batas itu menahannya?
- **Kriteria tuntas:** Sekitar 3 berhasil (1 sesuai laju, 2 cadangan) dan 27 mendapat `429`, karena alamat bukan orang. Usul yang masuk akal: menghitung per akun yang sudah login, atau melonggarkan batas per alamat. Varian: tidak, tiap alamat punya hitungan sendiri.

## Hands-on
- **Sebelum mulai:** `-H 'Nama: nilai'` menambahkan header pada request. Alamat `$G/api/info` membalas header yang diterima aplikasi.
- **Prediksi (pertanyaan ke mentee):** Klien menulis header `X-User: admin`. Apa yang diterima aplikasi dengan konfigurasi sekarang?
- **Perintah 1, coba memalsukan.**
  ```
  cd ~/labs/track8/8-02
  curl -s -H 'X-User: admin' -H 'X-Forwarded-For: 1.2.3.4' $G/api/info; echo
  ```
- **Perintah 2, pasang aturan.** Baca berkas latihan blok demi blok sebelum menyalinnya.
  ```
  cat $A/latihan/k4-toko.conf
  cp $A/latihan/k4-toko.conf nginx/conf.d/toko.conf
  muat
  ```
- **Perintah 3, ulangi pemalsuan, lalu coba alamat baru dan alat pengelolaan.** `-w '%{http_code}\n'` mencetak status code saja.
  ```
  curl -s -H 'X-User: admin' -H 'X-Forwarded-For: 1.2.3.4' $G/api/info; echo
  curl -s $G/v1/produk/7; echo
  curl -s -o /dev/null -w '%{http_code}\n' -X POST "$G/admin/tunda?ms=0"
  ```
- **Perintah 4, kirim isi yang terlalu besar.** Bagian sebelum `curl` membuat 2000 huruf `a`, lalu tanda `|` menyerahkannya ke `curl` sebagai isi request.
  ```
  head -c 2000 /dev/zero | tr '\0' a | curl -s -o /dev/null -w '%{http_code}\n' -H 'Content-Type: text/plain' --data-binary @- $G/api/ulasan
  ```
- **Perintah 5, kirim delapan ulasan beruntun.** `for` mengulang perintah delapan kali.
  ```
  sleep 3; for i in $(seq 8); do curl -s -o /dev/null -w '%{http_code} ' -H 'Content-Type: text/plain' -d bagus $G/api/ulasan; done; echo
  docker compose logs web --no-log-prefix --tail 2
  ```
- **Hasil diharapkan:** Awalnya `"X-User":"admin"` dan `"X-Forwarded-For":"1.2.3.4"`. Sesudahnya `X-User` `null` dan alamat palsu diganti. `/v1/produk/7` memberi produk `7`; lalu `404`, `413`, dan kurang lebih `200 200 200 429 429 429 429 429`. Catatan `429` memuat `upstream=-`.
- **Gerbang 2:** Minta mentee menjelaskan arti `upstream=-`.
