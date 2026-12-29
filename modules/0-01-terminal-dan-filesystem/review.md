# Review hasil

Dijalankan dari `~/labs/dasar/0-01/tugas` sesudah tugas mandiri selesai. Semua perintah **hanya membaca**.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Folder mata kuliah | `ls kuliah` | `algoritma`, `jadwal.txt`, `kalkulus` |
| Catatan dipindah | `ls kuliah/kalkulus kuliah/algoritma` | `catatan-kalkulus.txt`; `catatan-algoritma.txt` dan `tugas-algoritma.txt` |
| Berkas hilang yang benar | `cat kuliah/algoritma/tugas-algoritma.txt` | `Tugas Algoritma: buat flowchart antrean kantin` |
| Dipindah, bukan disalin | `ls -R unduhan` | tidak ada `tugas-algoritma.txt`, `catatan-*.txt`, `jadwal kuliah.txt` |
| Cadangan jadwal | `cat kuliah/jadwal.txt "arsip/jadwal kuliah.txt"` | dua baris sama: `Senin Kalkulus, Rabu Algoritma` |
| Berkas sementara terhapus | `ls unduhan/sampah.tmp` | `No such file or directory` |
| Laporan | `cat LAPORAN.txt` | tiga baris berawalan `lokasi:`, `perintah:`, `hati-hati:`; lokasi menunjuk `unduhan/lama/semester-1` |

Reviewer juga bertanya: dari folder mana tiap perintah diketik, apa yang terjadi bila jadwal disalin
tanpa tanda kutip, dan mengapa `mv` dipilih dibanding `cp` untuk catatan.
