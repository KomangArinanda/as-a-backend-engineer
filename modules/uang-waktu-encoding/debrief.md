# Debrief

## Jelaskan balik
1. Mengapa hasil perhitungan `double` bisa tampak benar pada satu data dan salah pada data lain?
2. Informasi apa yang harus Anda ketahui sebelum mengubah jam dinding menjadi `Instant`?
3. Apa yang Anda sepakati dengan pihak lain sebelum saling mengirim berkas teks?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Usaha sewa alat kemah punya toko di Bandung dan Labuan Bajo. Denda keterlambatan dihitung per
  jam, alat boleh disewa di satu kota dan dikembalikan di kota lain, denda rombongan dibagi rata tujuh orang,
  dan daftar penyewa dikirim sebagai berkas CSV ke mitra asuransi." Rancang data yang disimpan, cara menghitung
  denda, dan hal yang Anda sepakati dengan mitra.
- **Kriteria tuntas:** (1) Waktu sewa dan kembali menjadi `Instant` memakai zona toko tempat masing-masing
  terjadi (Bandung WIB, Labuan Bajo WITA), lalu lama dihitung dari dua `Instant`. (2) Menetapkan aturan jam
  tidak penuh. (3) Uang memakai `BigDecimal` atau `long`, dengan aturan pembulatan dan pembagian sisa sehingga
  jumlah bagian sama dengan total. (4) Charset disepakati, disebut saat menulis, dan diuji dengan nama beraksen.
  TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
