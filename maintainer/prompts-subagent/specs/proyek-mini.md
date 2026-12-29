Tulis modul **proyek-mini** untuk repo mentoring di <REPO>.

LANGKAH PERTAMA: baca `<REPO>/maintainer/prompts-subagent/brief-tambahan.md` (dan brief yang dirujuknya). Scratch: `<SCRATCH>/labs/proyek-mini`.

## Spesifikasi modul
- Folder `modules/proyek-mini/`, id `proyek-mini`, track 4, env any, sekitar 600m, prereqs [sql-dasar, 4-03, 4-05, 4-06, 4-07], status draft.
- Judul: "Proyek Mini: Satu Aplikasi CRUD Utuh".
- Konsep: dari kebutuhan ke tabel; merancang endpoint; layer controller, service, repository; validasi dan error; migrasi; menyelesaikan dan mendokumentasikan.
- Lab: Satu aplikasi Spring Boot peminjaman buku dengan PostgreSQL, dipecah menjadi tahap kecil dengan uji.sh per tahap.
- Break-it (2): (1) stok negatif karena validasi tertinggal; (2) migrasi diubah sesudah dijalankan.
- Review read-only, Debrief transfer.

Verifikasi semuanya dengan menjalankan; yang tidak bisa diberi TODO(verify). Jangan git add/commit.
