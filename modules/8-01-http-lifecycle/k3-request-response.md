# K3. Anatomi request dan response [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Request berisi method, target, header, dan body; response berisi status code, header, dan body. Status code adalah kontrak untuk klien dan perantara.
- **Mekanisme:** Kelas status: 2xx berhasil, 3xx perlu tindakan lain, 4xx request ditolak, 5xx server atau perantara gagal. GET, HEAD, PUT, dan DELETE idempotent (diulang, keadaan akhirnya sama); POST tidak dijamin. `502` berarti perantara tidak mendapat jawaban yang sah dari upstream; `504` berarti upstream terlambat.
- **Analogi:** Seperti surat: jenis permohonan, alamat, keterangan di amplop (header), isi (body). Balasannya berstempel hasil.
- **Salah kaprah umum:** (1) "`504` berarti operasi tidak terjadi." Upstream bisa selesai sesudah perantara menyerah. (2) "`404` dan `405` sama." `405` berarti sumbernya ada tetapi method tidak diizinkan.
- **Pendalaman:** [S] Content negotiation (`Accept`, `Content-Type`) dan `415`. [B] Problem Details (RFC 9457).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi mobile mengulang otomatis setiap request yang gagal sebanyak tiga kali. Di jaringan buruk muncul pesanan ganda, padahal server tidak mencatat error. Jelaskan dan rancang pencegahannya.
- **Pertanyaan varian:** Seorang pengguna sudah login lalu membuka data milik orang lain. `401` atau `403`, dan mengapa?
- **Kriteria tuntas:** Response hilang sesudah server memproses `POST`, lalu diulang; `POST` tidak idempotent. Ulang hanya yang aman, atau kirim penanda unik per pesanan yang dikenali server, atau periksa hasil sebelum mengulang; 4xx tidak diulang tanpa perubahan. Varian: `403`, identitas sudah diketahui tetapi tidak berhak; `401` untuk belum atau gagal autentikasi.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Status apa untuk `OPTIONS`, untuk `GET` yang hanya menerima `text/xml`, dan untuk `PUT` harga tanpa parameter `nilai`?
- **Perintah:**
  ```
  cd ~/labs/track8/8-01
  k -i https://toko.lab/api/produk/1; echo
  klien curl -sI http://toko.lab/api/produk/1
  k -o /dev/null -w '%{http_code}\n' https://toko.lab/api/produk/99
  k -i -X DELETE https://toko.lab/api/produk/1; echo
  k -o /dev/null -w '%{http_code}\n' -X PUT 'https://toko.lab/api/produk/1/harga?nilai=abc'
  k -o /dev/null -w '%{http_code}\n' https://toko.lab/salah-alamat
  k -o /dev/null -w '%{http_code} %{time_total}\n' 'https://toko.lab/api/lambat?ms=3000'
  sleep 2; docker compose logs app --no-log-prefix --tail 1
  k -i -X OPTIONS https://toko.lab/api/produk/1; echo
  k -o /dev/null -w '%{http_code}\n' -H 'Accept: text/xml' https://toko.lab/api/produk/1
  k -o /dev/null -w '%{http_code}\n' -X PUT https://toko.lab/api/produk/1/harga
  ```
- **Hasil diharapkan:** `200` dengan `content-type: application/json`; `301` dengan `Location: https://...`; `404`; `405` dengan `allow: GET`; `400`; `502`; `504` kurang lebih 2 detik; log aplikasi untuk request terakhir menulis `status=200` sekitar 3000 ms. Tiga perintah terakhir: `200` dengan header `allow`, lalu `406`, lalu `400`.
- **Gerbang 2:** Minta mentee menjelaskan mengapa klien melihat `504` padahal log aplikasi `200`.
