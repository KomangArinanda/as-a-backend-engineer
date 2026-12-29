# K3. WebSocket [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** WebSocket adalah satu sambungan yang tetap terbuka, tempat client dan server sama-sama boleh mengirim pesan kapan saja.
- **Mekanisme:** Client mengirim request HTTP biasa yang berisi permintaan ganti aturan bicara (`Upgrade: websocket`). Server yang setuju menjawab status `101`. Sesudah itu sambungan yang sama tidak lagi memakai request dan response; kedua pihak bertukar pesan kecil yang disebut frame. Server memeriksa header `Origin`, yaitu alamat halaman web yang membuka sambungan, agar halaman asing ditolak.
- **Analogi:** Telepon: diawali panggilan yang harus diangkat, lalu kedua pihak bebas berbicara.
- **Salah kaprah umum:** (1) "WebSocket selalu lebih baik daripada SSE." Bila client hanya mendengar, SSE lebih sederhana. (2) "Proxy otomatis meneruskan `Upgrade`." Nginx perlu diberi tahu.
- **Pendalaman:** [S] `ws://` tidak terenkripsi, `wss://` terenkripsi. [B] Mengirim ke satu sesi dari dua thread bersamaan perlu dibungkus `ConcurrentWebSocketSessionDecorator`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda membuat permainan tebak kata: pemain mengirim tebakan dan langsung melihat tebakan pemain lain. Cara mana yang Anda pilih, dan apa yang repot bila memakai SSE saja?
- **Pertanyaan varian:** Bagaimana bila pemain hanya menonton?
- **Kriteria tuntas:** WebSocket, karena pesan mengalir dua arah dan sering. Dengan SSE, tiap tebakan harus dikirim lewat request terpisah. Untuk penonton, SSE cukup.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Alamat `/ws/gema` mengulang pesan Anda. Apakah ia akan bekerja sama baiknya lewat Nginx latihan (`58844`) yang belum diatur khusus?
- **Perintah:**
  ```
  cd ~/labs/track8/8-04
  J='-H Connection:Upgrade -H Upgrade:websocket -H Sec-WebSocket-Version:13 -H Sec-WebSocket-Key:dGhlIHNhbXBsZSBub25jZQ=='
  curl -s -i -N --max-time 2 $J $D/ws/gema | head -1
  klien gema ws://127.0.0.1:58840/ws/gema halo
  curl -s -i -N --max-time 2 $J $L/ws/gema | head -1
  sed -i.bak 's|    location / {|    location /ws/ {\n        proxy_http_version 1.1;\n        proxy_set_header Host $host;\n        proxy_set_header Upgrade $http_upgrade;\n        proxy_set_header Connection "upgrade";\n        proxy_pass http://aplikasi;\n    }\n&|' nginx/conf.d/latihan.conf
  muat
  klien gema ws://127.0.0.1:58844/ws/gema halo
  cp $A/nginx/conf.d/latihan.conf nginx/conf.d/ && muat
  ```
- **Hasil diharapkan:** Langsung ke aplikasi: `HTTP/1.1 101` lalu `gema: halo`. Lewat Nginx latihan sebelum diubah: `HTTP/1.1 400`. Sesudah diubah: `gema: halo`. Kunci `Sec-WebSocket-Key` di atas adalah contoh; `curl` hanya dipakai untuk melihat jawaban pembukaan. TODO(verify): `sed` di macOS.
- **Gerbang 2:** Minta mentee menjelaskan arti `101` dengan katanya sendiri.
