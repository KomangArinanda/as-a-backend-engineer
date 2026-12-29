# K3. Menjalankan service [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** service adalah program yang dijaga sistem: dinyalakan tanpa terminal Anda, dihidupkan lagi menurut aturan, dan ikut menyala saat server boot.
- **Mekanisme:** di Linux, systemd membaca unit file; `enable` mendaftarkan untuk boot, `start` menyalakan sekarang. Untuk container, Docker memegang peran itu lewat restart policy, dan Docker sendiri adalah service systemd.
- **Analogi:** jadwal piket. Analogi berhenti berlaku karena sistem hanya menilai proses masih berjalan atau sudah keluar.
- **Contoh konkret:** `restart: unless-stopped` pada Compose; unit dengan `Restart=always`.
- **Salah kaprah umum:** "`start` sudah cukup untuk boot"; "menjalankan dengan `&` sama dengan service"; "restart policy memperbaiki bug".
- **Pendalaman:** [S] `journalctl -u`. [B] healthcheck.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** aplikasi tidak lagi menjawab request, tetapi prosesnya tidak keluar; `docker compose ps` tetap `Up`. Apakah `restart: always` menolong? Jelaskan.
- **Pertanyaan varian:** aplikasi keluar dengan error setiap kali database belum siap, memakai `on-failure`. Apa yang terjadi, dan apa yang perlu Anda amati?
- **Kriteria tuntas:** restart policy bereaksi pada proses yang keluar, bukan yang macet; perlu pemeriksaan kesehatan atau tindakan lain. Varian: dicoba berulang sampai berhasil, pantau jumlah restart dan log, sebab kesalahan tetap akan berulang tanpa henti.
- **Jawaban keliru yang lazim:** "`always` berarti selalu sehat".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** unit file menunjuk program `/usr/bin/java`, padahal VPS tiruan tidak punya Java. Apa kata pemeriksaan unit file?
- **Perintah:** buat `aplikasi.service` di `~/labs/deploy-vps/vps`:
  ```
  [Unit]
  Description=Aplikasi contoh
  After=network.target

  [Service]
  User=deploy
  WorkingDirectory=/home/deploy/app
  ExecStart=/usr/bin/java -cp /home/deploy/app App
  Restart=always

  [Install]
  WantedBy=multi-user.target
  ```
  ```
  cd ~/labs/deploy-vps/vps
  docker compose exec -T vps sh -c 'cat > /tmp/aplikasi.service && systemd-analyze verify /tmp/aplikasi.service' < aplikasi.service
  ```
  Lalu di folder `latihan` (sesudah stack menyala):
  ```
  cd ~/labs/deploy-vps/latihan
  curl http://127.0.0.1:8620/keluar
  docker inspect idp-lab-deploy-vps-app-1 --format '{{.HostConfig.RestartPolicy.Name}} restart={{.RestartCount}}'
  ```
- **Hasil diharapkan:** `Command /usr/bin/java is not executable: No such file or directory`; sesudah `/keluar`, `unless-stopped restart=1` (tunggu beberapa detik) dan aplikasi menjawab lagi.
- **Gerbang 2:** `verify` memeriksa berkas tanpa menyalakannya. Menyalakan unit dan menguji boot hanya bisa di VPS sungguhan. TODO(verify): `systemctl enable --now` dan reboot.
