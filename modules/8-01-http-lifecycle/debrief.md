# Debrief

Jawab dengan kata-kata sendiri. Belum lancar itu wajar; mentor boleh mengulang penjelasannya dulu.

## Jelaskan balik
1. Sejak mengetik alamat sampai jawaban pertama tiba, apa saja yang terjadi berurutan?
2. Apa beda `max-age`, `no-cache`, dan `no-store`?
3. Mengapa jawaban `304` tetap memerlukan waktu bila server jauh?
4. Apa yang berubah pada HTTP/2 dibanding HTTP/1.1, dan apa yang tidak?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Aplikasi kurs mata uang dipasang di 20.000 ponsel. Tiap ponsel meminta kurs setiap 5 detik,
  membuka koneksi baru setiap kali, lalu menutupnya. Kurs berubah kira-kira tiap 10 menit, dan angka di
  layar boleh terlambat paling lama 1 menit. Server kewalahan." Apa usul Anda untuk mengurangi beban, dan
  bagaimana membuktikan usul itu berhasil?
- **Kriteria tuntas:** (1) `max-age` atau `s-maxage` di bawah 1 menit, dihitung bersama semua lapisan salinan.
  (2) `ETag` untuk bertanya singkat. (3) Shared cache karena kurs sama untuk semua. (4) Koneksi dipakai
  ulang. (5) Bukti berupa angka sebelum dan sesudah, misalnya jumlah request yang sampai ke server, jumlah
  `304`, koneksi baru, lama tiap tahap, dan umur data terbesar. Tiga dari (1) sampai (4) dengan satu bukti
  terukur sudah cukup untuk pemula. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
