# K3. Health check dan failover [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Health check menentukan instance mana yang boleh menerima traffic; failover memindahkan request ke instance lain saat satu gagal.
- **Mekanisme:** Passive check menilai request sungguhan: sesudah `max_fails` kegagalan, instance dilewati selama `fail_timeout`. `proxy_next_upstream` menentukan apa yang dihitung gagal dan diulang ke instance lain; bawaannya hanya `error` dan `timeout`. Active check mengirim probe berkala sebelum ada pengguna yang terdampak; Nginx open source tidak memilikinya (ada di NGINX Plus, load balancer lain, dan orchestrator).
- **Analogi:** Passive: berhenti menelepon nomor yang tidak diangkat. Active: menelepon berkala sebelum perlu.
- **Salah kaprah umum:** (1) "Healthcheck di Compose membuat Nginx berhenti mengirim traffic." Nginx tidak membacanya. (2) "Instance yang menjawab `503` otomatis dikeluarkan." Tanpa `http_503` di `proxy_next_upstream`, tidak.
- **Pendalaman:** [S] Method tidak idempotent tidak diulang sesudah request terkirim, kecuali `non_idempotent`. [B] Connection draining saat deploy.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim memakai load balancer dengan active check ke `/health` yang ikut memeriksa database. Database melambat lima menit dan seluruh toko mati, termasuk halaman yang tidak butuh database. Jelaskan dan rancang ulang.
- **Pertanyaan varian:** Bagaimana bila health check hanya memeriksa bahwa port terbuka?
- **Kriteria tuntas:** Semua instance gagal bersamaan sehingga tidak ada tujuan; health untuk routing sebaiknya menilai instance itu sendiri, dependency bersama dipantau lewat alert dan ditangani dengan degradasi (timeout, response cadangan). Varian: proses macet atau selalu `500` tetap dianggap sehat.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `app2` menjawab `503` untuk semua produk. Dengan konfigurasi sekarang, berapa dari 10 request yang gagal?
- **Perintah:**
  ```
  cd ~/labs/track8/8-02
  curl -s -X POST 'http://127.0.0.1:58821/admin/sakit?nyala=true'
  kode
  sed -i 's|    location / {|    proxy_next_upstream error timeout http_503;\n&|' nginx/conf.d/toko.conf
  muat
  kode
  docker compose logs web --no-log-prefix | grep -m2 -E 'temporarily disabled|, 172'
  curl -s -X POST 'http://127.0.0.1:58821/admin/sakit?nyala=false'
  sleep 11
  curl -s -X POST http://127.0.0.1:58821/admin/mati; sleep 2
  waktu 6
  docker compose logs web --no-log-prefix | grep 'Connection refused' | tail -1
  docker compose up -d --force-recreate app2 && siap && muat
  ```
- **Hasil diharapkan:** Sebelum `sed`: kurang lebih `5 200` dan `5 503`. Sesudahnya `10 200`, dan log memuat `upstream server temporarily disabled` atau dua alamat pada satu request. Saat `app2` mati: enam `200`, dan log error memuat `connect() failed (111: Connection refused)`. `sleep 11` menunggu `fail_timeout` (bawaan 10 detik) dari percobaan sebelumnya habis.
- **Gerbang 2:** Minta mentee membedakan "request diselamatkan oleh percobaan ulang" dan "instance dikeluarkan".
