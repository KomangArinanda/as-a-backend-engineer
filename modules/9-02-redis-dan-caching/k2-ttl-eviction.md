# K2. TTL dan eviction [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** TTL (time to live) adalah umur sebuah key; setelah habis, key
  dianggap tidak ada. Eviction adalah pembuangan key karena memori mencapai
  `maxmemory`. Yang satu soal waktu, yang lain soal ruang.
- **Mekanisme:** `SET k v EX 100` memberi umur 100 detik. `TTL` menjawab sisa
  detik, `-1` bila tanpa umur, `-2` bila key tidak ada. `SET` baru tanpa `EX`
  menghapus umur lama; `KEEPTTL` mempertahankannya. Key kedaluwarsa dibuang
  saat diakses (lazy) dan lewat pemeriksaan berkala (active). Bila memori
  mencapai `maxmemory`, `maxmemory-policy` berlaku: `noeviction` menolak
  penulisan dengan error `OOM`; `allkeys-lru` membuang key yang paling lama
  tidak dipakai (perkiraan); `allkeys-lfu` yang paling jarang dipakai;
  `volatile-*` hanya memilih di antara key ber-TTL.
- **Analogi:** TTL adalah tanggal kedaluwarsa pada kotak makanan. Eviction
  adalah membuang isi kulkas yang penuh. Analogi berhenti di sini: kulkas tidak
  memilih sendiri, Redis memilih menurut policy.
- **Contoh konkret:** Cache produk memakai `allkeys-lru`: kehilangan satu
  salinan hanya berarti satu query tambahan. Sesi login tidak boleh berbagi
  instance dengan policy yang membuang key sesukanya.
- **Salah kaprah umum:** (1) "Ada TTL, jadi data selalu segar." TTL hanya
  membatasi lama data basi. (2) "Key tidak akan hilang sebelum TTL habis."
  Eviction bisa membuangnya lebih dulu. (3) "Tanpa TTL lebih aman." Memori
  penuh, lalu penulisan ditolak atau key lain dibuang.
- **Pendalaman:** [S] Pantau `evicted_keys`, `expired_keys`, dan hit ratio dari
  `INFO stats`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah instance memakai `volatile-lru`. Sebagian kecil key
  adalah cache ber-TTL, sisanya data tanpa TTL yang terus bertambah. Apa yang
  terjadi secara berurutan ketika memori penuh, dan apa yang Anda periksa?
- **Pertanyaan varian:** Sesi diperpanjang dengan `EXPIRE` pada setiap request.
  Tim keamanan bertanya berapa lama token curian bisa dipakai. Apa jawaban
  Anda?
- **Kriteria tuntas:** Hanya key ber-TTL yang dibuang, sehingga cache habis lebih
  dulu dan hit ratio turun; setelah tidak ada kandidat, penulisan ditolak
  `OOM`. Periksa `evicted_keys`, sumber data tanpa TTL, dan pemisahan instance.
  Varian: selama token terus dipakai, sesi tidak pernah habis; perlu batas umur
  mutlak selain perpanjangan.
- **Jawaban keliru yang lazim:** "Policy LRU pasti membuang data yang paling
  lama, apa pun jenisnya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Key diberi `EX 100`, lalu ditimpa dengan
  `SET` tanpa opsi. Apa jawaban `TTL`? Bila memori penuh pada `noeviction`, apa
  yang terjadi pada penulisan baru?
- **Perintah:**
  ```
  rc FLUSHDB
  rc SET latihan:a satu EX 100
  rc TTL latihan:a
  rc SET latihan:a dua
  rc TTL latihan:a
  rc SET latihan:b 1 EX 2
  sleep 3
  rc TTL latihan:b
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
  rc CONFIG SET maxmemory 64mb
  rc CONFIG SET maxmemory-policy allkeys-lru
  rc FLUSHDB
  ```
- **Hasil diharapkan:** `TTL` `100`, lalu `-1`, lalu `-2`. Pada `noeviction`
  pengisian dan `SET latihan:baru` gagal dengan
  `OOM command not allowed when used memory > 'maxmemory'` (ringkasan pipe
  kurang lebih `errors: 1900, replies: 3000`). Pada `allkeys-lru`
  `errors: 0, replies: 3000`, tetapi `DBSIZE` kurang lebih 1500 dan
  `evicted_keys` kurang lebih 1500. Angka pastinya bisa berbeda.
- **Gerbang 2:** Memori terbatas berarti ada yang harus dibuang atau ditolak.
  Pilih policy dengan sadar, dan jangan menganggap isi cache pasti ada.
