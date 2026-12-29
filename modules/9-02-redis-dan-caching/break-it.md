# Break-it

Hanya di lab (`~/labs/track9/9-02`). Jalankan skill `preflight` (kategori
Break-it) dulu. Tugas mandiri harus sudah lolos review hasil. Jangan memberi
tahu mentee isi `rusak.sh`. Jelaskan dulu: break-it berarti sesuatu sengaja
dibuat bermasalah agar Anda berlatih mencari sebabnya. Wajar bila sebabnya belum
langsung ditemukan.

## Skenario 1: Harga promo yang tidak tampil
- **Prasyarat:** review hasil lolos, aplikasi jalan (`nyala`).
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  ```
  Beri tahu mentee: "Sebuah *job* (program kecil yang dijalankan untuk satu
  pekerjaan) memberi diskon dan melaporkan sukses. Pembeli mengeluh harga produk
  3 di halaman masih harga lama. Cari penyebabnya."
- **Gejala:** Tidak ada error. `api /api/produk/3` menampilkan `10300.00`,
  sedangkan `pm -At -c "SELECT harga FROM produk WHERE id = 3"` menjawab
  `9270.00`.
- **Petunjuk 1 (penuntun):** Dari mana angka di halaman berasal? Periksa
  `rc GET` dan `rc TTL` untuk produk itu.
- **Petunjuk 2 (arah):** Baca `job/job-promo.sh` bersama-sama. Ke mana ia
  menulis, dan apa yang ia lewati?
- **Akar masalah:** Job menulis langsung ke database. Pembuangan key hanya ada di
  `ubahHarga` milik aplikasi, sehingga salinan lama disajikan sampai TTL habis.
- **Perbaikan benar:** Siapa pun yang mengubah data juga membuang salinannya,
  sesudah commit. Ganti isi job: ubah harga sambil meminta daftar id yang berubah
  (`RETURNING id`), lalu jalankan `DEL` untuk tiap id.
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
  Memendekkan TTL hanya memperpendek masalah. `rc DEL` manual hanya membereskan
  hari ini.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  api /api/produk/3
  ```
  Hasil: `10300.00`.
- **Pertanyaan pencegahan:** "Sebelum memasang cache, daftar apa yang perlu Anda
  buat agar tidak ada pengubah data yang terlewat?"

## Skenario 2: Database sibuk secara berkala
- **Prasyarat:** kode lab tanpa jitter dan lock.
- **Sabotase (perintah):** `beban.py` membuka 100 produk sekali agar cache terisi,
  lalu mengirim request terus-menerus selama 30 detik. TTL dipendekkan menjadi
  15 detik supaya cepat terlihat.
  ```
  rc FLUSHDB
  nyala --toko.cache.ttl=15s
  python3 beban.py
  ```
  Beri tahu mentee: "Jumlah pengunjung tetap, tetapi database tiba-tiba sangat
  sibuk secara berkala. Jelaskan dari angka, lalu perbaiki." Jelaskan cara
  membaca keluaran: tiap baris adalah satu detik beserta jumlah query pada detik
  itu.
- **Gejala:** Kurang lebih `query_database` 160 sampai 170,
  `puncak_query_per_detik` 60 sampai 70, dua gelombang berjarak sekitar 15
  detik.
- **Petunjuk 1 (penuntun):** Kapan tiap key disimpan, dan kapan ia habis?
- **Petunjuk 2 (arah):** Ada dua hal: waktu habis yang serentak, dan lebih dari
  satu query untuk key yang sama.
- **Akar masalah:** Semua key disimpan hampir bersamaan dengan TTL sama, lalu
  habis bersamaan. Tidak ada pembatas pengambil data per key.
- **Perbaikan benar:** kerjakan bertahap dan ukur tiap tahap.
  1. Jitter: TTL dasar ditambah acak 0 sampai 50 persen
     (`ThreadLocalRandom.current().nextLong(batas)` memberi angka acak).
  2. Lock: `redis.opsForValue().setIfAbsent("lock:produk:v1:" + id, token,
     Duration.ofSeconds(3))` menjawab `true` bila lock didapat. `token` berasal
     dari `UUID.randomUUID().toString()`.
  3. Yang tidak mendapat lock menunggu 20 milidetik, membaca cache lagi, dan
     mencoba paling banyak 100 kali.
  4. Pemegang lock memeriksa cache sekali lagi, mengambil data, menyimpan, lalu
     melepas lock hanya bila token masih miliknya (`DefaultRedisScript` berisi
     `GET`, bandingkan, `DEL`).

  Ulangi perintah di atas, lalu uji satu key ramai:
  ```
  rc FLUSHDB
  nyala --toko.cache.ttl=15s
  python3 beban.py --produk 1
  ```
  Kurang lebih: 100 produk menjadi `query_database=100` dengan puncak di bawah
  20; satu produk turun dari sekitar 12 query serentak menjadi `1`. Angka mentee
  bisa berbeda.
- **Pemulihan lab:**
  ```
  mati
  rc FLUSHDB
  ```
  Kode perbaikan boleh dipertahankan.
- **Pertanyaan pencegahan:** "Angka apa yang akan Anda perhatikan agar lonjakan
  seperti ini terlihat sebelum pengguna mengeluh?"
