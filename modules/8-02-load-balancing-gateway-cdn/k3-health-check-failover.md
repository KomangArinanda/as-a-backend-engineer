# K3. Health check dan failover [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Satu loket kantin kehabisan bahan, tetapi petugas pintu tetap mengirim orang ke sana.
- **Inti:** Load balancer perlu tahu instance mana yang bermasalah (health check) dan memindahkan request ke yang lain (failover).
- **Istilah baru:** status code, health check, failover; retry, timeout, passive dan active check.
- **Mekanisme:** Passive check menilai request pengguna yang sungguhan, sehingga tidak perlu alat tambahan. Sesudah gagal sejumlah `max_fails` (bawaan 1), instance dilewati selama `fail_timeout` (bawaan 10 detik). `proxy_next_upstream` menentukan apa yang dianggap gagal; bawaannya hanya `error` dan `timeout`, sehingga `503` tidak termasuk. Active check mengirim pemeriksaan berkala sendiri; Nginx gratis tidak memilikinya.
- **Analogi:** Passive: berhenti menelepon nomor yang tidak diangkat. Active: menelepon secara berkala sebelum perlu.
- **Salah kaprah umum:** (1) "Instance yang menjawab error otomatis dikeluarkan." Tidak untuk `503` tanpa `http_503`. (2) "`healthcheck` di Docker Compose membuat Nginx berhenti mengirim request." Nginx tidak membacanya.
- **Pendalaman:** [S] `POST` tidak diulang sesudah terkirim, kecuali `non_idempotent`. [B] Draining.

## Cek pemahaman (gerbang 1)
Ajukan sesudah penjelasan. Jangan bacakan kriteria tuntas.
- **Pertanyaan:** `app2` tidak error, tetapi baru menjawab sesudah 30 detik. Nginx memakai `proxy_read_timeout 5s;` dan `proxy_next_upstream error timeout;`. Apa yang dialami pengguna yang `GET`-nya mendapat giliran `app2`? Apa yang terjadi pada request lain dalam 10 detik sesudahnya?
- **Pertanyaan varian:** Bagaimana bila request itu `POST` pembayaran?
- **Kriteria tuntas:** Pengguna menunggu sekitar 5 detik, lalu Nginx mengulang ke `app1` dan ia menerima jawaban. `app2` ditandai gagal, sehingga request lain ke `app1` selama 10 detik. Varian: tidak diulang karena pembayaran bisa terjadi dua kali; pengguna menerima error (`504`).

## Hands-on
- **Sebelum mulai:** `/admin/sakit?nyala=true` membuat satu instance selalu menjawab `503`. `/admin/mati` menghentikan programnya. `kode` menghitung status code dari 10 request. `waktu` menampilkan status dan lama tiap request dalam detik.
- **Prediksi (pertanyaan ke mentee):** `app2` menjawab `503`. Berapa dari 10 request yang gagal?
- **Perintah 1, buat `app2` sakit.**
  ```
  cd ~/labs/track8/8-02
  curl -s -X POST 'http://127.0.0.1:58821/admin/sakit?nyala=true'
  kode
  ```
- **Perintah 2, tambahkan aturan.** Baca berkas latihan bersama; cari komentar `BARU di K3`. `cp` menyalin berkas.
  ```
  cat $A/latihan/k3-toko.conf
  cp $A/latihan/k3-toko.conf nginx/conf.d/toko.conf
  muat
  kode
  ```
- **Perintah 3, cari buktinya di catatan Nginx.** `grep` hanya menampilkan baris yang memuat teks tertentu; `tail -2` mengambil dua baris paling akhir.
  ```
  docker compose logs web --no-log-prefix | grep -E 'temporarily disabled|, 172' | tail -2
  ```
- **Perintah 4, sembuhkan lalu matikan `app2`.** `sleep 11` menunggu masa hukuman 10 detik habis.
  ```
  curl -s -X POST 'http://127.0.0.1:58821/admin/sakit?nyala=false'
  sleep 11
  curl -s -X POST http://127.0.0.1:58821/admin/mati; sleep 2
  waktu 6
  docker compose logs web --no-log-prefix | grep 'Connection refused' | tail -1
  ```
- **Perintah 5, hidupkan lagi.**
  ```
  docker compose up -d --force-recreate app2 && siap && muat
  ```
- **Hasil diharapkan:** Perintah 1: kurang lebih `5 200` dan `5 503`. Perintah 2: `10 200`. Perintah 3: `temporarily disabled` atau dua alamat pada satu request. Perintah 4: enam `200` dan `connect() failed (111: Connection refused)`.
- **Gerbang 2:** Minta mentee membedakan "request diselamatkan karena diulang" dan "instance dilewati".
