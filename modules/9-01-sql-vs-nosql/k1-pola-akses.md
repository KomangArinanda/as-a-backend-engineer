# K1. Pola akses menentukan pilihan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Pola akses (access pattern) adalah daftar cara aplikasi membaca dan
  menulis data: kunci apa yang dipakai mencari, data apa yang kembali bersama,
  seberapa sering, dan aturan apa yang harus selalu benar. Penyimpanan dipilih
  dari daftar itu, bukan dari popularitas produk.
- **Mekanisme:** Database cepat bila jalur fisiknya cocok dengan cara data
  dicari. Index pada `(pelanggan_id, dibuat_pada)` melayani "riwayat pelanggan
  ini", tetapi tidak membantu "pesanan dengan total tertentu". Tiap pola akses
  dicatat dengan: (1) masukan dan keluaran, (2) frekuensi baca dan tulis,
  (3) batas latency, (4) aturan konsistensi (apa yang tidak boleh berbeda),
  (5) pertumbuhan data, (6) apakah pertanyaannya sudah diketahui atau baru akan
  muncul nanti. Model relasional fleksibel untuk pertanyaan baru. Banyak model
  NoSQL sangat efisien untuk pertanyaan yang sudah diketahui, dan mahal untuk
  pertanyaan di luar itu.
- **Analogi:** Menata gudang. Rak menurut nomor pesanan memudahkan mengambil satu
  pesanan, tetapi menyulitkan "semua barang yang akan kedaluwarsa". Analogi
  berhenti di sini: database boleh punya beberapa index, gudang hanya punya satu
  susunan fisik.
- **Contoh konkret:** "Tampilkan 10 pesanan terakhir pelanggan 430" sering
  dipanggil dan kuncinya `pelanggan_id`. "Cari pesanan bernilai 106000" jarang,
  dipakai saat rekonsiliasi, dan tidak perlu index bila boleh lambat.
- **Salah kaprah umum:** (1) "NoSQL lebih cepat." Cepat untuk pola yang
  dirancang baginya. (2) "Data kami berbentuk JSON, jadi perlu document
  database." Bentuk di API tidak sama dengan cara data dicari. (3) "Skala
  nanti besar, jadi pilih sekarang." Tanpa angka, itu tebakan.
- **Pendalaman:** [S] Ukur pola akses dari log query dan metrik aplikasi.
  [B] Rasio baca dan tulis memengaruhi pilihan struktur (B-tree vs LSM-tree).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim apotek ingin memakai document database karena "resep itu
  berbentuk dokumen". Kebutuhannya: kasir mencatat penjualan, apoteker membuka
  resep pasien, manajer meminta daftar obat yang kedaluwarsa bulan depan. Apa
  yang Anda kumpulkan sebelum setuju, dan pola mana yang paling berisiko bila
  data disimpan per resep?
- **Pertanyaan varian:** Aplikasi parkir menyimpan satu dokumen per kendaraan
  berisi seluruh riwayat masuk dan keluar. Petugas sekarang ingin tahu kendaraan
  mana yang sedang berada di gedung. Apa yang terjadi pada query itu, dan apa
  yang seharusnya ditanyakan saat desain?
- **Kriteria tuntas:** Menyebut daftar pola akses lengkap dengan kunci pencarian,
  frekuensi, dan aturan konsistensi. Melihat bahwa daftar kedaluwarsa mencari
  menurut obat dan tanggal, bukan resep, sehingga tiap dokumen harus dibuka.
  Penjualan dan stok harus berubah bersama. Varian: query harus membuka seluruh
  dokumen kecuali ada index atau struktur yang dirancang untuk status "sedang
  parkir".
- **Jawaban keliru yang lazim:** "Document database lebih fleksibel, jadi aman."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Ada index `(pelanggan_id, dibuat_pada)`.
  Rencana query apa yang dipilih untuk "10 pesanan terakhir pelanggan 430", dan
  untuk "pesanan dengan total 106000"?
- **Perintah:** (di `~/labs/track9/9-01`, `pm` sudah didefinisikan)
  ```
  pm -c "EXPLAIN (COSTS OFF) SELECT kode, total FROM pesanan WHERE pelanggan_id = 430 ORDER BY dibuat_pada DESC LIMIT 10"
  pm -c "EXPLAIN (COSTS OFF) SELECT kode FROM pesanan WHERE total = 106000"
  pm -c "SELECT count(*) FROM pesanan WHERE pelanggan_id = 430"
  pm -c "SELECT count(*) FROM pesanan WHERE total = 106000"
  ```
- **Hasil diharapkan:** Query pertama memakai `pesanan_pelanggan_waktu`
  (`Bitmap Index Scan`, lalu `Sort`). Query kedua `Seq Scan on pesanan`.
  Jumlahnya `10` dan `33`. Bentuk rencana bisa sedikit berbeda di mesin Anda,
  yang tetap: hanya query pertama yang terbantu index.
- **Gerbang 2:** Index dibuat untuk pola akses tertentu. Query kedua memeriksa
  20.000 baris untuk menemukan 33. Itu wajar bila jarang dijalankan.
