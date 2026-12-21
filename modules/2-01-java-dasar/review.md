# Review hasil

Dijalankan pada folder `~/labs/java-dasar` (laptop atau VPS). Perintah pemeriksaan
hanya membaca. Baris yang menjalankan program lab aman dan tidak mengubah apa
pun di luar folder itu.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Harga bukan `double` | `grep -c 'double' KatalogMini.java` | `0` |
| Memakai BigDecimal | `grep -c 'BigDecimal' KatalogMini.java` | `1` atau lebih |
| Memakai record | `grep -n 'record Produk' KatalogMini.java` | Ada |
| Memakai interface | `grep -nE 'interface Aturan\|implements Aturan' KatalogMini.java` | Satu `interface` dan minimal dua `implements` |
| Exception sendiri | `grep -n 'extends RuntimeException' KatalogMini.java` | Ada |
| Tidak ada catch kosong | `grep -nE 'catch \(Exception[^)]*\) *\{ *\}' KatalogMini.java` | Tidak ada baris |
| Urutan masuk dijaga | `grep -c 'LinkedHashMap' KatalogMini.java` | `1` atau lebih |
| Hasil benar | `java KatalogMini.java \| tail -1` | `valid=4 error=4 total_nilai=2550029.97` |
| Error punya nomor baris | `java KatalogMini.java \| grep -c '^baris [0-9]'` | `4` |
| Catatan ditulis | `wc -l NOTES.md` | Sekitar 5 baris atau lebih |

## Catatan untuk mentor
- Cek tidak hanya keluaran: buka berkas dan lihat apakah tiap `catch`
  menangani tipe yang spesifik dan mencatat alasan.
- `grep` untuk `catch` kosong hanya menangkap bentuk satu baris. Cek juga blok
  `catch` yang berisi komentar saja.
- Kalau total_nilai berbeda dari angka di atas, curigai `double` atau
  pembulatan, bukan "selisih kecil yang wajar".
