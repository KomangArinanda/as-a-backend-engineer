# Debrief

## Jelaskan balik
1. Apa hubungan tabel, baris, kolom, dan primary key?
2. Apa yang Anda lakukan sebelum dan sesudah mengubah data, dan mengapa?
3. Apa beda `JOIN` dan `LEFT JOIN`?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Sebuah perpustakaan punya tabel `buku` (`id`, `judul`) dan `peminjaman` (`id`, `buku_id`,
  `anggota`, `jatuh_tempo`). Kepala perpustakaan meminta daftar **semua** buku beserta berapa kali dipinjam,
  termasuk yang belum pernah. Sesudah itu petugas diminta memundurkan jatuh tempo **satu** peminjaman milik
  seorang anggota yang sedang meminjam tiga buku." Bagaimana Anda menulis keduanya, dan apa yang Anda periksa?
- **Kriteria tuntas:** (1) `LEFT JOIN` dengan `buku` di kiri. (2) `count` pada kolom `peminjaman`, bukan
  `count(*)`, dan `GROUP BY` menyertakan `buku.id`. (3) Mencari baris yang dimaksud dengan `SELECT`, lalu
  `UPDATE` memakai `id` peminjaman, bukan nama anggota. (4) `BEGIN`, periksa `UPDATE 1` dan isinya, baru
  `COMMIT` atau `ROLLBACK`. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
