---
name: new-module
description: Khusus maintainer. Membuat package modul baru dari maintainer/templates/module/ ke modules/<id>-<slug>/ (di root repo), memakai draf lama di maintainer/drafts/ sebagai bahan baku, dengan TODO(verify) dan TODO(mentor) di tempat yang belum pasti. Pakai saat maintainer ingin menulis modul baru.
---

# new-module

Aturan penulisan lengkap ada di `maintainer/authoring.md`. Baca dulu.

## Langkah
1. Tanya: track (0–5), nomor, judul (slug kebab-case), level, dan konsep yang
   diinginkan (2–10, satu kelompok yang masuk akal). Jika lebih dari 10, atau tidak muat satu tugas mandiri, usulkan memecah modul.
2. Tanya bahan baku: berkas mana di `maintainer/drafts/foundation/` atau
   `maintainer/drafts/spring_boot_microservice/` yang relevan. Baca hanya itu.
3. Salin `maintainer/templates/module/` ke `modules/<id>-<slug>/`. Ganti nama
   `k1-konsep.md` menjadi `k1-<slug>.md`, salin sesuai jumlah konsep.
4. Isi draf dari bahan baku. Aturan:
   - Jangan menulis versi tool. Rujuk "Versi referensi" di `README.MD`.
   - Fakta yang tidak terverifikasi diberi `TODO(verify)`.
   - Cek pemahaman harus penalaran, lengkap dengan pertanyaan varian dan kriteria tuntas.
   - Perintah hands-on dan review hasil harus bisa dijalankan di VPS kosong.
   - Perintah di `review.md` harus read-only.
   - Catatan mentor dibiarkan `TODO(mentor)`.
5. Set `status: draft`. Isi `summary` (satu kalimat, tanpa karakter `|`).
6. Jalankan skill `lint-module` pada folder itu dan laporkan hasilnya, lalu
   `maintainer/skills/lint-module/make-catalog.sh` untuk memperbarui `modules/index.md`.
7. Daftar semua `TODO` sebagai pekerjaan mentor.

Jangan menjalankan `git add` atau commit.
