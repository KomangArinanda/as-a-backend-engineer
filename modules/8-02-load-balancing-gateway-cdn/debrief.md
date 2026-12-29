# Debrief

## Jelaskan balik
Minta mentee menjawab dengan kata sendiri, seolah menjelaskan kepada teman sekelas.
1. Apa yang bisa dilakukan load balancer L7 yang tidak bisa dilakukan L4, dan apa biayanya?
2. Kapan least connections memberi hasil berbeda dari round robin?
3. Apa beda passive dan active health check?
4. Aturan apa yang pantas di gateway, dan kapan header buatan gateway bisa dipercaya?
5. Response seperti apa yang aman disimpan di CDN?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Pada hari pengumuman, ribuan mahasiswa membuka situs kampus bersamaan. Semua melihat halaman
  pengumuman dan logo yang sama, lalu masing-masing membuka nilainya sendiri. Situs berjalan di tiga instance,
  dan salah satunya sering menjadi lambat." Apa yang Anda pasang di depan ketiga instance itu, mengapa, dan
  bagaimana Anda membuktikan bahwa rancangan itu bekerja?
- **Kriteria tuntas:** (1) Pengumuman dan logo disimpan di cache, nilai pribadi tidak. (2) Memilih least
  connections atau memberi alasan lain yang berkaitan dengan instance lambat. (3) Ada batas waktu dan
  percobaan ulang untuk request yang aman diulang. (4) Dua instance yang tersisa sanggup menanggung beban.
  (5) Bukti: mencoba dengan banyak request, mematikan satu instance, dan memeriksa nilai milik dua akun.
  TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
