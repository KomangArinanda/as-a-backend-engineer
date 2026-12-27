# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/java-dasar` (laptop atau VPS).

## Hasil akhir
Program `KatalogMini.java` yang membaca `produk.csv`, memeriksa tiap baris,
menyimpan yang valid, dan melaporkan yang gagal **dengan nomor baris dan
alasannya**. Tidak ada baris yang hilang diam-diam, dan total nilai persediaan
tepat sampai sen.

## Langkah
Catatan: kalau `KatalogMini.java` berisi beberapa kelas, taruh kelas `KatalogMini` (yang punya `main`) paling atas.
`java KatalogMini.java` menjalankan kelas pertama di berkas.

1. Buat `produk.csv` (pemisah titik koma, kolom: id;nama;harga;stok):
   ```
   1;Kaus;75000.50;10
   2;Topi;45000;0
   3;Jaket;abc;5
   4;Tas;120000;-3
   2;Sepatu;300000;4
   5;Kaos Kaki;15000.25;100
   6;Syal;50000
   7;Ikat Pinggang;99999.99;3
   ```
2. Buat `record Produk(int id, String nama, BigDecimal harga, int stok)`.
   Harga **harus** `BigDecimal`, bukan `double`.
3. Buat interface `Aturan` dengan satu method `periksa(Produk p)`, dan dua
   implementasi: `HargaPositif` dan `StokTidakNegatif`. Aturan yang
   dilanggar melempar exception buatanmu sendiri (`DataTidakValid`, turunan
   `RuntimeException`) dengan pesan yang jelas.
4. Tulis method `baca(String baris)` yang memecah baris, memeriksa jumlah kolom
   (harus 4), lalu mengubahnya menjadi `Produk`. Angka yang salah menghasilkan
   `NumberFormatException`.
5. Di `main`: baca semua baris, proses satu per satu. Simpan yang valid di
   `Map<Integer, Produk>` (kunci `id`, urutan masuk dijaga). `id` ganda
   dihitung sebagai error. Tangkap hanya tipe exception yang kamu tahu, **jangan
   memakai `catch (Exception e)` kosong**.
6. Catat tiap error sebagai teks `baris N: alasan` di sebuah `List<String>`.
7. Hitung total nilai persediaan (harga × stok semua produk valid) dengan
   `BigDecimal`. Cetak semua error, lalu satu baris terakhir persis:
   `valid=<n> error=<n> total_nilai=<angka>` (pakai `toPlainString()`).
8. Tulis `NOTES.md` (5-8 baris, kata sendiri): kenapa harga tidak boleh
   `double`, kenapa kamu memakai record, apa gunanya interface `Aturan`, dan
   kenapa `catch` kosong berbahaya.

## Petunjuk khusus modul
- Langkah 4 macet: "Apa yang `split(";")` kembalikan kalau barisnya
  kurang kolom? Periksa dulu sebelum mengakses indeks."
- Langkah 5 macet: "Exception mana yang dilempar oleh `Integer.parseInt("abc")`?
  Apakah itu checked atau unchecked?"
- Langkah 7 macet: "Kenapa `harga * stok` tidak bisa ditulis dengan `*` untuk
  `BigDecimal`? Cari method yang tepat."
