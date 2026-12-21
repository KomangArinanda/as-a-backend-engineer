---
name: lint-module
description: Khusus maintainer. Memeriksa package modul terhadap aturan repo (maksimal 200 baris per .md, berkas wajib, bagian wajib per konsep, tidak ada versi tool, daftar TODO). Jalankan sebelum menandai modul tested atau stable.
---

# lint-module

```
maintainer/skills/lint-module/lint.sh modules/<id>-<slug>     # satu modul (jalankan dari root repo)
maintainer/skills/lint-module/check-lines.sh                  # seluruh repo, batas 200 baris
maintainer/skills/lint-module/make-catalog.sh                 # bangun ulang modules/index.md (katalog untuk menu mentee)
```

`lint.sh` memeriksa:
- berkas wajib: `index.md`, `lab.md`, `break-it.md`, `review.md`, `debrief.md`, minimal satu `k*.md`
- maksimal 10 berkas konsep
- tiap `k*.md` punya `pages/<nama>.html` dengan cap `source-sha`; WARN `halaman usang` bila `.md` berubah sesudahnya
- frontmatter `index.md` punya `summary` dan `env` (`any` atau `vps`)
- tiap `k*.md` punya: Inti, Mekanisme, Analogi, Salah kaprah, Pertanyaan varian,
  Kriteria tuntas, Prediksi, Perintah, Hasil diharapkan
- `break-it.md` punya Sabotase dan Pemulihan lab
- `debrief.md` punya Pertanyaan transfer dan Kriteria tuntas
- tidak ada nomor versi tool (mis. `Java 21`, `PostgreSQL 16`) di modul
- semua `.md` ≤ 200 baris
- melaporkan jumlah `TODO(verify)` dan `TODO(mentor)`

Keluaran: `FAIL` (harus diperbaiki) dan `WARN` (TODO yang tersisa). Exit code 1
bila ada FAIL. Modul boleh `tested` hanya jika tanpa FAIL dan semua
`TODO(verify)` sudah ditutup.
