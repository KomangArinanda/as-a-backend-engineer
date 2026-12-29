Tulis modul **docker-dasar** untuk repo mentoring di <REPO>.

LANGKAH PERTAMA: baca `<REPO>/maintainer/prompts-subagent/brief-tambahan.md` (dan brief yang dirujuknya). Scratch: `<SCRATCH>/labs/docker-dasar`.

## Spesifikasi modul
- Folder `modules/docker-dasar/`, id `docker-dasar`, track 6, env any, sekitar 300m, prereqs [0-05, 0-06], status draft.
- Judul: "Image, Container, Dockerfile".
- Konsep: masalah "di laptop saya jalan"; image dan container; Dockerfile dan layer; port dan environment; volume; Compose.
- Lab: Membungkus satu aplikasi Java kecil tanpa dependency, lalu menambah database lewat Compose.
- Break-it (2): (1) data hilang karena tanpa volume; (2) aplikasi tidak bisa diakses karena mendengarkan di localhost.
- Review read-only, Debrief transfer.

Verifikasi semuanya dengan menjalankan; yang tidak bisa diberi TODO(verify). Jangan git add/commit.
