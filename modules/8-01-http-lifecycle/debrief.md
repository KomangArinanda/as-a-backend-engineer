# Debrief

## Jelaskan balik
1. Sebutkan fase satu request HTTPS dari nama sampai byte pertama, dan berapa RTT masing-masing.
2. Apa beda `max-age`, `no-cache`, dan `no-store`?
3. Mengapa `304` tidak menghilangkan latensi jaringan?
4. Apa yang berubah di HTTP/2 dibanding HTTP/1.1, dan apa yang tidak?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "20.000 aplikasi mobile memanggil `GET /api/kurs` setiap 5 detik. Kurs berubah kira-kira
  tiap 10 menit, dan data boleh basi paling lama 1 menit. Server kewalahan, dan banyak klien membuat client
  HTTP baru pada setiap pemanggilan." Rancang pengurangan bebannya dan cara membuktikan hasilnya.
- **Kriteria tuntas:** (1) `max-age` atau `s-maxage` di bawah batas basi, dihitung bersama semua lapisan cache.
  (2) `ETag` untuk revalidasi. (3) Shared cache karena datanya sama untuk semua. (4) Client dipakai ulang
  supaya handshake tidak berulang. (5) Bukti: rasio hit, rasio `304`, jumlah koneksi baru, waktu per fase,
  dan umur data terbesar. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
