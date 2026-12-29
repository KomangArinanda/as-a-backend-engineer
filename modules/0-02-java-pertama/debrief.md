# Debrief

## Jelaskan balik
1. Apa yang terjadi dari menyimpan `.java` sampai tulisan muncul di layar?
2. Apa beda JDK dan JVM?
3. Bagaimana cara Anda membaca pesan compile error yang baru pertama kali dilihat?
4. Apa gunanya argumen program?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Seorang teman membuat kartu ucapan untuk 30 orang. Untuk tiap orang ia membuka kode,
  mengganti nama, meng-compile, lalu menjalankan. Kadang ia tidak sengaja menghapus tanda kutip saat
  mengganti nama." Apa yang Anda sarankan, kapan `javac` masih diperlukan, dan risiko apa yang hilang?
- **Kriteria tuntas:** (1) Nama diberikan sebagai argumen (`args[0]`), kode tidak diedit per orang.
  (2) `javac` cukup sekali, dan lagi hanya bila kode berubah. (3) Risiko merusak kode saat mengganti nama
  hilang. (4) Menyebut pemeriksaan `args.length` dan kutip untuk nama berspasi. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
