# Debrief

## Jelaskan balik
1. Apa beda terminal dan shell?
2. Kapan Anda memilih path absolut, kapan path relatif?
3. Apa beda `cp`, `mv`, dan `rm`, dan mana yang paling berisiko bagi data Anda?
4. Anda melihat perintah yang belum dikenal. Bagaimana mencari artinya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Setiap malam seorang teman mengetik `cp nilai.txt cadangan` untuk menyimpan cadangan
  nilai. Ia mengira `cadangan` adalah folder, padahal folder itu belum pernah dibuat. Seminggu kemudian ia
  ingin mengambil cadangan hari Senin." Apa yang ia temukan, mengapa tidak ada error, dan apa yang
  sebaiknya ia lakukan?
- **Kriteria tuntas:** (1) `cadangan` adalah berkas biasa, bukan folder, karena tujuan yang bukan folder
  dianggap nama baru. (2) Tiap malam isinya ditimpa, jadi hanya versi terakhir yang tersisa; Senin hilang.
  (3) Tidak ada error karena itu perintah yang sah. (4) Perbaikan: periksa dengan `ls -l` atau `ls -R`, buat
  folder lebih dulu (ubah nama berkas `cadangan` yang ada), pakai nama berbeda per hari, dan `-i` atau
  `ls` untuk memeriksa hasilnya. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
