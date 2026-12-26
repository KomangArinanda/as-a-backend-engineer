---
name: improve-module
description: Khusus maintainer. Memperbaiki halaman HTML konsep SATU modul agar sekaya contoh acuan (template v2) - teori dan istilah lengkap, studi kasus, tebak dulu, diagram per langkah, robot Bit dan Pip. Pakai saat diminta memperbaiki, memperkaya, atau menaikkan halaman konsep ke template v2.
---

# improve-module

Satu kali jalan = satu modul. Baca dulu `protocol/voice.md`, `../build-lesson/SKILL.md`,
`../build-lesson/guide.md`, lalu buka contoh acuan:
`modules/6-01-upload-file-aman/pages/k1-multipart-dan-batas.html`.
Tiru **kedalaman dan susunannya**, bukan topiknya.

## Susunan halaman
1. Tujuan (`.goal`), lalu Cerita singkat: satu masalah nyata.
2. Istilah baru: semua istilah, sebelum dipakai.
3. Teori: wujud datanya, urutan kejadian, tiap langkah menjawab "kenapa".
4. Satu contoh ditelusuri dalam beberapa keadaan, dengan keluaran nyata.
5. Diagram per langkah untuk urutan yang tak terlihat. Konsep tanpa urutan tidak perlu.
6. Salah vs benar.
7. Studi kasus lengkap: Laporan, Kode, Gejala, tebak dulu, Penyelidikan, Akar masalah,
   Perbaikan, Bukti, Pelajaran.
8. Rangkuman, pemanasan, penutup.

Sisipkan maksimal 5 nasihat Bit (isi dari konsep itu) dan `data-pip` di **tiap** `<h2>`.

## Langkah
1. Pastikan id modul. Baca `index.md`, semua `k*.md`, `lab.md`, `break-it.md`, dan halaman lama.
2. Kerjakan **satu konsep dulu** dan minta maintainer menilai. Lanjut setelah disetujui.
3. Jalankan percobaan untuk tiap keluaran dan angka, di scratch di luar repo. Yang tidak bisa
   dijalankan diberi "kurang lebih" di halaman dan `TODO(verify)` di `.md`.
4. Tambahkan fakta baru ke `k*.md` (maksimal 200 baris). Jika studi kasus menjawab cek pemahaman,
   **ganti pertanyaan dan kriteria tuntasnya**.
5. Tulis fragmen di luar repo, rakit dengan `build-page.py new`.
6. Cek dari root repo:
   ```
   python3 maintainer/skills/improve-module/check-page.py <halaman.html>
   bash maintainer/skills/lint-module/lint.sh modules/<id>-<slug>
   bash maintainer/skills/lint-module/check-lines.sh
   ```
7. Buka di browser lebar ponsel: terang dan gelap, kuis, diagram, Pip saat scroll, tanpa geser
   horizontal.
8. Laporkan yang berubah, yang dijalankan, dan yang belum. Commit hanya bila diminta.

## Batas
- Cerita tidak menggantikan teori, dan istilah tidak boleh hilang.
- Cerita boleh rekaan; keluaran dan perbaikan harus nyata.
- Jangan membocorkan jawaban cek pemahaman, kriteria tuntas, atau solusi lab.
- Tanpa simulator, library, atau aset dari luar. Jangan memakai karakter berhak cipta.
