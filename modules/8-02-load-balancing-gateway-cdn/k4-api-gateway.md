# K4. API gateway: routing, header, batas [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** API gateway adalah satu pintu masuk yang menerapkan aturan lintas layanan sebelum request sampai ke aplikasi.
- **Mekanisme:** Routing memilih tujuan dari host, path, atau method, dan bisa menulis ulang path. Header yang dipercaya aplikasi diisi atau dihapus oleh gateway, bukan diteruskan dari klien. Batas ukuran body, laju request, dan timeout menolak lebih awal (`413`, `429`, `504`).
- **Analogi:** Seperti meja satpam gedung: mengarahkan tamu, memberi kartu identitas, dan menolak yang membawa terlalu banyak.
- **Salah kaprah umum:** (1) "Sudah lewat gateway, jadi header pasti benar." Hanya yang ditimpa gateway, dan hanya jika aplikasi tidak bisa dicapai langsung. (2) "Rate limit di gateway berlaku global." Hitungan Nginx ada di memori satu instance Nginx.
- **Pendalaman:** [S] Autentikasi di gateway, `$proxy_add_x_forwarded_for` untuk rantai proxy tepercaya. [B] Gateway khusus dan service mesh.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sesudah gateway membatasi 10 request per detik per IP, satu kantor berisi ratusan karyawan terus mendapat `429`, sedangkan penyerang dengan banyak IP tetap lolos. Rancang ulang batasnya.
- **Pertanyaan varian:** Endpoint ekspor butuh 40 detik, gateway memutus di 5 detik. Apa pilihan Anda?
- **Kriteria tuntas:** IP bukan identitas (NAT); batasi per akun atau API key untuk yang terautentikasi, batas IP longgar sebagai lapisan luar, batas ketat per endpoint mahal. Varian: ubah jadi pekerjaan async, atau timeout khusus untuk location itu saja; jangan menaikkan semua timeout.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Klien mengirim header `X-User: admin`. Apa yang diterima aplikasi dengan konfigurasi sekarang?
- **Perintah:**
  ```
  cd ~/labs/track8/8-02
  curl -s -H 'X-User: admin' -H 'X-Forwarded-For: 1.2.3.4' $G/api/info; echo
  sed -i '1i limit_req_zone $binary_remote_addr zone=tulis:1m rate=1r/s;' nginx/conf.d/toko.conf
  sed -i 's|    location / {|    proxy_set_header X-User "";\n    proxy_set_header X-Forwarded-For $remote_addr;\n    location /v1/produk/ { proxy_pass http://aplikasi/api/produk/; }\n    location /admin/ { return 404; }\n    location = /api/ulasan {\n        client_max_body_size 1k;\n        limit_req zone=tulis burst=2 nodelay;\n        limit_req_status 429;\n        proxy_pass http://aplikasi;\n    }\n&|' nginx/conf.d/toko.conf
  muat
  curl -s -H 'X-User: admin' -H 'X-Forwarded-For: 1.2.3.4' $G/api/info; echo
  curl -s $G/v1/produk/7; echo
  curl -s -o /dev/null -w '%{http_code}\n' -X POST "$G/admin/tunda?ms=0"
  head -c 2000 /dev/zero | tr '\0' a | curl -s -o /dev/null -w '%{http_code}\n' -H 'Content-Type: text/plain' --data-binary @- $G/api/ulasan
  sleep 3; for i in $(seq 8); do curl -s -o /dev/null -w '%{http_code} ' -H 'Content-Type: text/plain' -d bagus $G/api/ulasan; done; echo
  docker compose logs web --no-log-prefix --tail 2
  ```
- **Hasil diharapkan:** Awalnya `"X-User":"admin"` dan `"X-Forwarded-For":"1.2.3.4"`. Sesudahnya `X-User` `null` dan `X-Forwarded-For` alamat jaringan Docker. `/v1/produk/7` mengembalikan produk `7`; `404`; `413`; lalu kurang lebih `200 200 200 429 429 429 429 429`; log `429` memuat `upstream=-`.
- **Gerbang 2:** Minta mentee menjelaskan arti `upstream=-` pada baris `429`.
