# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu, dan pastikan tugas mandiri lolos
review. Jangan beri tahu isi `aset/rusak.sh` atau akar masalah sebelum mentee mendiagnosis.

## Skenario 1: "Daftar tunggakan tidak kunjung keluar"
- **Sabotase (perintah):**
  ```
  cd ~/labs/struktur-data
  sh <path-repo>/modules/struktur-data/aset/rusak.sh 1
  cd breakit/1
  java -Xmx256m Tunggakan 10000
  java -Xmx256m Tunggakan 100000
  ```
  Ceritakan: "Semester lalu daftar ini cepat. Sejak peserta bertambah banyak, panitia menunggu lama."
- **Gejala:** hasil benar (`5000` dan `50000` belum bayar), tetapi waktunya tumbuh jauh lebih dari sepuluh kali
  (di mesin penulis kurang lebih 0,1 detik lalu 9 detik).
- **Petunjuk 1 (penuntun):** Ukur juga 40000. Bagaimana waktunya tumbuh?
- **Petunjuk 2 (arah):** Baris mana yang diapit pengukur waktu? Apa yang harus dilakukan komputer di baliknya?
- **Akar masalah:** `belum.removeAll(sudahBayar)` memeriksa tiap peserta dengan `sudahBayar.contains`, dan
  `sudahBayar` adalah `ArrayList`. Loop bersarang tersembunyi di dalam satu pemanggilan.
- **Perbaikan benar:** `belum.removeAll(new java.util.HashSet<>(sudahBayar));`, lalu `javac Tunggakan.java` dan
  jalankan lagi: `50000` sama, waktu turun ke puluhan milidetik. **Bukan perbaikan:** menambah `-Xmx`.
- **Pemulihan lab:**
  ```
  cd ~/labs/struktur-data
  sh <path-repo>/modules/struktur-data/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Uji dengan ukuran data berapa yang akan memperlihatkan ini sebelum dipakai?"

## Skenario 2: "Rekap stok pecah-pecah"
- **Prasyarat:** skenario 1 dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/struktur-data
  sh <path-repo>/modules/struktur-data/aset/rusak.sh 2
  cd breakit/2
  java -Xmx256m Stok
  ```
  Ceritakan: "Ada tiga kombinasi toko dan barang. Stok Buku di Denpasar seharusnya 16."
- **Gejala:** `Baris rekap         : 5` (harapan 3) dan `Stok Buku Denpasar  : null`, tanpa error.
- **Petunjuk 1 (penuntun):** Cetak isi `stok`. Apa yang tampak sama tetapi dihitung terpisah?
- **Petunjuk 2 (arah):** Bagaimana `HashMap` memutuskan bahwa dua key itu sama? Coba
  `new Kunci("a","b").equals(new Kunci("a","b"))`, dan buka lagi modul 2-01 tentang class.
- **Akar masalah:** class `Kunci` tidak meng-override `equals` dan `hashCode`, sehingga dua objek berisi sama
  dianggap key berbeda. `toString` membuatnya tampak sama.
- **Perbaikan benar:** jadikan `record Kunci(String toko, String barang)` (pertahankan `toString` bila mau),
  atau tulis `equals` dan `hashCode` dari kedua field. Hasil: 3 baris, stok 16. **Bukan perbaikan:** memakai
  `toString()` hanya pada `get`, atau menulis `equals` tanpa `hashCode`.
- **Pemulihan lab:** sama seperti skenario 1.
- **Pertanyaan pencegahan:** "Uji apa yang akan menangkap ini sebelum rekap dipakai?"

`pulih` tidak menghapus apa pun: folder `breakit` diganti nama menjadi `breakit-selesai-<angka>`.
