# K7. Firewall [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** firewall menyaring sambungan yang masuk. Kebijakan yang aman: tolak semua, lalu izinkan hanya yang diperlukan (SSH, HTTP, HTTPS).
- **Mekanisme:** tiap paket dicocokkan dengan aturan port; yang tidak diizinkan dibuang. UFW adalah antarmuka sederhana untuk aturan kernel Linux.
- **Analogi:** satpam dengan daftar pintu yang boleh dipakai. Satpam tidak memeriksa apakah tamu di pintu resmi berniat baik.
- **Contoh konkret:** `ufw default deny incoming`, `ufw allow 22/tcp`, `ufw enable`.
- **Salah kaprah umum:** mengaktifkan sebelum mengizinkan SSH; "firewall membuat aplikasi aman"; "port yang dipublikasikan Docker pasti ikut tersaring UFW".
- **Pendalaman:** [S] firewall penyedia cloud sebagai lapisan lain. [B] rate limit SSH (`ufw limit`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda ingin memindahkan SSH dari port 22 ke 2222 pada VPS dengan firewall aktif. Susun urutan langkahnya, dan jelaskan apa risikonya bila urutannya terbalik.
- **Pertanyaan varian:** VPS Anda saat ini hanya menjalankan SSH dan Nginx. Teman berkata firewall tidak diperlukan. Bagaimana tanggapan Anda?
- **Kriteria tuntas:** allow 2222 dulu, ubah SSH, uji login baru dengan sesi lama tetap terbuka, baru tutup 22; kalau terbalik Anda terkunci. Varian: tetap berguna, sebab program yang dipasang atau salah konfigurasi kemudian tidak otomatis terbuka.
- **Jawaban keliru yang lazim:** "matikan firewall supaya mudah".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** nginx di `vps` mendengarkan di 8080, tetapi hanya 22 dan 80 yang diizinkan. Apa yang dialami `curl` ke 8080: ditolak seketika atau menunggu lama?
- **Perintah:** hanya di dalam container `vps`.
  ```
  cd ~/labs/deploy-vps/vps
  docker compose exec vps ufw default deny incoming
  docker compose exec vps ufw allow 22/tcp
  docker compose exec vps ufw --force enable
  docker compose exec klien curl -sS -m 5 http://vps/
  docker compose exec vps ufw allow 80/tcp
  docker compose exec klien curl -sS -m 5 http://vps/
  docker compose exec klien curl -sS -m 5 http://vps:8080/
  docker compose exec vps ufw status numbered
  docker compose exec vps ufw disable
  ```
- **Hasil diharapkan:** sebelum allow 80: `curl: (28) Connection timed out`; sesudahnya `vps menjawab di port 80`; 8080 tetap timeout; status memuat 22 dan 80.
- **Gerbang 2:** paket dibuang tanpa balasan, sehingga klien menunggu. `ufw` mengingat status untuk boot berikutnya di VPS sungguhan. TODO(verify): perilaku sesudah reboot, serta port Docker yang melewati UFW (dirujuk dari dokumentasi Docker, tidak diuji).
