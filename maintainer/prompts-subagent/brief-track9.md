# Brief tambahan Track 9 (Data Store)

Baca DULU `brief-common.md`, lalu `brief-track4.md`. Konvensi Track 4 berlaku, dengan perbedaan:
- `track: 9` di frontmatter. Folder kerja mentee `~/labs/track9/<id modul>/`.
- Draf slide tidak ada untuk track ini: sumbernya dokumentasi resmi versi referensi. Verifikasi dengan menjalankan.
- Tiap modul self-contained dengan starter di `aset/`. Tidak ada Kubernetes atau layanan cloud.
- Port aplikasi 589<n>0 dan DB_PORT 5691<n>, `<n>` = nomor modul (checkpoint memakai 9).
- Redis, MongoDB, Elasticsearch: tag image dari tabel "Versi referensi" README. Data kecil, memori container dibatasi.
- Elasticsearch satu node, heap maksimal 512m. Cek `free -m` dulu; jangan jalankan bersamaan dengan lab database lain.
- Container `redis` milik pengguna jangan disentuh; pakai port host sendiri.
