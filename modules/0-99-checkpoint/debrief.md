# Debrief

Gerbang akhir Track 0. Rubrik hanya untuk mentor; mentee tidak melihatnya sebelum selesai.

## Jelaskan balik
1. Ceritakan perjalanan dari folder kosong sampai program jalan tanpa membuka `LAPORAN.txt`.
2. Pilih dua temuan. Untuk tiap temuan: apa gejalanya, bukti apa yang membuat Anda yakin, dan cara cepat
   apa yang Anda tolak.
3. Temuan mana yang tidak memunculkan pesan error? Bagaimana Anda menemukannya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Supaya tidak ada lagi keluhan 'di komputerku jalan', seorang anggota kelompok mengusulkan:
  ikutkan hasil compile ke Git, beri `chmod -R 777` pada folder proyek, dan biarkan skrip penyala
  mematikan semua program Java sebelum mulai." Apa tanggapan Anda untuk tiap usul, dan bagaimana Anda
  membuktikan bahwa proyek benar-benar siap dipakai anggota baru?
- **Kriteria tuntas:** (1) Hasil compile bisa basi dibanding source; cukup source yang dicatat dan compile
  dilakukan di komputer pemakai. (2) `777` memberi semua orang hak mengubah berkas yang dijalankan; cukup
  `x` bagi yang perlu. (3) Mematikan massal dapat menghentikan program orang lain atau yang penting;
  periksa siapa memakai port, lalu hentikan PID tertentu. Pembuktian: clone ke folder baru, ikuti hanya
  petunjuk tertulis, dan periksa hasilnya terhadap aturan.

## Kriteria tuntas modul
- Semua poin di `review.md` lolos.
- Petunjuk yang dipakai hanya level 1 dan 2, dan tidak ada larangan di `lab.md` yang dilanggar.
- Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.

## Rubrik penilaian (mentor)

| Kriteria | Lulus bila | Bobot |
|---|---|---|
| Diagnosis berbasis bukti | tiap temuan punya perintah dan hasil sebelum perbaikan | 30 |
| Kebenaran perbaikan | `periksa.sh` menjawab `LOLOS` | 30 |
| Git dan keselamatan | commit jelas, tanpa hasil compile, tanpa cara yang dilarang | 15 |
| Penjelasan | akar masalah dijelaskan dengan kata sendiri | 15 |
| Kemandirian | tanpa petunjuk level 3 | 10 |

Lulus: skor 75 atau lebih, dua kriteria pertama masing-masing minimal 70 persen dari bobotnya. Bila belum,
tandai konsep modul 0 terkait **Goyah** di `progress.md` dan ulangi lab sesudah membahasnya.
TODO(mentor): sesuaikan bobot.
