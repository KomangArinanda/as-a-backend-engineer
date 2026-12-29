# Review hasil

Dijalankan sesudah tugas mandiri, dari `~/labs/dasar/0-99/papan`, dengan server mentee sudah dimatikan.
Perintah di tabel hanya membaca.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Semua tersimpan | `git status --short` | tidak ada keluaran |
| Sudah di-push | `git status` | memuat `up to date with 'origin/main'` |
| Riwayat jelas | `git log --oneline` | ada commit perbaikan dengan pesan yang menjelaskan isinya |
| Hasil compile tidak dicatat | `git ls-files '*.class'` | tidak ada keluaran |
| Skrip bisa dijalankan | `ls -l jalankan.sh` | hak pemilik memuat `x`; group dan lainnya tanpa `w` tambahan |
| Data di tempatnya | `cat data/pengumuman.txt` | empat pengumuman asli |
| Aturan tidak diubah | `git log --oneline -- BACA-SAYA.txt` | satu commit saja |
| Server tidak tertinggal | `curl http://127.0.0.1:58995/` | `Failed to connect` |
| Laporan lengkap | `grep -c 'Akar masalah:' LAPORAN.txt` | 5 atau lebih |

## Uji dari clone baru
Menulis hanya di `~/labs/dasar/0-99/periksa/`. Skrip mengambil clone baru dari `gudang.git`, menjalankan
`./jalankan.sh`, memanggilnya, lalu mematikan server yang ia nyalakan sendiri.
```
cd ~/labs/dasar/0-99
sh <path-repo>/modules/0-99-checkpoint/aset/periksa.sh
```
Hasil diharapkan: sembilan baris diawali `ok`, lalu `LOLOS`. Baris `GAGAL` menunjukkan aturan yang belum
terpenuhi; jangan menyebutkan cara memperbaikinya.

Reviewer juga membaca `LAPORAN.txt` dan meminta satu bukti diulang di depannya.
