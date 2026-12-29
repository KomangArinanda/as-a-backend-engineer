# Debrief

## Jelaskan balik
1. Apa beda over-fetching dan under-fetching, dan contohnya di lab ini?
2. Apa yang dikirim gRPC di kabel untuk satu field, dan apa akibatnya bagi perubahan kontrak?
3. Apa tugas schema dan apa tugas resolver?
4. Mengapa status HTTP saja tidak cukup untuk memantau gRPC dan GraphQL?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Sebuah perusahaan kurir punya REST API pelacakan yang sudah dipakai ratusan toko mitra.
  Status paket dibaca berulang kali dari balik CDN tetapi jarang berubah. Di dalam, layanan rute memanggil
  layanan tarif ribuan kali per detik. Aplikasi kurir baru akan punya banyak layar yang sering berubah.
  Pemantauan hanya menghitung status code. Seorang anggota tim mengusulkan mengganti semuanya dengan
  GraphQL dalam satu rilis." Nilai usulan itu, susun rancangan Anda, jelaskan cara mengubah kontrak tanpa
  merusak pemakai lama, dan cara membuktikan hasilnya.
- **Kriteria tuntas:** (1) Menolak penggantian sekaligus: mitra bergantung pada kontrak lama dan CDN tidak
  menyimpan `POST` secara otomatis; REST dipertahankan dengan cache header dan `ETag`. (2) Tarif internal:
  gRPC dengan deadline bila pengukuran mendukung, nomor field tidak dipakai ulang. (3) Aplikasi kurir:
  GraphQL atau endpoint per layar, dengan biaya disebut (batas biaya query, pemuatan per kumpulan).
  (4) Pemantauan ditambah untuk `errors` dan `grpc-status`. (5) Perubahan aditif lebih dulu, penghapusan
  sesudah pemakaian terukur habis. (6) Bukti: rasio hit CDN, latensi, query per request, dan uji klien
  versi lama. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
