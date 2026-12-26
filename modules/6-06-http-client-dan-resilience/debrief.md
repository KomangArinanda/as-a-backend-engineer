# Debrief

## Jelaskan balik
1. Kenapa timeout bukan berarti gagal, dan apa akibatnya untuk status yang kamu simpan?
2. Syarat apa yang harus terpenuhi sebelum sebuah `POST` boleh di-retry?
3. Apa beda peran timeout, circuit breaker, dan bulkhead?
4. Kenapa panggilan HTTP dikeluarkan dari transaksi, dan apa risiko yang muncul sebagai gantinya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan checkout memanggil API kurir dua kali: `GET` ongkir saat halaman dibuka, dan
  `POST` pemesanan penjemputan sesudah bayar. API kurir sering lambat di sore hari dan tidak punya
  idempotency key, tetapi punya `GET` untuk mencari pesanan berdasarkan nomor referensimu."
  Rancang ketahanannya untuk kedua panggilan.
- **Kriteria tuntas:** (1) Timeout di keduanya. (2) `GET` ongkir boleh di-retry sedikit saja, fallback yang jujur
  (cache atau "ongkir belum tersedia"). (3) `POST` penjemputan tidak di-retry buta: cek dulu dengan
  `GET` berdasarkan referensi, baru kirim ulang; "belum ditemukan" belum tentu tidak diproses (request
  pertama bisa masih berjalan), jadi beri jeda, dan kalau tetap ragu biarkan tertunda. (4) Breaker dan batas serentak terpisah per
  panggilan supaya ongkir tidak menyandera pemesanan. (5) Pemesanan dijalankan di luar transaksi, dengan
  status tertunda yang diselesaikan belakangan. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
