# Debrief

## Jelaskan balik
1. Dengan kata sendiri: dari mana angka QPS puncak Anda berasal?
2. Apa yang dikatakan hukum Little, dan apa yang tidak dikatakannya?
3. Mengapa hasil ukur Anda berbeda dari hitungan teori?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Portal pengumuman kelulusan dibuka tepat pukul 10.00. Ada 30.000
  siswa; kira-kira 80% membukanya dalam 5 menit pertama, rata-rata 4 request per
  orang. Satu instance terukur jenuh pada 150 request per detik. Susun rencana
  kapasitasnya: berapa instance, apa yang diuji, dan apa yang belum Anda ketahui.
- **Kriteria tuntas:** (1) 30.000 x 0,8 x 4 / 300 = 320 request per detik
  rata-rata dalam jendela itu; awal jendela bisa lebih tinggi. (2) Memberi batas
  pemakaian, misalnya 70%, sehingga perlu sekitar 460, yaitu 4 instance, lebih
  satu bila satu boleh mati. (3) Memeriksa apakah database dan komponen bersama
  sanggup, bukan hanya instance. (4) Load test bertahap dengan warm-up, membaca
  p99 dan gagal, generator di mesin terpisah. (5) Menyebut asumsi yang diragukan
  dan cara lain mengurangi puncak, misalnya halaman statis atau cache.

Bila mentee buntu, pecah menjadi satu pertanyaan per butir.

## Kriteria tuntas
- Membuat estimasi QPS, penyimpanan, dan bandwidth dari asumsi tertulis.
- Memakai hukum Little untuk memeriksa hasil ukur.
- Menjalankan load test, membaca persentil, dan menemukan bottleneck dengan bukti.
- Menentukan kapasitas dengan headroom.
