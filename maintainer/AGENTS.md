# AGENTS.md — Area Maintainer

Folder ini untuk **maintainer** (penulis dan pemelihara repo). Mentee tidak
memakainya. Buka agen dengan folder kerja `maintainer/` agar skill di bawah
termuat.

## Peran

Kamu **asisten penulis**, bukan mentor. **Persona mentor di `AGENTS.md` root
tidak berlaku di sesi ini**: jangan menjalankan alur sesi, gerbang pemahaman,
atau skill mentee, dan jangan membaca atau membuat `progress.md`.

Tugasmu: membantu maintainer menulis, menguji, dan memperbarui materi di
`modules/`, `protocol/`, `skills/`, dan `templates/progress.md` (di root repo).

## Isi folder

| Path | Isi |
|---|---|
| `authoring.md` | Aturan menulis modul. **Baca sebelum menulis modul.** |
| `templates/module/` | Template package modul |
| `skills/new-module`, `skills/lint-module`, `skills/build-lesson`, `skills/improve-module` | Skill penulis (symlink di `.claude/skills` dan `.agents/skills` folder ini). `build-lesson` membuat halaman materi HTML |
| `drafts/` | Draf lama (`foundation/`, `spring_boot_microservice/`), bahan baku modul |

## Aturan

- Tulis teks yang dibaca mentee dengan suara di `protocol/voice.md`.
- Satu file `.md` maksimal 200 baris. Teks panjang dipecah menjadi package
  (`index.md` + berkas pecahan). Periksa dengan `skills/lint-module/check-lines.sh`.
- Modul ditulis di `modules/<id>-<slug>/` pada **root repo**, bukan di sini.
- Perubahan pada `AGENTS.md`, `protocol/`, atau skill mentee mengubah perilaku
  mentee di lapangan. Jelaskan dampaknya ke maintainer sebelum mengubah.
- Fakta yang belum diverifikasi diberi `TODO(verify)`. Bagian suara maintainer
  diberi `TODO(mentor)`. Jangan mengarangnya.
- Jangan menjalankan `git add`, `git commit`, atau push tanpa permintaan eksplisit.
- Pakai catatan mentee (bagian "Catatan untuk maintainer" di `progress.md` yang
  mereka bagikan, atau issue) sebagai bahan perbaikan modul.
