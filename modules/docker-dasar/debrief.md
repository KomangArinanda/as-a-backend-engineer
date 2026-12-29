# Debrief

## Jelaskan balik
1. Apa beda Dockerfile, image, dan container?
2. Untuk apa `-p`, `-e`, dan `-v`?
3. Apa yang diatur `compose.yaml` yang sebelumnya Anda ketik sendiri?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Buku tamu Anda akan dinilai di komputer dosen. Komputer itu punya Docker tetapi tidak punya Java, port 8610 dan 8611 sudah dipakai program lain, dosen ingin judulnya memakai nama kelas, dan bulan depan Anda akan mengirim versi baru tanpa menghilangkan catatan penilaian." Apa saja yang Anda serahkan, apa yang dosen ketik, apa yang Anda ubah, dan apa yang tidak boleh ia lakukan saat memasang versi baru?
- **Kriteria tuntas:** (1) Menyerahkan kode, Dockerfile, dan `compose.yaml`; Java tidak perlu dipasang karena ada di image. (2) Hanya angka port sisi komputer yang diubah. (3) `NAMA_APP` diubah di `environment`, bukan di kode. (4) Versi baru dipasang dengan `up -d --build`; volume bernama tetap dipakai; tidak memakai `down -v`, dan nama project serta nama volume tidak diganti.
  TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
