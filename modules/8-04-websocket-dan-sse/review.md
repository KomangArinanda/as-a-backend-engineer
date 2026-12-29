# Review hasil

Dijalankan pada `~/labs/track8/8-04` sesudah tugas mandiri selesai. Semua perintah **hanya membaca**
berkas yang sudah disimpan.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| SSE langsung tiba | `grep '^sse' sesudah.txt` | `tipe=ok segera=ya` |
| Melanjutkan sesudah putus | `grep '^resume' sesudah.txt` | `ulang=ya` |
| Heartbeat | `grep '^heartbeat' sesudah.txt` | `sse=ya ws=ya` |
| Tahan sambungan diam | `grep '^diam' sesudah.txt` | `sse=terbuka ws=terbuka` |
| Chat tersiar | `grep '^chat' sesudah.txt` | `siaran=ya` |
| Halaman asing ditolak | `grep '^origin' sesudah.txt` | `sendiri=diterima asing=ditolak` |
| Batas diam tidak dilonggarkan | `grep -h 'proxy_read_timeout' nginx/conf.d/toko.conf` | `15s` |
| Laporan | `grep -cE '^## (SSE\|WebSocket\|Nginx)' LAPORAN.md` | `3` |

Reviewer juga membaca kode dan bertanya dengan bahasa sederhana: di baris mana sambungan yang sudah tutup
dibuang, apa yang terjadi bila satu client sangat lambat, dan mengapa `location` untuk SSE berbeda.
