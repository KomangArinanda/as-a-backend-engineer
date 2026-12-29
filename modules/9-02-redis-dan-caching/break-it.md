# Break-it

Hanya di lab (`~/labs/track9/9-02`). Jalankan skill `preflight` (kategori
Break-it) dulu. Tugas mandiri harus sudah lolos review hasil. Jangan memberi
tahu mentee isi `rusak.sh`.

## Skenario 1: Harga promo yang tidak tampil
- **Prasyarat:** review hasil lolos, aplikasi jalan (`nyala`).
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  ```
  Beri tahu mentee: "Job promo sudah berjalan dan melapor sukses. Pelanggan
  mengeluh harga produk 3 di halaman masih harga lama. Cari penyebabnya."
- **Gejala:** Tidak ada error. `api /api/produk/3` menampilkan `10300.00`,
  sedangkan `pm -At -c "SELECT harga FROM produk WHERE id = 3"` menjawab
  `9270.00`.
- **Petunjuk 1 (penuntun):** Dari mana angka di response berasal? Periksa
  `rc GET` dan `rc TTL` untuk produk itu.
- **Petunjuk 2 (arah):** Baca `job/job-promo.sh`. Jalur mana yang dilalui
  perubahan itu, dan apa yang tidak ia lewati?
- **Akar masalah:** Job menulis langsung ke database. Invalidasi hanya ada di
  `ubahHarga` milik aplikasi, sehingga salinan lama disajikan sampai TTL habis.
- **Perbaikan benar:** Penulis bertanggung jawab atas invalidasi. Job membuang
  key sesudah commit (ganti isi `job/job-promo.sh`):
  ```
  cat > job/job-promo.sh <<'EOF'
  #!/usr/bin/env bash
  set -euo pipefail
  ids=$(docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -At -q -c "UPDATE produk SET harga = round((10000 + id * 100) * 0.9, 2) WHERE id <= 10 RETURNING id")
  for id in $ids; do
    docker compose exec -T redis redis-cli DEL "produk:v1:$id" < /dev/null > /dev/null
  done
  echo "job promo selesai"
  EOF
  bash job/job-promo.sh
  api /api/produk/3
  ```
  Hasil: `9270.00`. Pilihan lain yang sah: job memanggil `PUT` milik aplikasi.
  Menurunkan TTL saja hanya memperpendek masalah. `rc DEL` manual hanya
  membereskan hari ini.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  api /api/produk/3
  ```
  Hasil: `10300.00`.
- **Pertanyaan pencegahan:** "Bagaimana tim mengetahui semua jalur yang menulis
  tabel ini, dan bagaimana mendeteksi cache yang berbeda dari database?"

## Skenario 2: Database melonjak setelah deploy
- **Prasyarat:** kode lab tanpa jitter dan lock. `rc FLUSHDB`, lalu jalankan
  aplikasi dengan TTL pendek supaya cepat terlihat.
- **Sabotase (perintah):** `beban.py` memanaskan 100 produk sekaligus, lalu
  memberi beban stabil selama 30 detik.
  ```
  rc FLUSHDB
  nyala --toko.cache.ttl=15s
  python3 beban.py
  ```
  Beri tahu mentee: "Sesudah deploy, database melonjak secara berkala padahal
  traffic rata. Jelaskan dari angka, lalu perbaiki."
- **Gejala:** Request per detik rata, tetapi query database menumpuk pada
  beberapa detik saja. Kurang lebih: `query_database` 160 sampai 170,
  `puncak_query_per_detik` 60 sampai 70, dua gelombang berjarak sekitar 15
  detik.
- **Petunjuk 1 (penuntun):** Kapan tiap key diisi, dan kapan ia habis?
- **Petunjuk 2 (arah):** Ada dua hal: waktu habis yang serentak, dan lebih dari
  satu query untuk key yang sama.
- **Akar masalah:** Semua key diisi hampir bersamaan dengan TTL yang sama,
  sehingga habis bersamaan. Tidak ada pembatas pemuat per key.
- **Perbaikan benar:** (a) Jitter: TTL dasar ditambah acak 0 sampai 50 persen.
  (b) Lock per key: `setIfAbsent("lock:produk:v1:<id>", token, 3 detik)`; yang
  tidak mendapat lock menunggu 20 ms lalu membaca cache lagi, dengan batas
  percobaan; pemegang lock memeriksa cache sekali lagi, memuat, lalu melepas
  lock hanya bila token masih miliknya (`DefaultRedisScript` berisi `GET` lalu
  `DEL`). Ulangi perintah di atas, lalu uji satu key ramai:
  ```
  rc FLUSHDB
  nyala --toko.cache.ttl=15s
  python3 beban.py --produk 1
  ```
  Kurang lebih: 100 produk menjadi `query_database=100` dengan puncak di bawah
  20 (tersebar beberapa detik); satu produk turun dari sekitar 12 query serentak
  menjadi `1`. Angka mentee bisa berbeda.
- **Pemulihan lab:**
  ```
  mati
  rc FLUSHDB
  ```
  Kode perbaikan boleh dipertahankan.
- **Pertanyaan pencegahan:** "Metrik dan alert apa yang menunjukkan stampede
  sebelum database kehabisan koneksi?"
