Tulis modul **deploy-vps** untuk repo mentoring di <REPO>.

LANGKAH PERTAMA: baca `<REPO>/maintainer/prompts-subagent/brief-tambahan.md` (dan brief yang dirujuknya). Scratch: `<SCRATCH>/labs/deploy-vps`.

## Spesifikasi modul
- Folder `modules/deploy-vps/`, id `deploy-vps`, track 6, env vps, sekitar 360m, prereqs [docker-dasar, 0-05, 0-06], status draft.
- Judul: "Reverse Proxy, Domain, HTTPS, Firewall".
- Konsep: apa itu VPS; SSH dan user bukan root; menjalankan service; reverse proxy Nginx; domain dan DNS; HTTPS; firewall.
- Lab: Deploy aplikasi ke VPS milik mentee. Sediakan juga latihan lokal di container (reverse proxy dan sertifikat self-signed). Jangan menyentuh Nginx, firewall, atau systemd milik mesin penulis; yang hanya bisa diuji di VPS asli diberi TODO(verify).
- Break-it (2): (1) 502 karena upstream salah; (2) service tidak hidup lagi sesudah restart (studi kasus bila tidak bisa dijalankan).
- Review read-only, Debrief transfer.

Verifikasi semuanya dengan menjalankan; yang tidak bisa diberi TODO(verify). Jangan git add/commit.
