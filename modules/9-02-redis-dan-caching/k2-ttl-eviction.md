# K2. TTL dan eviction [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Papan pengumuman kampus tidak pernah dibersihkan. Pengumuman
  lama menyesatkan, dan akhirnya tidak ada tempat untuk yang baru.
- **Inti:** Beri tiap tempelan batas waktu copot (TTL), dan tetapkan aturan
  siapa yang dicopot saat papan penuh (eviction).
- **Istilah:** *TTL* (sisa umur sebuah key), *expired* (umurnya habis),
  *maxmemory* (batas memori Redis), *eviction* (pembuangan key karena memori
  penuh), *policy* (aturan memilih yang dibuang).
- **Analogi:** Tanggal kedaluwarsa makanan dan kulkas penuh. Analogi berhenti di
  sini: kulkas tidak memilih sendiri, Redis memilih menurut policy.
- **Mekanisme:** (TTL)
  1. `SET k v EX 100` menyimpan dengan umur 100 detik.
  2. `TTL k` menjawab sisa detik; `-1` tanpa umur; `-2` key tidak ada.
  3. `SET` baru tanpa `EX` menghapus umur lama; `KEEPTTL` mempertahankannya.
  4. Key yang habis tidak bisa dibaca, dan memorinya dilepas.
- **Cara kerja saat penuh:** `noeviction` menolak penulisan dengan error `OOM`
  (out of memory). `allkeys-lru` membuang key yang paling lama tidak dipakai
  (perkiraan). `allkeys-lfu` membuang yang paling jarang dipakai. `volatile-*`
  hanya memilih di antara key yang punya TTL.
- **Salah kaprah:** "Ada TTL berarti data selalu segar." "Key pasti bertahan
  sampai TTL habis." Eviction bisa membuangnya lebih dulu.
- **Rangkuman:** TTL soal waktu; eviction soal ruang; program harus siap bila
  key tidak ada.
- **Pendalaman:** [S] Pantau `evicted_keys`, `expired_keys`, dan perbandingan
  hit dari `INFO stats`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Redis memakai `noeviction`, dan semua key disimpan dengan
  `EX 600`. Pukul 10.00 memori penuh, lalu tidak ada tindakan apa pun. Apa yang
  terjadi pada penulisan baru pukul 10.15? Mengapa?
- **Pertanyaan varian:** Kode reset password disimpan dengan `EX 900`. Pada
  menit ke-10 program menyimpannya lagi dengan `EX 900`. Sampai menit ke berapa
  kode berlaku? Bagaimana bila memakai `KEEPTTL`?
- **Kriteria tuntas:** Penulisan berhasil lagi karena semua key lama habis
  paling lambat pukul 10.10 dan memorinya dilepas. Varian: menit ke-25; dengan
  `KEEPTTL` tetap menit ke-15.
- **Jawaban keliru yang lazim:** "`noeviction` berarti Redis macet selamanya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di akhir bagian 1, `latihan:c` disimpan
  tiga kali: `EX 100`, lalu `KEEPTTL`, lalu `EX 30`. Berapa kira-kira jawaban
  `TTL`?
- **Perintah, bagian 1 (umur):**
  ```
  rc FLUSHDB
  rc SET latihan:a satu EX 100
  rc TTL latihan:a
  rc SET latihan:a dua
  rc TTL latihan:a
  rc SET latihan:b 1 EX 2
  sleep 3
  rc TTL latihan:b
  rc SET latihan:c satu EX 100
  rc SET latihan:c dua KEEPTTL
  rc SET latihan:c tiga EX 30
  rc TTL latihan:c
  ```
- **Perintah, bagian 2 (memori penuh).** Batas dibuat sangat kecil (3 MB).
  Fungsi `isi` mengirim 3.000 data berukuran sekitar 1.000 huruf sekaligus.
  ```
  rc CONFIG SET maxmemory 3mb
  rc CONFIG SET maxmemory-policy noeviction
  isi() { seq 1 3000 | awk '{v=sprintf("%1000s","");gsub(/ /,"x",v); print "SET latihan:isi:" $1 " " v}' | docker compose exec -T redis redis-cli --pipe; }
  isi 2>&1 | tail -4
  rc SET latihan:baru x
  rc CONFIG SET maxmemory-policy allkeys-lru
  rc FLUSHDB
  rc CONFIG RESETSTAT
  isi 2>&1 | tail -1
  rc DBSIZE
  rc INFO stats | grep -E 'evicted_keys|expired_keys:'
  ```
- **Kembalikan pengaturan:**
  ```
  rc CONFIG SET maxmemory 64mb
  rc CONFIG SET maxmemory-policy allkeys-lru
  rc FLUSHDB
  ```
- **Hasil diharapkan:** `TTL` `100`, `-1`, `-2`, lalu `30`. Pada `noeviction`
  pengisian dan `SET latihan:baru` gagal dengan
  `OOM command not allowed when used memory > 'maxmemory'` (ringkasan kurang
  lebih `errors: 1900, replies: 3000`). Pada `allkeys-lru`
  `errors: 0, replies: 3000`, tetapi `DBSIZE` (jumlah key) dan `evicted_keys`
  masing-masing kurang lebih 1500. Angka pastinya bisa berbeda.
- **Gerbang 2:** Memori terbatas berarti ada yang dibuang atau ditolak. Jangan
  menganggap isi Redis pasti ada.
