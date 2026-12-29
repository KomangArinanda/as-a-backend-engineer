# Break-it

Hanya di lab (`~/labs/track9/9-07`). Jalankan skill `preflight` (kategori
Break-it) dulu. Tugas mandiri harus sudah lolos review hasil. Jangan memberi
tahu mentee isi `rusak.sh`. Jelaskan dulu: break-it berarti sesuatu sengaja
dibuat bermasalah agar Anda berlatih mencari sebabnya.

## Skenario 1: Pesanan baru "hilang"
- **Prasyarat:** review hasil lolos, `aplikasi siap`.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  nyala
  curl -s -X POST 'localhost:58970/api/pesanan?pemesan=Udin&menu=3'; echo
  curl -s localhost:58970/api/pesanan/<id dari baris atas>; echo
  ```
  Beri tahu mentee: "Pelanggan memesan, mendapat nomor, tetapi halaman pesanannya
  kosong. Cari penyebabnya."
- **Gejala:** `POST` menjawab `{"id":...}`, sedangkan `GET` langsung sesudahnya
  menjawab `"pesanan":[]` dengan `"dari":"replica"`. Sekitar 10 detik kemudian
  pesanan yang sama muncul.
- **Petunjuk 1 (penuntun):** Data ditulis di server mana, dan dibaca dari mana?
- **Petunjuk 2 (arah):** Hitung baris itu dengan `pp` dan `pr`. Lalu lihat
  `pr -Atc "show recovery_min_apply_delay"`.
- **Akar masalah:** Replica menerapkan perubahan 10 detik terlambat, dan aplikasi
  membaca pesanan yang baru dibuat dari replica (*read-after-write*).
- **Perbaikan benar:** di method `satu`, baca dari `primary`; `menu` tetap ke
  replica. Menunggu dengan `sleep` di aplikasi hanya menebak lama lag. Pilihan
  lain: `remote_apply` pada transaksi tertentu, dengan biaya waktu tunggu.
  `nyala`, ulangi: pesanan langsung tampil dengan `"dari":"primary"`.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Angka apa yang Anda pantau supaya lag diketahui
  sebelum pelanggan mengeluh?"

## Skenario 2: Primary mati
- **Prasyarat:** skenario 1 dipulihkan, `aplikasi siap`.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 2
  curl -s localhost:58970/api/menu; echo
  curl -s -X POST 'localhost:58970/api/pesanan?pemesan=Budi&menu=2'; echo
  ```
  Beri tahu mentee: "Menu masih tampil, tetapi tidak ada yang bisa memesan.
  Pulihkan pemesanan."
- **Gejala:** menu menjawab dari `replica`; `POST` menjawab `500` sesudah kurang
  lebih 2 detik.
- **Petunjuk 1 (penuntun):** Server mana yang masih hidup? `docker compose ps -a`.
- **Petunjuk 2 (arah):** Di `a.log` ada `Connection refused`. Bisakah replica
  diubah menjadi server yang menerima tulisan?
- **Akar masalah:** Primary berhenti. Replica tidak mengambil alih sendiri.
- **Perbaikan benar:** pastikan primary lama tetap mati, promosikan, lalu arahkan
  tulisan ke server baru.
  ```
  docker compose ps -a
  pr -c "select pg_promote()"
  pr -Atc "select pg_is_in_recovery()"
  export PRIMARY_PORT=56927; nyala
  curl -s -X POST 'localhost:58970/api/pesanan?pemesan=Budi&menu=2'; echo
  ```
  Hasil: `exited` untuk primary, `t`, `f`, lalu pemesanan berhasil. Nomor `id`
  bisa melompat jauh; itu wajar pada sequence sesudah promosi. Sebelum mengubah
  `PRIMARY_PORT`, `POST` tetap `500` walau promosi sudah dilakukan.
- **Pemulihan lab:** data latihan di memori dibuat ulang dari awal.
  ```
  mati; unset PRIMARY_PORT
  docker compose down
  docker compose up -d --wait
  ```
- **Pertanyaan pencegahan:** "Siapa yang memutuskan promosi, dan bukti apa yang ia
  perlukan bahwa primary lama benar-benar mati?"
