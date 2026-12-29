# K4. Reverse proxy dengan Nginx [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** reverse proxy menerima semua request di port publik, lalu meneruskannya ke aplikasi (upstream) yang tidak terbuka ke luar, dan mengembalikan jawabannya.
- **Mekanisme:** ada dua sambungan terpisah: klien ke proxy, proxy ke aplikasi. `proxy_pass` menentukan tujuan; header `Host` dan `X-Forwarded-*` meneruskan keterangan request asli.
- **Analogi:** resepsionis. Berbeda dengan resepsionis manusia, proxy tidak memahami isi urusan, hanya aturan yang ditulis.
- **Contoh konkret:** `proxy_pass http://app:8080;`
- **Salah kaprah umum:** "502 berarti Nginx rusak"; "`localhost` di proxy selalu menunjuk aplikasi"; lupa memuat ulang konfigurasi.
- **Pendalaman:** [S] `client_max_body_size`, batas waktu. [B] load balancing.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** aplikasi mengirim email berisi link reset password, dan link itu berbunyi `http://app:8080/reset`. Alamat itu tidak bisa dibuka penerima. Bagian mana yang Anda curigai?
- **Pertanyaan varian:** proxy dimatikan sementara aplikasi tetap sehat. Apa yang dilihat pengunjung, dan apakah status code 502 muncul?
- **Kriteria tuntas:** aplikasi menyusun alamat dari `Host` yang diterimanya; proxy harus meneruskan `Host` asli (dan skema), atau aplikasi memakai alamat publik dari konfigurasi. Varian: sambungan gagal/ditolak; tidak ada 502 karena yang membuat 502 adalah proxy.
- **Jawaban keliru yang lazim:** "ganti port aplikasi".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `/info` dipanggil lewat proxy, lalu dipanggil langsung dari container proxy ke aplikasi. Apa bedanya pada baris `X-Forwarded-For`?
- **Perintah:**
  ```
  cd ~/labs/deploy-vps/latihan
  docker compose exec proxy nginx -t
  curl -H 'Host: latihan.test' http://127.0.0.1:8620/info
  docker compose exec proxy curl -sS http://app:8080/info
  docker compose logs --tail 3 proxy
  ```
- **Hasil diharapkan:** lewat proxy: `Host: latihan.test`, `X-Forwarded-For` berisi alamat klien, `X-Forwarded-Proto: http`; langsung: `Host: app:8080` dan kedua header `null`. Alamat IP berbeda tiap komputer.
- **Gerbang 2:** header itu tidak muncul sendiri; proxy yang menambahkannya. Aplikasi hanya boleh memercayainya bila request memang datang lewat proxy Anda.
