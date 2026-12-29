# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/deploy-vps`.
Berkas sudah disalin pada Persiapan di `index.md`.

## Hasil akhir
Aplikasi yang hanya bisa dicapai lewat reverse proxy dengan HTTPS dan hidup lagi sendiri ketika
prosesnya berhenti: lebih dulu di komputer Anda (Bagian A), lalu di VPS Anda (Bagian B).

## Bagian A: latihan lokal
1. Di folder `latihan`, isi `____` pada `compose.yaml` (aturan menghidupkan ulang untuk kedua service)
   dan `nginx/default.conf` (tujuan proxy). `App.java` tidak perlu diubah.
2. Nyalakan: `docker compose up -d --build`, lalu buka `http://127.0.0.1:8620/`.
3. Tambahkan HTTPS dengan sertifikat self-signed (langkah di K6); buktikan dengan `curl --cacert`.
4. Panggil `/keluar`, tunggu beberapa detik, buktikan situs menjawab lagi.
5. Tulis `catatan.md`: jalur sebuah request dari browser sampai aplikasi, dan port mana yang terbuka.

## Bagian B: VPS Anda
Memerlukan VPS berbasis Ubuntu dan domain. TODO(verify): seluruh Bagian B belum dijalankan di VPS
sungguhan; hanya sintaks berkas Compose dan Nginx-nya yang diperiksa. Baca pesan tiap perintah dan
berhenti bila berbeda dari harapan. Jangan lakukan di server milik orang lain.

**Aturan anti-terkunci:** biarkan sesi SSH pertama terbuka sampai login baru terbukti berhasil.

1. Login sebagai root (dari penyedia), buat user:
   `adduser deploy` lalu `usermod -aG sudo deploy`.
2. Di laptop: `ssh-keygen -t ed25519` (beri passphrase), lalu `ssh-copy-id deploy@IP_VPS`.
3. Di terminal **baru**, buktikan `ssh deploy@IP_VPS` dan `sudo whoami` berhasil.
4. Buat `/etc/ssh/sshd_config.d/00-aman.conf` berisi `PermitRootLogin no` dan
   `PasswordAuthentication no`; periksa `sudo sshd -t`, lalu `sudo systemctl reload ssh`.
5. Firewall: `sudo ufw allow OpenSSH`, `sudo ufw allow 80/tcp`, `sudo ufw allow 443/tcp`,
   `sudo ufw enable`. Uji login SSH baru.
6. Pasang Docker mengikuti halaman resmi, dan `sudo apt install nginx`.
7. Salin ke VPS (`scp`) `App.java`, `Dockerfile`, dan `aset/deploy-compose.kerangka.yaml` sebagai
   `compose.yaml`; isi `____`; `sudo docker compose up -d --build`; `curl http://127.0.0.1:8620/`.
8. Salin `aset/deploy-nginx.kerangka.conf` menjadi `/etc/nginx/sites-available/aplikasi`, isi `____`,
   tautkan ke `sites-enabled`, `sudo nginx -t`, `sudo systemctl reload nginx`.
9. Di penyedia domain, buat record `A` ke IP VPS. Periksa `getent hosts DOMAIN_ANDA`.
10. Pasang Certbot mengikuti https://certbot.eff.org/ (pilih Nginx), jalankan
    `sudo certbot --nginx -d DOMAIN_ANDA`, lalu `sudo certbot renew --dry-run`.
11. `sudo reboot`, tunggu, lalu buktikan `https://DOMAIN_ANDA/` menjawab tanpa Anda login.

## Petunjuk khusus modul
- `nginx -t` gagal: "Baris mana yang disebut pesan itu?"
- `502`: "Apa kata `docker compose logs proxy` (atau `/var/log/nginx/error.log`)?"
- `port is already allocated`: "Siapa memakai port itu? Lihat `docker ps`."
- SSH ditolak: "Apa isi `authorized_keys` dan izinnya?"
- Certbot gagal: "Apakah nama itu sudah menunjuk ke VPS, dan port 80 terbuka?"

## Beres-beres (sesudah Debrief)
Jalankan di tiap folder lab yang Anda nyalakan. Hanya menghapus milik modul ini.
```
docker compose down
```
TODO(verify): perintah ini tidak dijalankan saat modul ditulis. VPS berbayar terus ditagih sampai
dihapus dari panel penyedia.
