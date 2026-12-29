# Brief tambahan Track 8 (Traffic dan API)

Baca DULU `brief-common.md`, lalu `brief-track4.md`. Konvensi Track 4 berlaku, dengan perbedaan:
- `track: 8` di frontmatter. Folder kerja mentee `~/labs/track8/<id modul>/`.
- Draf slide tidak ada untuk track ini: sumbernya dokumentasi resmi versi referensi. Verifikasi dengan menjalankan.
- Tiap modul self-contained dengan starter di `aset/`. Tidak ada Kubernetes atau layanan cloud.
- Port aplikasi 588<n>0 dan DB_PORT 5681<n>, `<n>` = nomor modul (checkpoint memakai 9).
- Reverse proxy lokal memakai Nginx di Compose; tidak menyentuh Nginx host. CDN hanya konsep.
