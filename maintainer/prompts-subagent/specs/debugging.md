Tulis modul **debugging** untuk repo mentoring di <REPO>.

LANGKAH PERTAMA: baca `<REPO>/maintainer/prompts-subagent/brief-tambahan.md` (dan brief yang dirujuknya). Scratch: `<SCRATCH>/labs/debugging`.

## Spesifikasi modul
- Folder `modules/debugging/`, id `debugging`, track 0, env any, sekitar 240m, prereqs [0-02, 0-03], status draft.
- Judul: "Membaca error, log, dan debugger".
- Konsep: membaca stack trace; breakpoint dan step di debugger (jdb dan IDE); log; mempersempit masalah dan membuat contoh kecil; cara bertanya yang baik.
- Lab: Program Java kecil dengan beberapa bug yang harus ditemukan dari bukti. Tanpa Maven dan Docker.
- Break-it (2): (1) NullPointerException yang sumbernya jauh dari baris error; (2) hasil hitung salah tanpa error.
- Review read-only, Debrief transfer.

Verifikasi semuanya dengan menjalankan; yang tidak bisa diberi TODO(verify). Jangan git add/commit.
