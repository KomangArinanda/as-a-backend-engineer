# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu, dan pastikan tugas mandiri lolos
review. Jangan beri tahu isi `aset/rusak.sh` atau akar masalah sebelum mentee mendiagnosis. Mentee boleh
membaca dan mengubah program di folder `breakit`.

## Skenario 1: "Tagihan grosir tidak cocok"
- **Sabotase (perintah):**
  ```
  cd ~/labs/uang-waktu-encoding
  sh <path-repo>/modules/uang-waktu-encoding/aset/rusak.sh 1
  cd breakit/1
  java -Xmx256m Tagihan.java
  ```
  Ceritakan: "Perjanjian dengan pelanggan: tiap baris pesanan mendapat diskon 7,5%. Bagian keuangan pelanggan
  menghitung total Rp1.311.114 dan menolak membayar angka yang lain."
- **Gejala:** tidak ada error, tetapi program mencetak `Total tagihan : 1310884`, selisih Rp230.
- **Petunjuk 1 (penuntun):** Hitung satu baris dengan kalkulator. Baris mana saja yang berbeda, dan berapa?
- **Petunjuk 2 (arah):** Telusuri nilai tiap langkah untuk satu barang. Pada langkah mana angkanya berubah
  dari angka yang tepat, dan sesudah itu diapakan?
- **Akar masalah:** harga satuan sesudah diskon dibulatkan ke rupiah, baru dikalikan jumlah, sehingga selisih
  pembulatan ikut dikalikan ratusan kali.
- **Perbaikan benar:** kalikan jumlah, harga, dan `(1 - DISKON)` dahulu, lalu `setScale(0, HALF_UP)` sekali per
  baris. Hasil: `739926`, `166500`, `404688`, total `1311114`. **Bukan perbaikan:** menambahkan 230 ke total,
  atau mengganti `RoundingMode` sampai angkanya kebetulan dekat.
- **Pemulihan lab:**
  ```
  cd ~/labs/uang-waktu-encoding
  sh <path-repo>/modules/uang-waktu-encoding/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Contoh angka apa yang harus ada dalam uji agar selisih seperti ini terlihat?"

## Skenario 2: "Laporan harian tidak cocok dengan buku kas"
- **Prasyarat:** skenario 1 dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/uang-waktu-encoding
  sh <path-repo>/modules/uang-waktu-encoding/aset/rusak.sh 2
  cd breakit/2
  java -Xmx256m Harian.java
  ```
  Ceritakan: "`transaksi.csv` berisi `jam di kasir;cabang;jumlah`. Buku kas tiap cabang mencatat: JKT 1 Maret
  50000 dan 2 Maret 40000; MKS 1 Maret 120000 dan 2 Maret 80000; JPR 1 Maret 200000 dan 2 Maret 100000."
- **Gejala:** baris JKT cocok, tetapi `MKS 2026-03-02 : 200000`, `JPR 2026-03-02 : 230000`, dan muncul
  `JPR 2026-03-03 : 70000`. Total seluruh uang tetap sama.
- **Petunjuk 1 (penuntun):** Ambil satu transaksi yang pindah tanggal. Cetak nilainya pada setiap tahap, dari
  teks CSV sampai tanggal.
- **Petunjuk 2 (arah):** Jam pada CSV ditulis oleh siapa, di tempat mana? Apakah program memakai informasi itu
  pada setiap konversi?
- **Akar masalah:** jam setempat semua cabang dibaca sebagai jam Jakarta, lalu diubah ke zona cabang. Waktu
  MKS dan JPR maju satu dan dua jam, sehingga transaksi larut malam berpindah tanggal.
- **Perbaikan benar:** `LocalDateTime.parse(k[0]).atZone(ZONA.get(k[1])).toInstant()`. Hasilnya sama dengan
  buku kas. **Bukan perbaikan:** mengurangi jam secara manual, atau mengubah zona mesin.
- **Pemulihan lab:** sama seperti skenario 1.
- **Pertanyaan pencegahan:** "Jam dan cabang mana yang Anda pilih untuk data uji laporan harian?"

`pulih` tidak menghapus apa pun: folder `breakit` diganti nama menjadi `breakit-selesai-<angka>`.
