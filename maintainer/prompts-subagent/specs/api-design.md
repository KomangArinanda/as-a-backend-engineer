Tulis modul **api-design** untuk repo mentoring di <REPO>.

LANGKAH PERTAMA: baca `<REPO>/maintainer/prompts-subagent/brief-tambahan.md` (dan brief yang dirujuknya). Scratch: `<SCRATCH>/labs/api-design`.

## Spesifikasi modul
- Folder `modules/api-design/`, id `api-design`, track 4, env any, sekitar 240m, prereqs [4-06, 4-07, 8-01], status draft.
- Judul: "API Design: Pagination, Versioning, OpenAPI".
- Konsep: bentuk request dan response yang konsisten; pagination offset dan cursor; filter dan sort yang aman; versioning dan perubahan yang tidak merusak client; dokumentasi OpenAPI.
- Lab: Aplikasi Spring kecil berkerangka: menambah pagination, lalu menerbitkan dokumentasi OpenAPI.
- Break-it (2): (1) data dobel atau terlewat antar halaman; (2) client lama rusak karena field diganti nama.
- Review read-only, Debrief transfer.

Verifikasi semuanya dengan menjalankan; yang tidak bisa diberi TODO(verify). Jangan git add/commit.
