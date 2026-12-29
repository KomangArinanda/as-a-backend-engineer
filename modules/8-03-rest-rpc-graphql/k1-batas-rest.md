# K1. Batas REST: over-fetching dan under-fetching [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Kirim bertahap. Sebelum istilah REST, pastikan mentee paham: server, klien, request, response, API, JSON, field.
- **Inti:** Pada gaya REST, tiap benda (resource) punya alamat dan server yang menentukan isinya. Layar bisa menerima data yang tidak dipakai (over-fetching) dan tetap harus bertanya lagi (under-fetching).
- **Mekanisme:** (1) Klien meminta daftar pesanan; isinya nomor pelanggan, bukan nama. (2) Klien memakai nomor itu untuk request berikutnya. (3) Request yang menunggu hasil request lain tidak bisa dikirim bersamaan, sehingga waktu tunggu dijumlahkan.
- **Analogi:** Loket kantin yang hanya memberi biodata lengkap per penjual. Batasnya: server melayani banyak klien sekaligus, tidak seperti satu petugas loket.
- **Salah kaprah umum:** (1) "Satu resource harus satu tabel." Resource adalah benda yang bermakna bagi klien. (2) "Field yang tidak tampil itu aman." Penerima response bisa membaca semuanya.
- **Pendalaman:** [S] Parameter `?fields=`, `include`, dan alamat khusus per layar.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `GET /api/menu` memberi tiga makanan, masing-masing berisi `nama` dan `idPenjual`; nomor penjualnya 7, 8, dan 7. `GET /api/penjual/{id}` memberi `nama` dan `telepon`. Layar menampilkan nama makanan dan nama penjual. Berapa request paling sedikit, mana yang harus menunggu, dan data mana yang berlebih?
- **Pertanyaan varian:** Sekarang daftar menu langsung berisi `namaPenjual`. Apa yang berubah pada jumlah request dan waktu tunggu?
- **Kriteria tuntas:** Tiga request (daftar, penjual 7, penjual 8; 7 cukup sekali); dua request penjual menunggu daftar tetapi boleh bersamaan satu sama lain; `telepon` berlebih. Varian: tinggal satu request, tidak ada tingkat kedua yang menunggu.

## Hands-on
- **Sebelum perintah:** `mulai` menyalakan server; `curl -s "alamat"` mengirim `GET` (`-s` berarti tanpa tampilan proses); `rest.sh` adalah skrip yang berperan sebagai aplikasi: ia bertanya berulang kali lalu menghitung. Toko ini berisi pelanggan, pesanan, item (baris barang dalam pesanan), dan produk.
- **Prediksi (pertanyaan ke mentee):** Berapa panggilan REST yang diperlukan untuk layar daftar pesanan pelanggan 1 (lima pesanan, tiga item tiap pesanan, delapan produk)?
- **Perintah:**
  ```
  cd ~/labs/track8/8-03
  mulai
  curl -s "$B/api/pesanan?pelangganId=1"; echo
  curl -s $B/api/pesanan/101; echo
  curl -s $B/api/pelanggan/1; echo
  curl -s $B/api/produk/1; echo
  sh $A/rest.sh
  ```
- **Hasil diharapkan:** Daftar pesanan tanpa nama pelanggan dan produk; detail berisi `produkId` saja; pelanggan memuat `alamat`, `catatanInternal`, dan field lain yang tidak dipakai layar; lalu `rest     panggilan=15 byte=3501`.
- **Gerbang 2:** Minta mentee menguraikan asal 15 panggilan dan menyebut mana yang harus menunggu panggilan lain.
