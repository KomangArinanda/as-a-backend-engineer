# K5. CDN dan shared cache [B]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** CDN adalah shared cache di banyak lokasi dekat pengguna; server asal (origin) hanya melayani yang tidak ada atau sudah basi di sana.
- **Mekanisme:** Pengguna diarahkan ke edge terdekat. Edge mencari salinan menurut cache key (umumnya host, path, dan query). `HIT` dijawab dari edge, `MISS` atau `EXPIRED` diambil dari origin lalu disimpan menurut aturan kesegaran. Salinan basi bisa dipakai saat origin gagal bila diizinkan.
- **Analogi:** Gudang cabang dekat pembeli; pabrik hanya mengirim ketika stok cabang habis atau kedaluwarsa.
- **Salah kaprah umum:** (1) "CDN mempercepat semua request." Response pribadi atau yang selalu berubah tetap ke origin. (2) "Deploy baru otomatis mengganti salinan." Salinan bertahan sampai basi, di-purge, atau URL-nya berubah.
- **Pendalaman:** [S] Purge, origin shield, anycast. [B] Edge compute.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Hit ratio CDN turun dari 90% menjadi 5% sesudah tim pemasaran menambahkan parameter pelacak unik pada setiap tautan gambar. Jelaskan dan perbaiki.
- **Pertanyaan varian:** Bagaimana bila ribuan salinan populer basi pada detik yang sama dan origin tumbang?
- **Kriteria tuntas:** Query ikut cache key sehingga tiap URL dianggap objek baru; keluarkan parameter pelacak dari cache key (atau jangan pasang pada aset). Varian: gabungkan permintaan yang sama ke origin (request coalescing, `proxy_cache_lock`), sajikan basi sambil memperbarui, atau sebar TTL.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kedua aplikasi dimatikan. Apa yang terjadi pada file statis yang sudah pernah diminta, dan pada `/api/produk/1`?
- **Perintah:**
  ```
  cd ~/labs/track8/8-02
  sed -i '1i proxy_cache_path /var/cache/nginx/toko keys_zone=toko:1m max_size=10m;' nginx/conf.d/toko.conf
  sed -i 's|    location / {|    location /statis/ {\n        proxy_pass http://aplikasi;\n        proxy_cache toko;\n        proxy_cache_valid 200 10s;\n        proxy_cache_use_stale error timeout http_502 http_503 http_504;\n        add_header X-Cache $upstream_cache_status;\n    }\n&|' nginx/conf.d/toko.conf
  muat
  h() { curl -s -D - -o /dev/null "$@" | tr -d '\r' | grep -iE '^(HTTP|x-cache)' | tr '\n' ' '; echo; }
  h $G/statis/app.css; h $G/statis/app.css; h "$G/statis/app.css?v=2"
  sleep 11; h $G/statis/app.css
  curl -s -X POST http://127.0.0.1:58820/admin/mati; curl -s -X POST http://127.0.0.1:58821/admin/mati
  sleep 12; h $G/statis/app.css; h $G/api/produk/1
  docker compose up -d --force-recreate app1 app2 && siap && muat
  ```
- **Hasil diharapkan:** `MISS`, `HIT`, `MISS` (query berbeda), sesudah 11 detik `EXPIRED`; dengan kedua aplikasi mati file statis `200` dengan `STALE`, sedangkan `/api/produk/1` `502`.
- **Gerbang 2:** Minta mentee menjelaskan arti tiap nilai `X-Cache` yang muncul.
