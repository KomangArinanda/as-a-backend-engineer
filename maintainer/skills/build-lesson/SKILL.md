---
name: build-lesson
description: Khusus maintainer. Membuat atau memperbarui halaman materi HTML per konsep (modules/<id>/pages/kN-*.html) dari berkas konsep k*.md, ramah pemula, satu berkas mandiri yang dibuka mentee di Chrome. Memberi cap waktu generate, commit dasar, dan hash sumber. Pakai setelah menulis atau mengubah berkas k*.md sebuah modul.
---

# build-lesson

Halaman HTML adalah **penyajian** dari `k*.md`. Sumber kebenaran tetap berkas `.md`
(termasuk kriteria tuntas). Baca dulu: `protocol/voice.md` dan `guide.md` di folder ini.

## Langkah
1. Tentukan modul dan konsep. Default: semua `k*.md` di modul itu.
2. Baca `k*.md` yang bersangkutan, bagian Masalah dan Gambaran besar di `index.md`,
   serta `guide.md` (anatomi halaman dan komponen).
3. Tulis **fragmen isi** (HTML tanpa `<html>`/`<body>`/`<main>`) ke berkas sementara
   di luar repo (scratchpad). Jangan menyimpan fragmen di repo.
4. Rakit dan cap:
   ```
   python3 maintainer/skills/build-lesson/build-page.py new \
     modules/<id>-<slug>/pages/<nama-k>.html modules/<id>-<slug>/<nama-k>.md <fragmen.html> \
     --title "Judul halaman" --kicker "Modul <id> · <judul modul>" \
     --meta "Konsep N dari M · sekitar 8 menit baca · belum perlu mengetik apa-apa" \
     --idx N --total M
   ```
   Nama halaman sama dengan nama `.md`-nya, ekstensi `.html`.
5. Periksa tampilan (opsional tapi disarankan): screenshot dengan Chrome headless,
   `--headless=new --window-size=900,4000 --screenshot=<png> file://<halaman>`.
6. Jalankan `lint-module`. Laporkan `TODO` untuk di-review maintainer.

## Cap ulang
Jika `.md` berubah **tanpa** mengubah isi yang relevan, atau halaman diedit tangan dan
sudah dicek ulang terhadap `.md`:
`python3 maintainer/skills/build-lesson/build-page.py stamp <halaman.html> <sumber.md>`

## Aturan isi
- Tidak memuat kriteria tuntas, jawaban cek pemahaman, atau pertanyaan transfer.
- Tidak menulis versi tool (pakai `<versi>`). Perintah dan keluaran harus cocok dengan modul.
  Keluaran yang belum terverifikasi diberi kata "kurang lebih" atau "bisa sedikit berbeda".
- Tidak ada sumber eksternal (font, CDN, gambar). Satu berkas, tanpa jaringan.
- Maksimal sekitar 1.500 kata per halaman. Lebih dari itu, konsepnya terlalu besar.
- Suara mengikuti `protocol/voice.md` (saya, kamu, kalimat pendek).

## Tentang cap
Hash commit yang memuat halaman tidak bisa diketahui sebelum commit. Cap berisi waktu,
**commit dasar** (`HEAD`, dengan `+uncommitted` bila sumber belum di-commit), dan
**hash sumber** (`git hash-object` dari `.md`). Lint memakai hash sumber untuk
mendeteksi halaman yang usang.
