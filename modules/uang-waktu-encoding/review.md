# Review hasil

Dijalankan dari `~/labs/uang-waktu-encoding/tugas`. Semua perintah **hanya membaca** (program hanya mencetak).

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls` | `Kasir.java`, `Jadwal.java`, `belanja.csv`, `jadwal.csv`, `catatan.md` |
| Data tidak diubah | `diff belanja.csv <path-repo>/modules/uang-waktu-encoding/aset/lab/belanja.csv` | tidak ada keluaran |
| Jadwal tidak diubah | `diff jadwal.csv <path-repo>/modules/uang-waktu-encoding/aset/lab/jadwal.csv` | tidak ada keluaran |
| Tanpa pecahan biner | `grep -n -w -e double -e float Kasir.java` | tidak ada keluaran |
| Hasil kasir | `java -Xmx256m Kasir.java` | `Subtotal : 103914.00`, `Pajak    : 11431`, `Total    : 115345.00` |
| Huruf dan byte | `java -Xmx256m Kasir.java` | `Kopi Gayo ☕ \| huruf=11 \| byte=13` |
| Hasil jadwal | `java -Xmx256m Jadwal.java` | `Promo malam` menjadi `WIT 01-01 01:00`; jumlah acara `2` (Jakarta) dan `4` (Jayapura) |
| Tidak bergantung zona mesin | `java -Xmx256m -Duser.timezone=Europe/London Jadwal.java` | sama dengan baris di atas |
| Catatan | `cat catatan.md` | hitungan manual, perkiraan jam UTC, dan penjelasan beda 2 dan 4 |

Reviewer juga bertanya: di mana pembulatan terjadi di `Kasir.java`, dan siapa yang berhak menentukan aturannya.
