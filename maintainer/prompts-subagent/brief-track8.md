# Brief tambahan Track 8 (Traffic dan API)

Baca DULU `brief-common.md`, lalu `brief-track4.md`. Konvensi Track 4 berlaku, dengan perbedaan:
- `track: 8` di frontmatter. Folder kerja mentee `~/labs/track8/<id modul>/`.
- Draf slide tidak ada untuk track ini: sumbernya dokumentasi resmi versi referensi. Verifikasi dengan menjalankan.
- Tiap modul self-contained dengan starter di `aset/`. Tidak ada Kubernetes atau layanan cloud.
- Port aplikasi 588<n>0 dan DB_PORT 5681<n>, `<n>` = nomor modul (checkpoint memakai 9).
- Reverse proxy lokal memakai Nginx di Compose; tidak menyentuh Nginx host. CDN hanya konsep.

## Bahasa (menggantikan `protocol/voice.md` untuk Track 8-10)
- Bahasa Indonesia yang natural dan formal. Sapa pembaca dengan "Anda". Tanpa slang, kata gaul, singkatan chat, atau kiasan yang aneh.
- Istilah teknis tetap dalam bahasa Inggris (cache, request, replica, index, load balancer, dan seterusnya). Jangan diterjemahkan.
- Jelaskan istilah saat pertama muncul. Kalimat pendek, aktif, dan jelas.
- Berlaku juga untuk halaman HTML, termasuk pesan maskot dan kuis.
