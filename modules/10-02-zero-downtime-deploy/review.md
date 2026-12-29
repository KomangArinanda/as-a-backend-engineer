# Review hasil

Dijalankan di `~/labs/track10/10-02` sesudah tugas mandiri, sebelum Break-it. Perintah hanya membaca.

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls HASIL.md rilis/toko-v1.jar rilis/toko-v2.jar` | ketiganya tercetak |
| TODO deploy | `grep -c 'TODO' deploy.sh` | `0` (atau hanya komentar buatan sendiri) |
| Keluar lalu masuk Nginx | `grep -cE '^atur "\$PORT" (down\|aktif)' deploy.sh` | `2` |
| Berhenti sopan | `grep -cE 'KILL\|kill -9' deploy.sh` | `0` |
| Menunggu siap | `grep -c '^tunggu_siap' deploy.sh` | `1` |
| Deploy tanpa gagal | `tail -1 beban.log` | berakhir `gagal: 0` |
| Rollback tanpa gagal | `tail -1 rollback.log` | berakhir `gagal: 0` |
| Expand saja | `pm -d toko -Atc "SELECT count(*) FROM information_schema.columns WHERE table_name='produk' AND column_name IN ('nama','nama_produk')"` | `2` |
| Backfill | `pm -d toko -Atc 'SELECT count(*) FROM produk WHERE nama IS DISTINCT FROM nama_produk'` | `0` |
| Catatan | `grep -cE '^## (Urutan deploy\|Mengapa nol gagal\|Kapan contract)' HASIL.md` | `3` |

## Catatan untuk mentor
- `deploy.sh` yang ditulis berbeda (misalnya memakai `$1`) boleh, asalkan urutannya: keluarkan, hentikan dengan
  `SIGTERM`, nyalakan, tunggu readiness, masukkan. Baca skripnya bila angka di tabel tidak cocok.
- `## Kapan contract` yang baik menyebut: semua instance memakai versi yang membaca `nama_produk`, tidak akan
  rollback ke versi 1, tidak ada program lain yang membaca `nama`, dan trigger ikut dihapus.
- `gagal: 0` berlaku untuk beban kecil di lab; itu bukan jaminan untuk semua keadaan.
