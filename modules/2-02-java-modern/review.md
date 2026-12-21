# Review hasil

Dijalankan pada folder `~/labs/java-modern` (laptop atau VPS). Perintah pemeriksaan
hanya membaca. Baris yang menjalankan program lab aman dan tidak mengubah apa
pun di luar folder itu.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Memakai enum | `grep -n 'enum Status' LaporanPenjualan.java` | Ada |
| Status bukan String | `grep -c 'String status' LaporanPenjualan.java` | `0` |
| Memakai Stream | `grep -c '\.stream()' LaporanPenjualan.java` | `3` atau lebih |
| Tidak ada `get()` kosong | `grep -nE 'Optional.*\.get\(\)\|\)\.get\(\)' LaporanPenjualan.java` | Tidak ada baris |
| Memakai Optional | `grep -c 'Optional' LaporanPenjualan.java` | `1` atau lebih |
| Zona bisnis | `grep -n 'Asia/Jakarta' LaporanPenjualan.java` | Ada |
| Tidak memakai UTC untuk tanggal | `grep -c 'ZoneOffset.UTC' LaporanPenjualan.java` | `0` |
| Uang bukan double | `grep -c 'double' LaporanPenjualan.java` | `0` |
| Hasil benar | `java LaporanPenjualan.java` | Sembilan baris persis seperti di `lab.md` langkah 7 |
| Sama dengan golden | `java LaporanPenjualan.java \| diff - golden.txt && echo SAMA` | `SAMA` |
| Catatan ditulis | `wc -l NOTES.md` | Sekitar 5 baris atau lebih |

## Catatan untuk mentor
- `golden.txt` dibuat dari versi **loop**, jadi `diff` bukti bahwa refaktor
  tidak mengubah hasil. Kalau mentee menimpa `golden.txt` dengan versi stream
  tanpa memeriksa, tanya bagaimana ia tahu hasilnya benar.
- `grep` untuk `get()` tidak sempurna. Buka berkas dan cek manual.
- Jangan loloskan kalau tanggal dikelompokkan dengan UTC, walau angkanya
  kebetulan sama untuk sebagian baris.
