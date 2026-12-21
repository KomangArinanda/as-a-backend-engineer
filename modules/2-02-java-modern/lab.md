# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/java-modern` (laptop atau VPS).

## Hasil akhir
Program `LaporanPenjualan.java` yang membuat laporan dari enam pesanan: total
per pelanggan, total per tanggal (zona Jakarta), pelanggan terbesar, dan
pencarian pesanan yang aman. Tanpa loop bersarang, tanpa `Optional.get()`,
tanpa `String` untuk status, dan tanggalnya cocok dengan zona bisnis.

## Langkah
1. Buat `enum Status { BARU, DIBAYAR, DIKIRIM, BATAL }` dengan method
   `aktif()` (`BATAL` tidak aktif). Buat `record Pesanan(int id, String
   pelanggan, Status status, BigDecimal total, Instant dibuat)`.
2. Isi data enam pesanan di method `data()` (kolom: id, pelanggan, status,
   total, waktu UTC):
   ```
   1 Ani   DIBAYAR 150000.50 2026-03-01T16:30:00Z
   2 Budi  DIKIRIM 200000    2026-03-01T17:30:00Z
   3 Ani   BATAL    99000     2026-03-02T03:00:00Z
   4 Citra DIBAYAR 75000.25  2026-03-02T10:00:00Z
   5 Budi  BARU     50000     2026-03-02T18:00:00Z
   6 Ani   DIKIRIM 300000    2026-03-03T05:00:00Z
   ```
3. **Versi loop dulu (golden):** tulis laporan dengan loop biasa. Simpan
   keluarannya ke `golden.txt` (`java LaporanPenjualan.java > golden.txt`).
4. **Refaktor ke Stream:** ganti semua loop dengan stream dan lambda
   (`filter`, `groupingBy`, `reducing(BigDecimal.ZERO, ..., BigDecimal::add)`,
   `sorted`). Keluarannya harus **identik** dengan `golden.txt`.
5. Kelompokkan per tanggal dengan zona `Asia/Jakarta`
   (`dibuat().atZone(WIB).toLocalDate()`), urut menurut tanggal.
6. Cari pelanggan dengan total terbesar memakai `max(...)` yang
   mengembalikan `Optional`, dan buat `cari(id)` yang mengembalikan
   `Optional<Pesanan>`. Jangan memakai `get()`: pakai `map` dan `orElse`.
7. Cetak persis format ini (hanya pesanan **aktif** yang dihitung):
   ```
   aktif=5
   pelanggan Ani 450000.50
   pelanggan Budi 250000
   pelanggan Citra 75000.25
   tanggal 2026-03-01 150000.50
   tanggal 2026-03-02 275000.25
   tanggal 2026-03-03 350000
   terbesar Ani
   id 4 Citra
   id 99 tidak ditemukan
   ```
   (Pelanggan urut dari total terbesar. Pakai `toPlainString()` untuk angka.)
8. Tulis `NOTES.md` (5-8 baris, kata sendiri): kenapa total per tanggal bisa
   berbeda kalau pakai UTC, kenapa `Optional.get()` berbahaya, apa untungnya
   enum dibanding String, dan kapan loop biasa masih lebih baik.

## Petunjuk khusus modul
- Langkah 4 macet: "Tulis dulu apa hasil yang kamu mau, lalu pilih operasi
  stream yang menghasilkannya. Jangan menerjemahkan loop baris demi baris."
- Langkah 5 macet: "Pesanan nomor 2 dibuat 17:30 UTC. Jam berapa itu di
  Jakarta, dan tanggal berapa?"
- Langkah 6 macet: "Method apa di `Optional` yang memberi nilai pengganti
  tanpa meledak?"
