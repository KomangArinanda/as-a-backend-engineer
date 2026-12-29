# Debrief

## Jelaskan balik
1. Pertanyaan apa yang Anda ajukan sebelum memilih struktur data?
2. Mengapa satu kali pengukuran dengan data kecil tidak cukup?
3. Bagaimana mengenali loop bersarang yang tidak tertulis sebagai dua `for`?
4. Apa yang dikorbankan demi pencarian yang cepat, di program dan di database?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Aplikasi antrean klinik harus (a) menolak NIK yang sudah terdaftar hari ini, (b) menampilkan
  pasien sesuai urutan datang, (c) menampilkan pasien bernomor antrean 10 sampai 20. Teman Anda berkata satu
  `HashSet` berisi NIK sudah cukup karena O(1)." Bagaimana rancangan Anda, dan bagaimana membuktikannya
  tetap cepat saat datanya seratus kali lebih banyak?
- **Kriteria tuntas:** (1) Memetakan tiap kebutuhan ke struktur: Set untuk NIK, List atau Queue untuk urutan,
  `TreeMap` (atau akses indeks List bila nomor berurutan tanpa celah) untuk rentang. (2) Menjelaskan mengapa
  `HashSet` tidak memberi urutan. (3) Menyebut biaya menjaga lebih dari satu struktur tetap selaras.
  (4) Mengukur dengan minimal dua ukuran data. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
