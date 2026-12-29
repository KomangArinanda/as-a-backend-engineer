# K6. Persistence [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Data Redis berada di memori. Persistence menyalinnya ke disk agar
  bisa dimuat ulang: RDB (snapshot berkala) dan AOF (catatan setiap perintah
  tulis). Keduanya menentukan berapa banyak data yang boleh hilang.
- **Mekanisme:** RDB dibuat menurut aturan `save` (jumlah perubahan dalam rentang
  waktu) atau `BGSAVE`. Bila proses mati mendadak, perubahan sesudah snapshot
  terakhir hilang. AOF mencatat tiap penulisan; `appendfsync everysec` (bawaan)
  bisa kehilangan sekitar satu detik saat mesin mati. Berkas AOF ditulis ulang
  berkala agar tidak terus membesar. Mengaktifkan AOF pada data yang sudah ada
  dilakukan dengan `CONFIG SET appendonly yes`, lalu konfigurasi permanennya
  diubah. Persistence bukan backup: perintah `FLUSHALL` juga tersimpan.
- **Analogi:** RDB adalah foto ruangan tiap beberapa menit, AOF adalah buku
  harian tiap perubahan. Analogi berhenti di sini: AOF diputar ulang untuk
  membangun data, bukan hanya dibaca.
- **Contoh konkret:** Untuk cache produk, kehilangan isi hanya berarti cold
  cache. Untuk antrean atau sesi, kehilangan berarti dampak ke pengguna.
- **Salah kaprah umum:** (1) "Redis hanya memori, restart pasti kosong."
  Konfigurasi bawaan menyimpan snapshot. (2) "AOF berarti tidak ada data
  hilang." Tergantung `appendfsync` dan disk. (3) "Persistence menggantikan
  database."
- **Pendalaman:** [B] Replikasi asynchronous dan failover juga bisa kehilangan
  penulisan terakhir.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Redis dengan AOF `everysec` menyimpan id pembayaran yang sudah
  diproses agar notifikasi ganda diabaikan. Apa yang bisa terjadi sesudah server
  mati mendadak, dan di mana jaminan itu seharusnya berada?
- **Pertanyaan varian:** Atasan meminta bukti bahwa data Redis "paling banyak
  hilang beberapa detik". Percobaan apa yang Anda rancang, dan apa yang tetap
  tidak terbukti?
- **Kriteria tuntas:** Id dari sekitar detik terakhir bisa hilang sehingga
  pembayaran diproses dua kali; jaminan berada di database (constraint unik atau
  idempotency key), Redis hanya penyaring cepat. Varian: tulis nomor berurutan,
  hentikan paksa, hitung yang tersisa, ulangi; membunuh proses tidak meniru
  mesin kehilangan daya atau disk rusak.
- **Jawaban keliru yang lazim:** "Aktifkan semuanya supaya aman."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Snapshot dibuat, lalu satu key ditulis,
  lalu proses dibunuh. Key mana yang selamat?
- **Perintah:**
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
  rc CONFIG SET appendonly yes
  sleep 2
  rc SET latihan:baru "dicatat AOF"
  sleep 2
  docker compose kill redis
  REDIS_AOF=yes docker compose up -d --wait redis
  rc GET latihan:pesan
  rc GET latihan:baru
  rc FLUSHDB
  docker compose up -d --wait redis
  ```
- **Hasil diharapkan:** `save` bernilai `3600 1 300 100 60 10000`. Sesudah kill
  pertama: `sebelum snapshot` ada, `latihan:baru` kosong. Dengan AOF: keduanya
  ada (`dicatat AOF`). Baris terakhir mengembalikan Redis ke tanpa AOF.
- **Gerbang 2:** Pilih persistence dari jumlah data yang boleh hilang, lalu
  buktikan dengan mematikan proses, bukan dengan membaca konfigurasi.
