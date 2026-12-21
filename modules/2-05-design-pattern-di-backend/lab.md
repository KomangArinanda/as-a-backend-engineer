# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/pola` (laptop atau VPS).

## Hasil akhir
Program `Checkout.java` yang menghitung biaya pembayaran untuk empat pesanan.
Cara hitung biaya dibuat dengan Strategy, objek dibuat lewat Factory, pesanan
disusun dengan Builder, log dan diskon dipasang sebagai Decorator, dan
konfigurasi memakai Singleton yang tidak menyimpan data per request. Tidak ada
`if/else` berantai untuk memilih metode.

## Langkah
1. **Versi `if/else` dulu (golden):** tulis `biayaLama(String metode, BigDecimal
   jumlah)` dengan `if/else` untuk `TRANSFER` (tetap 2500), `KARTU` (2,9%),
   dan `EWALLET` (1,5%), dibulatkan ke rupiah penuh. Cetak ketiganya untuk
   jumlah 100000 ke `golden.txt`.
2. **Strategy:** buat `interface Metode { BigDecimal biaya(BigDecimal jumlah); }`
   dan implementasi untuk biaya tetap dan biaya persen (record). Hasilnya untuk
   tiga metode harus sama dengan `golden.txt`.
3. **Factory:** buat `static Metode dari(String kode)`. Kode asing melempar
   `IllegalArgumentException("metode tidak dikenal: " + kode)`. Hapus `if/else`
   dari langkah 1.
4. **Builder:** buat `record Pesanan(id, pelanggan, jumlah, metode)` dengan
   `Builder` bersarang. `build()` menolak: `id` kosong (`id wajib`), `pelanggan`
   kosong (`pelanggan wajib`), jumlah nol atau negatif (`jumlah harus positif`),
   dan metode yang tidak dikenal (pakai `dari(...)`).
5. **Decorator:** buat `PakaiDiskon(Metode, BigDecimal)` yang mengurangi biaya
   (hasil tidak boleh negatif) dan `PakaiLog(Metode, String)` yang mencetak
   `log <metode> <jumlah> -> <hasil>`. Pelanggan Ani mendapat diskon 1000.
   Log dipasang **paling luar**.
6. **Singleton:** buat `enum Konfigurasi` dengan satu konstanta `INSTANCE` dan
   satu field `mataUang = "IDR"`. Jangan menaruh data pesanan di dalamnya.
7. Siapkan empat pesanan lewat Builder: `P1` Ani 100000 `KARTU`, `P2` Budi
   100000 `TRANSFER`, `P3` Citra 100000 `QRIS`, `P4` tanpa pelanggan 100000
   `KARTU`. Tangkap `RuntimeException` per pesanan supaya satu pesanan buruk
   tidak menghentikan yang lain. Keluarannya persis:
   ```
   log KARTU 100000 -> 1900
   P1 Ani KARTU biaya=1900
   log TRANSFER 100000 -> 2500
   P2 Budi TRANSFER biaya=2500
   tolak P3: metode tidak dikenal: QRIS
   tolak P4: pelanggan wajib
   mata uang IDR
   ```
8. **[S] Bonus:** tambahkan Observer: setelah pesanan sukses, panggil dua
   pendengar (cetak `email P1` dan `audit P1`) lewat `List<Consumer<Pesanan>>`,
   dengan penanganan error per pendengar.
9. Tulis `NOTES.md` (5-8 baris, kata sendiri): apa yang berubah di `Checkout`
   kalau metode `QRIS` ditambahkan, kenapa `Konfigurasi` aman jadi singleton,
   dan kapan `if/else` dua cabang masih lebih baik daripada Strategy.

## Petunjuk khusus modul
- Langkah 2 macet: "Tulis dulu apa yang sama dari tiga metode itu (masukan dan
  keluaran), lalu apa yang beda."
- Langkah 4 macet: "Di mana tempat yang dilewati semua pesanan sebelum
  menjadi objek jadi? Taruh aturan di sana."
- Langkah 5 macet: "Siapa yang harus melihat angka akhir: log di dalam atau
  di luar diskon?"
- Langkah 7 macet: "`P4` tidak punya pelanggan. Di baris mana error-nya
  muncul, dan siapa yang menangkapnya?"
