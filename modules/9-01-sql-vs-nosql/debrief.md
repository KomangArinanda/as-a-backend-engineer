# Debrief

## Jelaskan balik
1. Dengan kata sendiri: informasi apa yang Anda kumpulkan sebelum memilih
   penyimpanan, dan mengapa nama produk disebut paling akhir?
2. Kapan menyalin data ke dalam dokumen itu aman, dan kapan itu menjadi sumber
   selisih? Beri satu contoh dari aplikasi pilihan Anda sendiri.
3. Apa yang dijaga database relasional yang harus Anda jaga sendiri bila data
   dipindahkan ke dokumen?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Platform kursus online memiliki: (1) pendaftaran kelas langsung
  dengan 30 kursi, (2) posisi terakhir video yang ditonton tiap peserta,
  diperbarui setiap 10 detik, (3) halaman silabus yang dibaca utuh dan jarang
  diubah, (4) pencarian kursus dari teks bebas. Rekan mengusulkan satu document
  database untuk semuanya, dengan nama pengajar disalin ke setiap silabus dan
  daftar peserta disimpan sebagai larik di dokumen kelas. Pilih penyimpanan
  untuk tiap kebutuhan, sebutkan dua risiko usulan itu, dan tulis satu pemicu
  yang membuat Anda meninjau keputusan.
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
