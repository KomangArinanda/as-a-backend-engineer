# Review hasil

Dijalankan di `~/labs/track10/10-03` sesudah tugas mandiri, sebelum Break-it.
Perintah hanya membaca. `J=src/main/java/lab/idp/toko`,
`P=src/main/resources/application.properties`.

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas hasil ada | `ls HASIL.md awal.txt akhir.txt` | Ketiganya tercetak |
| Keadaan awal dicatat | `grep -c GAGAL akhir.txt awal.txt` | `akhir.txt:0`, `awal.txt` lebih dari `0` |
| Semua bukti lulus | `tail -1 akhir.txt` | `SEMUA LULUS` |
| Pemilik alamat diperiksa | `grep -c 'pemilik = ?' $J/AlamatController.java` | `1` |
| SQL tanpa sambungan input | `grep -cE "\+ *kata *\+ *\"%'" $J/CariController.java` | `0` |
| Kolom dipilih | `grep -c 'SELECT \*' $J/ProfilController.java` | `0` |
| Kunci di luar berkas | `grep -c 'kunci-admin=\${' $P` | `1` |
| CORS persis | `grep -c 'setAllowedOriginPatterns' $J/Keamanan.java` | `0` |
| CSRF hanya mati untuk API | `grep -c 'c.disable()' $J/Keamanan.java` | `1` |
| Pustaka diputuskan | `grep -c '<version>1\.9</version>' pom.xml` | `0` |
| Laporan lengkap | `grep -cE '^## (Temuan\|Bukti\|Sisa risiko)' HASIL.md` | `3` |

## Catatan untuk mentor
- `akhir.txt` adalah bukti utama. Bila meragukan, minta mentee menjalankan
  `nyala` lalu `bash bukti.sh` di depan Anda.
- Perbaikan injection dengan menyaring karakter lolos uji biasa tetapi lemah;
  minta memakai `?`.
- Minta mentee menjelaskan mengapa `c.disable()` yang tersisa boleh: rantai API
  tidak memakai cookie.
- `## Sisa risiko` yang baik menyebut misalnya: tanpa HTTPS, tanpa batas
  percobaan login, password latihan tidak di-hash.
