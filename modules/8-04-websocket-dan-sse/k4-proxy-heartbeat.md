# K4. Reverse proxy, heartbeat, dan reconnect [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Perantara di tengah jalan bisa menahan kabar atau menutup sambungan yang diam. Heartbeat menjaga sambungan tidak terlihat diam, dan reconnect memulihkannya bila tetap putus.
- **Mekanisme:** Buffering: Nginx mengumpulkan dulu response dari aplikasi di memorinya sebelum meneruskan; untuk stream matikan dengan `proxy_buffering off`. Read timeout: bila aplikasi tidak mengirim apa pun selama `proxy_read_timeout`, Nginx menutup sambungan. Heartbeat: kiriman kecil berkala (baris komentar SSE yang diawali `:`, atau frame ping WebSocket) dengan jarak lebih pendek daripada timeout. Reconnect: client menyambung lagi dengan jeda yang makin panjang (backoff) dan sedikit acak (jitter).
- **Analogi:** Saat menelepon lama, Anda sesekali berkata "halo, masih di sana?".
- **Salah kaprah umum:** (1) "Aplikasi sudah mengirim, jadi client pasti sudah menerima." Perantara bisa menahannya. (2) "Cukup perbesar timeout." Sambungan yang mati diam-diam tetap tidak terdeteksi tanpa heartbeat.
- **Pendalaman:** [S] Perilaku buffering bergantung pada versi Nginx dan setelan lain (misalnya `proxy_http_version` dan `gzip`), jadi ukur di lingkungan Anda.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Jumlah sambungan yang dicatat server terus naik sepanjang hari, padahal jumlah pengguna aktif tetap. Apa dugaan Anda, dan bagaimana membuktikannya?
- **Pertanyaan varian:** Bagaimana heartbeat membantu server mengetahui ponsel yang baterainya habis?
- **Kriteria tuntas:** Sambungan yang sudah mati tidak dihapus dari daftar. Server harus menghapusnya saat sambungan ditutup atau saat pengiriman gagal; bukti berupa angka jumlah sambungan sebelum dan sesudah client dimatikan. Varian: kiriman berkala ke ponsel mati pada akhirnya gagal, sehingga server bisa membuangnya.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Aplikasi mengirim "mulai", diam 3 detik, lalu "selesai". Lewat Nginx latihan yang memakai buffering, kapan "mulai" tiba di layar Anda?
- **Perintah:**
  ```
  cd ~/labs/track8/8-04
  curl -s -N "$L/api/demo/diam?jeda=3" | jam
  sed -i.bak 's/proxy_buffering on;/proxy_buffering off;/' nginx/conf.d/latihan.conf && muat
  curl -s -N "$L/api/demo/diam?jeda=3" | jam
  curl -s -N "$L/api/demo/diam?jeda=8" | jam
  curl -s -N "$L/api/demo/diam?jeda=8&detak=3" | jam
  cp $A/nginx/conf.d/latihan.conf nginx/conf.d/ && muat
  ```
- **Hasil diharapkan:** Pertama: "mulai" dan "selesai" tiba bersamaan di sekitar detik 3. Sesudah buffering mati: "mulai" di detik 0 dan "selesai" di detik 3. `jeda=8`: hanya "mulai", lalu sambungan ditutup karena batas diam 5 detik. Dengan `detak=3`: baris `: detak` muncul dan "selesai" tiba di sekitar detik 8. TODO(verify): `sed` di macOS.
- **Gerbang 2:** Minta mentee membedakan "kabar tertahan" dan "sambungan diputus".
