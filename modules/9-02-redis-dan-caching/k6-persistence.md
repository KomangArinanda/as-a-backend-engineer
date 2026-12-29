# K6. Persistence [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Anda mengetik tugas, komputer mati sebelum disimpan. Sebagian
  hilang.
- **Inti:** Salin isi memori ke disk, sesekali seluruhnya atau setiap ada
  perubahan.
- **Istilah:** *disk* (tempat simpan yang bertahan saat listrik mati),
  *persistence* (menyalin data memori ke disk), *RDB* atau snapshot (potret
  seluruh data), *AOF* (catatan setiap perintah yang mengubah data), *backup*
  (salinan terpisah untuk memulihkan data yang rusak).
- **Analogi:** RDB seperti foto ruangan, AOF seperti buku harian. Analogi
  berhenti di sini: AOF dijalankan ulang untuk membangun data.
- **Mekanisme:**
  1. RDB dibuat menurut aturan `save` (sekian perubahan dalam sekian detik) atau
     perintah `BGSAVE`. Perubahan sesudah potret terakhir bisa hilang.
  2. AOF mencatat tiap perubahan. Dengan `appendfsync everysec` (bawaan) catatan
     dipastikan sampai ke disk sekitar sekali per detik.
  3. Saat menyala, Redis membaca berkas itu.
  4. `CONFIG SET appendonly yes` mengaktifkan AOF pada Redis yang sedang jalan;
     pengaturan permanen tetap harus diubah.
- **Salah kaprah:** "Redis di memori, jadi sesudah dinyalakan ulang pasti
  kosong." "Persistence sama dengan backup."
- **Rangkuman:** tentukan berapa data yang boleh hilang; RDB berkala; AOF lebih
  rapat.
- **Pendalaman:** [B] Salinan ke server lain (replication) juga bisa tertinggal.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** AOF `everysec` aktif. Aplikasi menulis sekitar 200 data per
  detik, lalu listrik padam. Kira-kira paling banyak berapa data hilang? Mengapa
  bukan nol?
- **Pertanyaan varian:** Hanya RDB. Anda menyimpan `menu` berisi "soto",
  menjalankan `BGSAVE`, mengubah `menu` menjadi "bakso", lalu proses dibunuh.
  Apa isi `menu` sesudah menyala lagi?
- **Kriteria tuntas:** Sekitar 200 (perubahan satu detik terakhir), karena
  catatan dipastikan ke disk berkala, bukan per perintah. Varian: "soto".
- **Jawaban keliru yang lazim:** "Kalau persistence aktif, tidak ada yang
  hilang."

## Hands-on
- **Persiapan penjelasan:** `docker compose kill redis` mematikan paksa Redis
  latihan, seperti listrik padam bagi program itu. `up -d --wait` menyalakannya
  lagi. Hanya untuk lab.
- **Prediksi (pertanyaan ke mentee):** Lihat jawaban `CONFIG GET save`. Bila
  Anda tidak menjalankan `BGSAVE`, apakah Redis akan memotret sendiri selama
  percobaan satu menit dengan dua atau tiga perubahan? Mengapa?
- **Perintah, bagian 1 (RDB):**
  ```
  rc CONFIG GET save
  rc SET latihan:pesan "sebelum snapshot"
  rc BGSAVE
  sleep 1
  rc SET latihan:baru "sesudah snapshot"
  docker compose kill redis
  docker compose up -d --wait redis
  rc GET latihan:pesan
  rc GET latihan:baru
  ```
- **Perintah, bagian 2 (AOF):**
  ```
  rc CONFIG SET appendonly yes
  sleep 2
  rc SET latihan:baru "dicatat AOF"
  sleep 2
  docker compose kill redis
  REDIS_AOF=yes docker compose up -d --wait redis
  rc GET latihan:pesan
  rc GET latihan:baru
  ```
- **Kembalikan ke tanpa AOF:**
  ```
  rc FLUSHDB
  docker compose up -d --wait redis
  ```
- **Hasil diharapkan:** `save` bernilai `3600 1 300 100 60 10000`. Sesudah kill
  pertama: `sebelum snapshot` ada, `latihan:baru` kosong. Dengan AOF keduanya
  ada (`dicatat AOF`).
- **Gerbang 2:** Buktikan batas kehilangan dengan mematikan paksa, bukan dengan
  membaca pengaturan.
