# K3. Query lintas shard [W] dan rebalancing [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** menghitung uang dari dua kotak harus membuka keduanya.
- **Inti:** query yang tidak menyebut shard key harus ditanyakan ke semua shard
  lalu digabung (*scatter-gather*). Menambah shard memaksa sebagian data pindah
  (*rebalancing*).
- **Istilah:** *scatter-gather*, *rebalancing*, *bucket*.
- **Analogi:** ketua kelas mengumpulkan hitungan tiap baris. Analogi berhenti di
  sini: shard bisa tidak menjawab, sehingga total tidak lengkap.
- **Mekanisme:**
  1. Router mengirim query ke tiap shard.
  2. Hasil digabung di aplikasi: jumlah dijumlahkan, rata-rata dari jumlah dan banyak.
  3. Transaksi yang menyentuh dua shard tidak otomatis atomic.
  4. Rebalancing: kunci dipetakan ke bucket, bucket dipetakan ke shard.
- **Salah kaprah umum:** "Rata-rata total sama dengan rata-rata dari rata-rata."
  "Menambah shard tinggal menyalakan server."
- **Rangkuman:** hindari query lintas shard pada jalur sibuk; gabungkan dengan
  benar; pakai bucket agar pemindahan sedikit.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Data penjualan dibagi ke empat shard menurut pembeli. Aplikasi ingin daftar sepuluh produk terlaris. Mengapa mengambil sepuluh teratas dari tiap shard lalu menggabungkannya bisa salah?
- **Pertanyaan varian:** Bagaimana menghitung nilai terbesar (maksimum) dari semua shard, dan apakah cara "ambil maksimum tiap shard" aman?
- **Kriteria tuntas:** Produk yang peringkatnya ke-11 di tiap shard bisa memiliki total terbesar; harus menggabungkan jumlah per produk dahulu. Varian: aman, maksimum dari maksimum adalah maksimum.
- **Jawaban keliru yang lazim:** "Gabungkan saja empat daftar itu."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila shard bertambah dari 2 menjadi 3 dengan aturan sisa bagi, kira-kira berapa bagian kunci yang pindah?
- **Perintah:**
  ```
  q0 -q -c "create table jualan (toko int, total int)" -c "insert into jualan values (1,10000),(2,5000),(1,7000)"
  q1 -q -c "create table jualan (toko int, total int)" -c "insert into jualan values (1,3000),(2,8000)"
  q0 -Atc "select coalesce(sum(total),0) from jualan where toko = 1"
  q1 -Atc "select coalesce(sum(total),0) from jualan where toko = 1"
  java -Xmx64m Pindah.java
  ```
- **Hasil diharapkan:** `17000` dari `s0`, `3000` dari `s1`; total toko 1 adalah 20000. Program mencetak `modulo : 8000 dari 12000 kunci pindah` dan `bucket : 4000 dari 12000 kunci pindah`.
- **Gerbang 2:** Tanpa bertanya ke kedua shard, total toko kurang. Bucket memindahkan lebih sedikit.
