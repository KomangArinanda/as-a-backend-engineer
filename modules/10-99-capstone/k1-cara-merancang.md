# K1. Cara merancang sistem [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Merancang berarti mengambil keputusan yang alasannya bisa diperiksa orang lain: apa yang
  dibutuhkan, seberapa besar bebannya, apa pilihannya, bagaimana gagalnya, lalu dibuktikan dengan irisan kecil.
- **Mekanisme:** (1) Tulis kebutuhan fungsi dan mutu dengan angka. (2) Hitung perkiraan beban dari asumsi yang
  tertulis. (3) Gambar jalur satu request dan tentukan pemilik tiap data. (4) Tanyakan bagaimana tiap bagian
  bisa gagal. (5) Catat keputusan di ADR. (6) Bangun irisan paling berisiko dan ukur.
- **Analogi:** Merancang rumah: gambar dan hitungan dulu, baru semen. Analogi ini berhenti di satu titik:
  perangkat lunak murah diubah selagi masih di kertas dan irisan, dan boleh diubah berkali-kali.
- **Salah kaprah umum:** (1) "Rancangan adalah gambar kotak." Gambar tanpa angka dan alasan tidak bisa diperiksa.
  (2) "Angka harus tepat dulu baru boleh menghitung." Asumsi tertulis sudah cukup, lalu diperbarui.
  (3) "Teknologi dipilih lebih dulu."
- **Pendalaman:** [S] Ulangi estimasi dengan asumsi sepuluh kali lipat dan catat bagian mana yang berubah.
  [B] Minta teman membaca ADR Anda lalu mencari asumsi yang lemah.

## Catatan halaman (untuk mentor)
`pages/k1-cara-merancang.html` sengaja hanya mengajarkan cara kerja, dengan contoh di domain lain
(pengumpulan tugas). Peta gejala ke solusi dan hal yang menjawab tugas KRS tidak ada di halaman karena ini
ujian. Jangan menambahkannya sebagai petunjuk.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Teman Anda merancang aplikasi antrean klinik kampus. Ia membuka dengan, "Saya akan pakai
  cache dan tiga server." Apa yang Anda tanyakan lebih dulu, dan mengapa urutan itu penting?
- **Pertanyaan varian:** Rancangannya sudah berisi gambar dan hitungan, tetapi tidak ada satu pun kalimat
  tentang kegagalan atau alternatif. Apa yang belum bisa Anda nilai darinya?
- **Kriteria tuntas:** Menanyakan kebutuhan dan angka beban lebih dulu, dengan alasan bahwa pilihan bergantung
  padanya. Varian: tidak bisa menilai apa yang dirasakan pengguna saat ada bagian mati, dan mengapa pilihan
  itu dipilih dibanding yang lain, sehingga keputusan tidak bisa ditinjau ulang.
- **Jawaban keliru yang lazim:** "Tiga server pasti lebih aman." "Gambarnya sudah bagus."

## Hands-on
Melihat bagaimana asumsi mengubah angka. Jalankan dari folder mana pun.
- **Prediksi (pertanyaan ke mentee):** 1.200 mahasiswa mengunggah tugas. Menurut Anda, berapa kali lebih besar
  beban 10 menit terakhir dibanding rata-rata sehari: 2 kali, 10 kali, atau lebih?
- **Perintah:**

      java $REPO/modules/10-99-capstone/aset/ContohTugas.java

- **Hasil diharapkan:**

      rata-rata sehari   unggah_per_detik=0.014 masuk_mb_per_detik=0.07 bersamaan=0.11
      10 menit terakhir  unggah_per_detik=1.200 masuk_mb_per_detik=6.00 bersamaan=9.60
      puncak             unggah_per_detik=3.600 masuk_mb_per_detik=18.00 bersamaan=28.80

  Pemisah desimal bisa berupa koma, mengikuti pengaturan bahasa komputer Anda.
- **Gerbang 2:** Mengapa angka rata-rata sehari menyesatkan untuk memutuskan ukuran sistem ini?
