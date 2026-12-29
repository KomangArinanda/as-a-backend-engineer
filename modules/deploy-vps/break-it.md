# Break-it

Hanya pada container buatan latihan ini. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan
Bagian A tugas mandiri lolos review hasil. Jangan beri tahu mentee isi `aset/rusak.sh` atau
`aset/latihan-*.dat` sebelum ia mendiagnosis.

## Skenario 1: "Situsnya 502"
- **Prasyarat:** port 8623 kosong.
- **Sabotase (perintah):**
  ```
  sh <path-repo>/modules/deploy-vps/aset/rusak.sh 1
  cd ~/labs/deploy-vps/breakit/1
  docker compose up -d --build
  sleep 8
  curl -i http://127.0.0.1:8623/
  ```
  Ceritakan: "Sesudah seseorang merapikan konfigurasi, peserta hanya melihat halaman error."
- **Gejala:** `502 Bad Gateway`, padahal `docker compose ps` menunjukkan keduanya `Up`.
- **Petunjuk 1 (penuntun):** Siapa yang membuat halaman error itu, dan ke mana ia berusaha menyambung?
- **Petunjuk 2 (arah):** Baca `docker compose logs proxy`, lalu bandingkan dengan `docker compose logs app`.
- **Akar masalah:** `proxy_pass` menunjuk `app:8081`, sedangkan aplikasi mendengarkan di 8080. Log: `connect() failed (111: Connection refused) while connecting to upstream`.
- **Perbaikan benar:** ubah port di `nginx/default.conf` menjadi 8080, `docker compose exec proxy nginx -t`, lalu `nginx -s reload`; `curl` menjawab `Halo dari aplikasi`. **Bukan perbaikan:** menyalakan ulang semuanya tanpa membaca log.
- **Pemulihan lab:**
  ```
  docker compose down
  sh <path-repo>/modules/deploy-vps/aset/rusak.sh pulih
  ```
  Jalankan `down` dari folder skenario, sebelum `pulih`. TODO(verify): `down` tidak dijalankan.
- **Pertanyaan pencegahan:** "Pemeriksaan apa sesudah mengubah konfigurasi yang akan menangkap ini sebelum peserta?"

## Skenario 2: "Tadi malam masih jalan"
- **Prasyarat:** skenario 1 sudah dipulihkan; port 8624 kosong.
- **Sabotase (perintah):**
  ```
  sh <path-repo>/modules/deploy-vps/aset/rusak.sh 2
  cd ~/labs/deploy-vps/breakit/2
  docker compose up -d --build
  sleep 8
  curl http://127.0.0.1:8624/
  curl http://127.0.0.1:8624/keluar
  sleep 8
  curl -i http://127.0.0.1:8624/
  ```
  Ceritakan: "Aplikasi dijadwalkan menutup diri tiap malam (itu `/keluar`) supaya dimulai segar. Pagi ini situsnya tidak bisa dibuka."
- **Gejala:** `504 Gateway Time-out` sesudah menunggu sekitar satu menit (bisa juga `502`); `app` berstatus `Exited (0)`.
- **Petunjuk 1 (penuntun):** Apa status tiap service sekarang, dan apa arti angka di dalam kurung?
- **Petunjuk 2 (arah):** `docker inspect idp-lab-deploy-vps-b2-app-1 --format '{{.HostConfig.RestartPolicy.Name}}'`, lalu cari arti nilainya.
- **Akar masalah:** `restart: on-failure` hanya menghidupkan lagi proses yang keluar dengan error. Aplikasi keluar rapi (kode 0), sehingga dibiarkan mati.
- **Perbaikan benar:** ganti menjadi `restart: unless-stopped`, `docker compose up -d`, lalu uji `/keluar` sekali lagi; situs kembali menjawab. Bila masih `502`, muat ulang proxy (`docker compose exec proxy nginx -s reload`). **Bukan perbaikan:** `docker compose start app` tiap pagi.
- **Pemulihan lab:**
  ```
  docker compose down
  sh <path-repo>/modules/deploy-vps/aset/rusak.sh pulih
  ```
  TODO(verify): `down` tidak dijalankan.
- **Pertanyaan pencegahan:** "Bagaimana Anda membuktikan sebuah service akan kembali, sebelum kejadian sungguhan?"
- **Catatan:** reboot server tidak disimulasikan di sini. TODO(verify): perilaku sesudah reboot di VPS.

`pulih` hanya mengganti nama folder `breakit` menjadi `breakit-selesai-<angka>`; container dihapus oleh
`docker compose down` di atas.
