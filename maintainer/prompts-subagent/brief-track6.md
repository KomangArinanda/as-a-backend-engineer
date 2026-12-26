# Brief tambahan Track 6 (Spring Boot: Layanan Siap Produksi)

Baca DULU `brief-common.md`, lalu `brief-track4.md`. Semua konvensi Track 4 berlaku, dengan perbedaan:
- `track: 6` di frontmatter. Folder kerja mentee `~/labs/spring/<id modul>/`, database `idpspring`.
- Slide: `maintainer/drafts/idp-2027/week-4.pptx.txt`. Koreksi di roadmap bagian "Koreksi untuk draf".
- Tiap modul self-contained: sediakan starter di `aset/`; prasyarat hanya Track 4 (dan yang disebut di spec).
- TIDAK ada tes otomatis (materi testing milik Track 5, dikerjakan agen lain; jangan sentuh `modules/5-*`).
- Tanpa Redis, S3, Kubernetes. Probe diuji lewat healthcheck Compose.
- Port aplikasi 586<n>0 dan DB_PORT 5661<n>, `<n>` = nomor modul (6-01 -> 58610 dan 56611; 6-99 -> 58690 dan 56619).
- Break-it dan lab harus bisa direproduksi tanpa layanan internet selain unduhan dependency dan image.
