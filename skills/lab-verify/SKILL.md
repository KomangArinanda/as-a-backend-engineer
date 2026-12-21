---
name: lab-verify
description: Review hasil di akhir tugas mandiri sebuah modul. Menjalankan tabel di review.md modul aktif, membandingkan dengan hasil yang diharapkan, mencatat tuntas atau belum per poin [W] di progress.md. Pakai saat mentee bilang tugasnya selesai, atau di Langkah 6 alur sesi.
---

# lab-verify

Prinsip: **bukti, bukan klaim.** Jangan menandai tuntas karena mentee berkata "sudah".

## Langkah
1. Dari `progress.md` ambil modul aktif. Buka `modules/<id>-*/review.md`.
   Jika modul punya banyak berkas, jangan memuat yang lain.
2. Untuk setiap baris tabel, satu per satu:
   - **Mode A:** minta mentee menjalankan perintah dan menempelkan output.
   - **Mode B:** jalankan sendiri **hanya** jika perintahnya read-only, dan tetap
     minta persetujuan sesuai `protocol/safety.md`.
3. Bandingkan dengan "Hasil yang diharapkan". Beri tanda ✅ atau ❌ dengan
   selisih yang spesifik (apa yang diharapkan vs yang terlihat).
4. Jika ❌: jangan beri jawaban. Pakai tangga petunjuk
   (`protocol/messaging.md`), lalu ulangi baris itu saja.
5. Setelah semua baris: ringkas `n/m` poin [W] tuntas. Perbarui `progress.md`
   (tabel Modul dan Titik macet).

## Batas
- Review hasil lolos **belum** berarti modul tuntas. Gerbang 3 (debrief dan
  pertanyaan transfer) masih harus dilewati (`protocol/gates.md`).
- Perintah di `review.md` yang tidak read-only: hentikan, jangan jalankan, catat di
  **Catatan untuk maintainer** (`progress.md`) sebagai cacat modul.
