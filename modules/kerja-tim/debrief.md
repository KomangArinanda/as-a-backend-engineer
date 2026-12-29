# Debrief

## Jelaskan balik
1. Mengapa pekerjaan dilakukan di branch kerja dan dikirim lewat pull request?
2. Apa yang dilakukan peninjau selain membaca diff?
3. Apa yang dimaksud Git saat menyatakan conflict?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Himpunan mahasiswa mengelola situs pendaftaran lomba berempat. Semua orang langsung push ke
  `main`. Lomba dibuka besok, biaya pendaftaran baru saja berubah, seorang anggota sedang merombak seluruh
  tampilan, dan anggota baru belum pernah membaca kodenya." Usulkan cara kerja tim untuk minggu ini dan
  urutkan perubahan mana yang masuk lebih dulu.
- **Kriteria tuntas:** (1) `main` dijaga selalu bisa dipakai; tiap tugas di branch kerja. (2) Perubahan biaya
  menjadi PR kecil tersendiri, ditinjau dan dicoba lebih dulu. (3) Perombakan tampilan tidak digabung sebelum
  lomba atau dipecah; `main` digabungkan ke branch itu secara berkala. (4) Deskripsi PR dan nama yang jelas
  membantu anggota baru ikut meninjau. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
