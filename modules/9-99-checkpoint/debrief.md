# Debrief

Gerbang 4 (track). Bagian "Rubrik penilaian" untuk mentor.

## Jelaskan balik
1. Temuan mana yang Anda kerjakan pertama, dan apa yang membuatnya mendahului yang lain?
2. Ambil satu temuan. Bukti apa yang membedakannya dari dugaan lain yang sempat Anda pikirkan?
3. Perbaikan Anda menutup sebab atau hanya gejala? Apa yang masih tersisa sesudahnya, misalnya data yang
   terlanjur salah?
4. Dari ADR Anda: fakta apa yang akan membalik keputusan itu?

## Pertanyaan transfer (gerbang 3, dan penutup gerbang 4)
- **Skenario:** "Panitia konser kampus akan membuka penjualan tiket besok pagi dengan tiga salinan aplikasi.
  Satu orang boleh membeli dua tiket. Sertifikat tiket dibuat oleh layanan pihak lain yang kadang lambat.
  Pembeli ingin langsung melihat tiketnya sesudah membayar, dan jumlah kursi tersisa ditampilkan ke ribuan
  orang. Anda diberi waktu satu jam hari ini." Apa yang Anda periksa lebih dulu, bukti apa yang Anda
  kumpulkan, dan apa yang membuat Anda menunda penjualan?
- **Kriteria tuntas:** Menilai penalaran. Harus ada: (a) batas dua tiket dan jumlah kursi diuji dengan request
  serentak ke semua salinan; (b) layanan lambat tidak menahan koneksi database; (c) pembeli membaca tiketnya
  sendiri dari sumber yang mutakhir; (d) angka kursi yang boleh tertinggal dibedakan dari angka yang dipakai
  memutuskan penjualan; (e) urutan menurut akibat, dengan syarat tunda yang jelas dan risiko yang punya
  pemilik. Tiga dari (a) sampai (d) dengan bukti, ditambah (e), sudah cukup untuk pemula.
  Bukan jawaban: daftar periksa tanpa urutan, atau "ganti database-nya".

## Rubrik penilaian (mentor)
Bukti: `TINJAUAN.md`, `ADR.md`, `sebelum.txt`, `sesudah.txt`, lisan.

| Kriteria | Indikator lulus | Indikator belum | Bobot |
|---|---|---|---|
| 1. Bukti | Tiap temuan punya perintah dan keluaran yang bisa diulang | Dugaan ditulis sebagai fakta | 25 |
| 2. Perbaikan terbukti | Janji wajib di `review.md` lulus | Sebagian gagal, atau menutup gejala | 30 |
| 3. Prioritas | Urutan beralasan dari akibat | Urutan dari yang termudah | 15 |
| 4. ADR | Keputusan tegas, alternatif nyata, risiko berpemilik | Ringkasan tanpa keputusan | 20 |
| 5. Kemandirian | Hanya petunjuk level 1 dan 2 | Butuh level 3 | 10 |

**Lulus gerbang 4:** skor 75 atau lebih, kriteria 2 minimal 70% dari bobotnya, kriteria 5 tidak nol, dan tidak
melanggar larangan di `lab.md`.

## Kriteria tuntas modul
- Poin [W] di `review.md` lolos.
- Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.

Catat di `progress.md`: skor per kriteria, petunjuk per baris, dan satu kalimat jawaban transfer. Bila belum
lulus, tandai konsep terkait **Goyah**, jangan menandai Track 9 selesai, dan jadwalkan Break-it ulang.
