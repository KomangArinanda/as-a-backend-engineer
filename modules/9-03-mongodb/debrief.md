# Debrief

## Jelaskan balik
1. Dengan kata sendiri: kapan data di-embed, dan kapan di-reference?
2. Angka apa di `explain` yang Anda baca, dan apa artinya?
3. Apa yang dijanjikan write concern, dan apa yang tidak?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Klinik menyimpan data pasien. Setiap pasien punya beberapa nomor
  kontak darurat, ribuan hasil pengukuran dari gelang kesehatan, dan janji temu
  dengan dokter yang jadwalnya juga dilihat dari sisi dokter. Jenis pemeriksaan
  laboratorium punya hasil berbeda-beda. Dua resepsionis tidak boleh memesan jam
  dokter yang sama. Rancang modelnya: apa yang di-embed, apa yang di-reference,
  index utamanya, dan cara mencegah jadwal ganda.
- **Kriteria tuntas:** (1) Kontak di-embed. (2) Pengukuran di koleksi sendiri
  dengan index pasien lalu waktu. (3) Janji temu di koleksi sendiri, karena
  dibaca dari sisi pasien dan dokter, dengan index untuk keduanya. (4) Jadwal
  ganda dicegah database, misalnya unique index pada dokter dan jam, bukan hanya
  "cek lalu simpan". (5) Hasil lab yang beragam muat sebagai dokumen, tetapi
  field bersama tetap divalidasi.

## Kriteria tuntas
- Memilih embed atau reference dengan alasan pola akses.
- Membuktikan index dengan `explain`.
- Menyusun aggregation pipeline yang urutannya benar.
- Menjelaskan akar masalah array yang membesar dan collection scan.
