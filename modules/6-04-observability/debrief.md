# Debrief

## Jelaskan balik
1. Bedanya liveness dan readiness, dan apa yang dilakukan Compose saat `unhealthy`?
2. Kenapa log error bisa kehilangan `traceId`, padahal filternya sudah benar?
3. Kapan sebuah nilai boleh jadi tag metrik?
4. Endpoint Actuator mana yang kamu buka, dan kenapa hanya itu?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan notifikasi membaca antrean dan memanggil API SMS. Tidak ada endpoint
  untuk pengguna. Tim memasang healthcheck yang memanggil API SMS, me-restart kalau gagal, dan
  mencatat isi pesan lengkap untuk debug." Apa yang salah, dan rancang ulang observabilitasnya.
- **Kriteria tuntas:** (1) Liveness tidak bergantung pada API SMS; restart tidak memperbaikinya.
  (2) Isi pesan dan nomor telepon tidak dicatat; catat id dan status. (3) Jejak dibawa dari pesan
  antrean, karena tidak ada request HTTP. (4) Metrik terbatas: terkirim, gagal, lama kirim, umur
  antrean; tanpa tag nomor telepon. (5) Alert pada rasio gagal atau antrean yang menua, dengan
  langkah pertama. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
