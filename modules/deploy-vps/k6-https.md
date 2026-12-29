# K6. HTTPS [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** HTTPS adalah HTTP di dalam sambungan TLS: isinya terenkripsi dan server membuktikan identitasnya dengan sertifikat.
- **Mekanisme:** server mengirim sertifikat (nama + public key + tanda tangan CA), klien memeriksa penandatangan, nama, dan masa berlaku, lalu keduanya menyepakati kunci sesi.
- **Analogi:** kartu identitas yang diterbitkan pihak yang dipercaya. Sertifikat hanya membuktikan pemilik nama, bukan bahwa situsnya jujur.
- **Contoh konkret:** `ssl_certificate` dan `ssl_certificate_key` pada Nginx; Certbot dengan Let's Encrypt di VPS.
- **Salah kaprah umum:** "gembok berarti situsnya aman"; "`-k` memperbaiki error"; "sertifikat berlaku selamanya".
- **Pendalaman:** [S] perpanjangan otomatis. [B] HSTS.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** TLS berakhir di Nginx, lalu Nginx berbicara HTTP biasa ke aplikasi. Kapan susunan ini dapat diterima, dan kapan tidak?
- **Pertanyaan varian:** private key sertifikat tidak sengaja masuk repository publik. Apakah menghapus berkasnya sudah cukup?
- **Kriteria tuntas:** dapat diterima bila sambungan proxy ke aplikasi tidak melewati jaringan yang bisa diintip (satu mesin/jaringan privat); tidak bila lewat jaringan publik. Varian: tidak; anggap bocor, buat key dan sertifikat baru, cabut yang lama.
- **Jawaban keliru yang lazim:** "HTTPS harus di setiap proses, kalau tidak percuma".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** sesudah berkas sertifikat di folder `certs` diganti dengan yang baru, apakah Nginx langsung memakai yang baru?
- **Perintah:** buat sertifikat self-signed, tambahkan blok HTTPS, muat ulang, lalu coba.
  ```
  cd ~/labs/deploy-vps/latihan
  docker compose exec proxy openssl req -x509 -newkey rsa:2048 -nodes -days 30 -subj /CN=latihan.test -addext subjectAltName=DNS:latihan.test -keyout /etc/nginx/certs/kunci.pem -out /etc/nginx/certs/sertifikat.pem
  cat <path-repo>/modules/deploy-vps/aset/nginx-https.kerangka.conf >> nginx/default.conf
  ```
  Isi dua `____` di `nginx/default.conf` dengan nama berkas tadi, lalu:
  ```
  docker compose exec proxy nginx -t
  docker compose exec proxy nginx -s reload
  curl --resolve latihan.test:8621:127.0.0.1 https://latihan.test:8621/
  curl --cacert certs/sertifikat.pem --resolve latihan.test:8621:127.0.0.1 https://latihan.test:8621/
  ```
  Untuk menjawab prediksi: ulangi perintah `openssl req`, jalankan `curl --cacert` terakhir **sebelum** dan **sesudah** `nginx -s reload`.
- **Hasil diharapkan:** tanpa `--cacert`: `curl: (60) SSL certificate problem: self-signed certificate`; dengan `--cacert`: `Halo dari aplikasi`. Sesudah sertifikat diganti tetapi belum reload: error 60; sesudah reload: berhasil.
- **Gerbang 2:** Nginx memegang sertifikat lama di memori sampai disuruh membaca ulang. TODO(verify): Certbot dan sertifikat publik di VPS.
