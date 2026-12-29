Tulis modul **password-session-oauth** untuk repo mentoring di <REPO>.

LANGKAH PERTAMA: baca `<REPO>/maintainer/prompts-subagent/brief-tambahan.md` (dan brief yang dirujuknya). Scratch: `<SCRATCH>/labs/password-session-oauth`.

## Spesifikasi modul
- Folder `modules/password-session-oauth/`, id `password-session-oauth`, track 6, env any, sekitar 300m, prereqs [4-06, 4-07], status draft.
- Judul: "Password Hashing, Session, OAuth".
- Konsep: mengapa password tidak disimpan apa adanya; hash, salt, BCrypt atau Argon2; session dan cookie; token dibanding session; OAuth 2.0 authorization code dan OIDC secara konsep.
- Lab: Spring kecil berkerangka: registrasi dan login dengan hash, lalu session. OAuth cukup disimulasikan atau konsep, tanpa akun pihak ketiga.
- Break-it (2): (1) password terbaca di database atau log; (2) session tetap berlaku sesudah logout.
- Review read-only, Debrief transfer.

Verifikasi semuanya dengan menjalankan; yang tidak bisa diberi TODO(verify). Jangan git add/commit.
