Tulis modul **uang-waktu-encoding** untuk repo mentoring di <REPO>.

LANGKAH PERTAMA: baca `<REPO>/maintainer/prompts-subagent/brief-tambahan.md` (dan brief yang dirujuknya). Scratch: `<SCRATCH>/labs/uang-waktu-encoding`.

## Spesifikasi modul
- Folder `modules/uang-waktu-encoding/`, id `uang-waktu-encoding`, track 2, env any, sekitar 240m, prereqs [2-01, 2-02], status draft.
- Judul: "Uang, Waktu, dan Encoding".
- Konsep: mengapa double salah untuk uang; BigDecimal dan pembulatan; Instant, zona waktu WIB/WITA/WIT, penyimpanan UTC; charset dan UTF-8.
- Lab: Program Java murni kasir dan jadwal dengan hasil yang bisa diperiksa. Tanpa Maven dan Docker.
- Break-it (2): (1) total tagihan selisih karena pembulatan; (2) laporan harian bergeser karena zona waktu.
- Review read-only, Debrief transfer.

Verifikasi semuanya dengan menjalankan; yang tidak bisa diberi TODO(verify). Jangan git add/commit.
