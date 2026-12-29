# Break-it

Hanya di lab (laptop atau VPS). Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas
mandiri sudah lolos review hasil dan fungsi bantu terdefinisi. Jangan beri tahu mentee isi `rusak.sh`
sebelum ia mendiagnosis. `rusak.sh` menyimpan konfigurasi mentee di `cadangan/`; `pulih` mengembalikannya.

## Skenario 1: "Status pesanan macet di layar pelanggan"
- **Prasyarat:** lab berjalan, `klien uji` lolos.
- **Sabotase (perintah):**
  ```
  sh $A/rusak.sh 1
  ( sleep 1; curl -s -o /dev/null -X POST "$G/api/pesanan/1/status?s=DIKIRIM" ) &
  klien pantau $G/api/pesanan/1/alir 10
  ```
  Beri tahu mentee: "Tim operasional mengganti konfigurasi server depan. Pelanggan bilang layarnya diam."
- **Gejala:** tidak ada satu baris kabar pun; hanya `<putus>` berulang tiap beberapa detik.
- **Petunjuk 1 (penuntun):** Bandingkan dengan `klien pantau $D/api/pesanan/1/alir 10`, yang tidak lewat
  Nginx. Di bagian mana kabarnya hilang?
- **Petunjuk 2 (arah):** `docker compose logs web --tail 10` dan baca `nginx/conf.d/toko.conf`. Cari setelan
  tentang menahan response dan tentang batas diam.
- **Akar masalah:** dua hal. Nginx menahan response (buffering, sehingga kabar tidak diteruskan), dan batas
  diam 2 detik lebih pendek daripada jarak heartbeat, sehingga sambungan diputus.
- **Perbaikan benar:**
  ```
  sed -i.bak 's/proxy_read_timeout 2s;/proxy_read_timeout 15s;/; /proxy_ignore_headers/d; s|    location /ws/ {|    location ~ /alir$ {\n        proxy_http_version 1.1;\n        proxy_buffering off;\n        proxy_pass http://aplikasi;\n    }\n&|' nginx/conf.d/toko.conf
  muat
  klien uji
  ```
  Semua baris kembali lolos. **Bukan perbaikan:** menyalakan ulang aplikasi, atau menyuruh client bertanya
  tiap detik. TODO(verify): `sed` ini di macOS.
- **Pemulihan lab:**
  ```
  sh $A/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Pemeriksaan otomatis apa yang akan ketahuan gagal sebelum pelanggan mengeluh?"

## Skenario 2: "Sebagian pelanggan tidak mendapat kabar"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):** menambah instance kedua di belakang Nginx.
  ```
  sh $A/rusak.sh 2
  klien banyak
  ```
  Beri tahu mentee: "Toko ramai, kita menambah satu server. Coba kirim satu status dan satu pesan chat."
- **Gejala:** dari 6 penerima hanya 3 yang menerima, baik SSE maupun chat. Tidak ada error.
- **Petunjuk 1 (penuntun):** Berapa server yang sekarang melayani? Lihat `upstream=` di
  `docker compose logs web --tail 20`.
- **Petunjuk 2 (arah):** Buka `PenyiarLokal.java`. Siapa saja yang bisa mendengar pengumumannya?
- **Akar masalah:** daftar pendengar ada di memori satu instance. Kabar yang diterima `app1` tidak pernah
  sampai ke `app2`.
- **Perbaikan benar:** umumkan lewat perantara bersama. Sesudah mentee mencoba menulis sendiri, contoh ada di
  `aset/perbaikan/`.
  ```
  cp $A/perbaikan/PenyiarRedis.java src/main/java/lab/idp/toko/
  echo APP_PENYIAR=redis >> .env
  ./mvnw -q -DskipTests package && cp target/toko-0.0.1-SNAPSHOT.jar deploy/baru.jar && mv deploy/baru.jar deploy/toko.jar
  docker compose --profile dua up -d --force-recreate app1 app2
  for i in $(seq 120); do curl -sf -o /dev/null http://127.0.0.1:58841/api/pesanan/1 && break; sleep 1; done
  siap && muat
  klien banyak
  ```
  Keduanya `6/6`. Bila belum, `app2` mungkin masih menyala; tunggu lalu ulangi `muat` dan `klien banyak`.
  **Bukan perbaikan:** sticky session, atau mematikan `app2`.
- **Pemulihan lab:**
  ```
  sh $A/rusak.sh pulih
  docker compose --profile dua stop app2
  ```
  Perbaikan `PenyiarRedis` boleh tetap dipakai. TODO(verify): `stop app2` belum dijalankan saat modul disusun.
- **Pertanyaan pencegahan:** "Data apa lagi di aplikasi Anda yang hanya diketahui satu instance?"
