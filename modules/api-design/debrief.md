# Debrief

## Jelaskan balik
1. Ceritakan beda offset dan cursor kepada teman yang belum pernah mendengarnya.
2. Mengapa server yang memutuskan urutan apa saja yang boleh diminta?
3. Bagian mana yang paling lama Anda kerjakan, dan apa yang akan Anda lakukan lebih dulu lain kali?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Sistem perpustakaan kampus membuka API katalog untuk tim aplikasi ponsel. Katalognya puluhan
  ribu buku, pustakawan menambah buku sepanjang hari, tim ponsel ingin daftar gulir tak berujung dan
  pencarian per rak. Bulan depan field `tersedia` (benar atau salah) harus menyatakan jumlah eksemplar
  yang tersisa." Rancang endpoint daftar, bentuk jawabannya, parameter yang diizinkan, dan rencana perubahan field.
- **Kriteria tuntas:** (1) Cursor dengan urutan unik dan batas `size`. (2) Amplop konsisten dengan penanda
  lanjutan, error `problem+json`. (3) Saringan dan urutan dari allowlist, nilai lain `400`. (4) Field angka
  baru ditambahkan, `tersedia` dipertahankan sementara dengan tenggat, atau versi baru.
  (5) Menyebut cara mendokumentasikan dan memberi tahu tim ponsel. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
