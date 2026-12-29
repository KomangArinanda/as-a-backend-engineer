# Prompt subagent untuk menulis modul

Cara melanjutkan roadmap (`maintainer/roadmap-track-3-6.md`) dengan satu subagent per modul.

## Pakai
1. Ganti `<REPO>` dengan path repo ini dan `<SCRATCH>` dengan folder sementara di luar repo.
2. Beri isi `specs/<id>.md` sebagai prompt satu subagent. Spesifikasi itu menyuruhnya membaca `brief-track4.md`, lalu `brief-common.md`.
3. Setelah subagent selesai, verifikasi: `lint.sh` tanpa FAIL, `check-lines.sh`, jumlah `pages/*.html` sama dengan jumlah konsep, tidak ada nomor versi di `.md`, tidak ada container/volume/network `idp-lab-*`.
4. Jalankan `make-catalog.sh`, ubah status baris modul di roadmap dari `todo` ke `draft`, lalu commit satu modul per commit. Jangan push.

## Urutan dan paralelisme (maksimal 3 sekaligus)
- Selesai: 4-01, 4-02, 4-03.
- Setelah 4-03: 4-04, 4-05 dan 4-08 bisa paralel. Lalu 4-06 (butuh 4-05), 4-07 (butuh 4-06), 4-99.
- Subagent paralel memakai port dan nama project Compose berbeda (`idp-lab-<id>`, app `58<nn>0`). Perintahkan mereka tidak menjalankan `make-catalog.sh`.
- Track 6: `brief-track6.md` dan `specs/6-*.md`; berpasangan 6-01/02, 6-03/04, 6-05/06, lalu 6-99 (maksimal 2 sekaligus).
- Track 5 dan 7 belum punya spesifikasi. Rancangannya ada di roadmap (tabel level pengujian, koreksi slide). Tulis `specs/` baru dengan pola yang sama dan tambah brief per track.

- Track 8-10: `roadmap-track-8-10.md`, `brief-track<n>.md`, `specs/`. Berpasangan 8-02/03, 9-02/03, 9-04/06; sisanya ikuti prasyarat. 9-04 hanya konsep (tanpa server).

- Track 0: `roadmap-track-0.md`, `brief-track0.md`, `specs/0-*.md`; urut 0-01, lalu 0-02 dan 0-04.

## Sumber di luar repo
Draf slide IDP 2027 Week 2/3/4/6 ada di `maintainer/drafts/idp-2027/week-<n>.pptx.txt`. Koreksi untuk draf itu sudah dicatat di roadmap.
