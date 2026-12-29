# Debrief

## Jelaskan balik
Minta mentee memakai kata-katanya sendiri; bantu dengan contoh bila macet.
1. Apa beda over-fetching dan under-fetching, dan contohnya di toko lab?
2. Apa yang dikirim gRPC untuk satu field, dan apa akibatnya kalau kontraknya diubah?
3. Apa tugas schema dan apa tugas resolver?
4. Mengapa status HTTP saja tidak cukup untuk tahu bahwa permintaan gRPC atau GraphQL berhasil?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Perpustakaan kampus punya API gaya REST untuk daftar buku. Lima aplikasi buatan jurusan
  lain memakainya, dan daftar buku jarang berubah. Perpustakaan akan membuat aplikasinya sendiri dengan
  banyak layar yang sering berganti isi. Di belakang, program peminjaman bertanya kepada program denda
  ribuan kali sehari. Program pengawas hanya menghitung status HTTP. Seorang teman mengusulkan: ganti
  semuanya ke GraphQL akhir pekan ini." Apa pendapat Anda, apa rancangan Anda untuk tiap jalur, dan
  bagaimana Anda membuktikan bahwa tidak ada yang rusak?
- **Kriteria tuntas:** (1) Menolak ganti sekaligus: lima aplikasi lain bergantung pada kontrak lama; REST
  dipertahankan, apalagi datanya bisa disimpan sementara. (2) Peminjaman ke denda: gRPC atau REST dengan
  alasan, selalu dengan batas waktu. (3) Aplikasi sendiri: GraphQL atau alamat per layar, dengan biayanya
  (batas berat query, ambil data sekaligus). (4) Pengawas ditambah membaca `errors` atau `grpc-status`.
  (5) Menambah dulu, menghapus belakangan; nomor field tidak dipakai ulang. (6) Bukti: mencoba klien versi
  lama, menghitung request, byte, waktu, dan query. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
