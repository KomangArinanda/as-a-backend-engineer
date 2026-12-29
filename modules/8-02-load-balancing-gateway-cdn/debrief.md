# Debrief

## Jelaskan balik
1. Apa yang bisa dilakukan load balancer L7 yang tidak bisa dilakukan L4, dan apa biayanya?
2. Kapan least connections memberi hasil berbeda dari round robin?
3. Apa beda passive dan active health check?
4. Aturan apa yang pantas di gateway, dan apa syarat agar header buatan gateway bisa dipercaya?
5. Response seperti apa yang aman disimpan di CDN?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "API mitra berjalan di empat instance. Setiap deploy mengganti instance satu per satu, dan
  selama deploy mitra melihat lonjakan `502`. Sebagian `POST` pembayaran yang mereka ulang menjadi ganda."
  Rancang proses deploy dan aturan pengulangannya, serta cara membuktikan hasilnya.
- **Kriteria tuntas:** (1) Instance dikeluarkan dari load balancer sebelum dihentikan, lalu request yang sedang
  berjalan diselesaikan (draining dan graceful shutdown). (2) Instance baru masuk hanya sesudah siap.
  (3) `POST` diulang hanya dengan penanda unik yang dikenali server. (4) Kapasitas tiga instance cukup.
  (5) Bukti: beban uji selama deploy, jumlah error, dan jumlah pembayaran ganda. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
