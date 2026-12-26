---
name: improve-module
description: Khusus maintainer. Meningkatkan kualitas SATU modul yang sudah ada, terutama halaman HTML konsep yang terlalu singkat - teori diperdalam, studi kasus, tebak dulu, diagram per langkah. Pakai saat diminta memperbaiki atau memperkaya sebuah modul.
---

# improve-module

Satu kali jalan = satu modul. Baca dulu `protocol/voice.md`, `../build-lesson/SKILL.md`, dan
`../build-lesson/guide.md` (anatomi, komponen, studi kasus, kedalaman).

## Langkah
1. Pastikan id modul. Baca `index.md`, semua `k*.md`, `lab.md`, `break-it.md`, dan halaman HTML lama.
2. Catat per halaman: jumlah kata, "kenapa" yang belum dijawab, contoh yang belum ada.
3. Kerjakan **satu konsep dulu**, minta maintainer menilai, baru lanjut ke konsep lain.
4. Jalankan percobaan untuk tiap keluaran dan angka, di folder scratch di luar repo.
5. Susun halaman: tujuan, cerita singkat, istilah baru, cara kerja, contoh ditelusuri, salah vs benar,
   studi kasus, rangkuman, pemanasan, penutup.
   Sisipkan maksimal 5 nasihat robot Bit dari isi konsep itu (aturan di `guide.md`). Isi `data-pip` tiap `<h2>`.
6. Fakta baru yang dipakai di halaman juga masuk `k*.md` (sumber kebenaran, maksimal 200 baris).
7. Rakit dengan `build-page.py new`, fragmen disimpan di luar repo.
8. Periksa: halaman dibuka di browser lebar ponsel (terang dan gelap), tombol kuis dan diagram
   dicoba, tidak ada geser horizontal. Lalu `lint.sh` dan `check-lines.sh`.
9. Laporkan yang berubah, yang dijalankan, dan yang belum. Commit hanya bila diminta, satu per modul.

## Batas
- Jangan mengganti teori dengan cerita, dan jangan menghilangkan istilah.
- Jangan membocorkan jawaban cek pemahaman, kriteria tuntas, atau solusi lab. Bila studi kasus
  menjawab cek pemahaman di `.md`, ganti pertanyaannya.
- Kuis dan diagram secukupnya. Tanpa simulator, tanpa library atau aset dari luar.
