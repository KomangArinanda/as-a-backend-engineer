# K5. Domain dan DNS [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** domain adalah nama yang Anda sewa; record DNS memetakan nama itu ke alamat IP server. Nginx lalu memilih situs berdasarkan nama yang dikirim di header `Host`.
- **Mekanisme:** komputer bertanya ke resolver, resolver bertanya ke authoritative server, jawaban disimpan selama TTL. `server_name` mencocokkan nama di Nginx.
- **Analogi:** buku kontak: nama ke nomor. Berbeda dengan buku kontak pribadi, salinannya tersebar dan diperbarui sendiri-sendiri.
- **Contoh konkret:** record `A` `@ -> 203.0.113.10` dan `www -> 203.0.113.10`.
- **Salah kaprah umum:** "membeli domain sama dengan menyewa server"; "perubahan DNS langsung terlihat semua orang"; "`www` otomatis ikut".
- **Pendalaman:** [S] `CNAME`, `AAAA`. [B] `dig +trace`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** teman berkata, "Domainnya sudah saya arahkan ke `203.0.113.5:8620`, kok tidak bisa?" Apa yang keliru, dan siapa yang seharusnya mengurus angka 8620 itu?
- **Pertanyaan varian:** `curl` ke alamat IP berhasil, tetapi ke domain muncul `Could not resolve host`. Apa yang Anda periksa, dan apa yang tidak perlu disentuh dulu?
- **Kriteria tuntas:** record A hanya berisi alamat IP; port ditentukan klien (80/443 bawaan) dan reverse proxy yang meneruskan ke port aplikasi. Varian: record DNS dan penyebarannya; aplikasi dan firewall belum perlu disentuh.
- **Jawaban keliru yang lazim:** "tambahkan titik dua di record".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** dari container proxy, `nslookup app` menghasilkan alamat apa? Samakah dengan alamat yang Anda pakai untuk membuka situs latihan?
- **Perintah:**
  ```
  cd ~/labs/deploy-vps/latihan
  docker compose exec proxy nslookup app
  getent hosts example.com
  curl --resolve latihan.test:8620:127.0.0.1 http://latihan.test:8620/
  ```
  `getent` tidak ada di macOS; gunakan `nslookup example.com`. `--resolve` berarti "untuk perintah ini saja, anggap nama ini beralamat di sini".
- **Hasil diharapkan:** `nslookup` menampilkan alamat privat jaringan Docker (bukan `127.0.0.1`); `example.com` menampilkan alamat publik; `curl` menjawab `Halo dari aplikasi`.
- **Gerbang 2:** nama bisa dijawab berbeda tergantung siapa yang ditanya. TODO(verify): pembuatan record pada penyedia domain dan lama penyebarannya.
