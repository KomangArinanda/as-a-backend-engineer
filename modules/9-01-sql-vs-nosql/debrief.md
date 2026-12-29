# Debrief

## Jelaskan balik
1. Dengan kata sendiri: informasi apa yang Anda kumpulkan sebelum memilih
   penyimpanan, dan mengapa nama produk disebut paling akhir?
2. Kapan menyalin data ke dalam dokumen itu aman, dan kapan itu menjadi sumber
   selisih? Beri satu contoh dari aplikasi pilihan Anda sendiri.
3. Apa yang dijaga database relasional yang harus Anda jaga sendiri bila data
   dipindahkan ke dokumen?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Sebuah tempat kursus membuat aplikasi dengan empat kebutuhan:
  (1) pendaftaran kelas yang kursinya hanya 30, (2) posisi terakhir video yang
  ditonton tiap peserta, dicatat tiap 10 detik, (3) halaman rencana belajar yang
  selalu dibaca utuh dan jarang diubah, (4) mencari kursus dengan mengetik kata
  bebas. Teman Anda mengusulkan satu database dokumen untuk semuanya: nama
  pengajar disalin ke tiap rencana belajar, dan daftar peserta disimpan sebagai
  daftar di dalam dokumen kelas.
  1. Pilih cara penyimpanan untuk tiap kebutuhan dan beri alasan.
  2. Sebutkan dua hal yang bisa salah dari usulan teman Anda.
  3. Tulis satu kondisi terukur yang membuat Anda memeriksa keputusan lagi.
- **Kriteria tuntas:** (1) relasional atau penjaga atomik, karena kursi tidak
  boleh terjual lebih; larik di dokumen rawan lost update atau melewati 30.
  (2) key-value atau tabel sederhana; kehilangan beberapa detik dapat diterima,
  dan itu dinyatakan. (3) dokumen atau `jsonb`. (4) search, boleh dimulai dari
  full-text search database yang ada, sebagai salinan turunan. Risiko: kursi
  berlebih, nama pengajar tidak sama antar silabus (atau salinan harus dijaga),
  operasi store tambahan. Pemicu berupa angka, misalnya latency atau jumlah
  tulis per detik yang terukur, bukan "bila sudah besar".

## Kriteria tuntas
- Memetakan pola akses ke jenis store dengan alasan konsistensi dan join.
- Menunjukkan bukti terukur tabel vs `jsonb` dan batas percobaannya.
- Menjelaskan akar masalah salinan tidak konsisten dan perbaikannya.
- ADR memuat konteks berangka, konsekuensi buruk, dan pemicu tinjau ulang.
