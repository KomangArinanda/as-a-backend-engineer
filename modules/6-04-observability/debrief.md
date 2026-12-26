# Debrief

## Jelaskan balik
1. Bedanya liveness dan readiness, dan apa yang dilakukan Compose saat `unhealthy`?
2. Kenapa log error bisa kehilangan `traceId`, padahal filternya sudah benar?
3. Kapan sebuah nilai boleh jadi tag metrik?
4. Endpoint Actuator mana yang kamu buka, dan kenapa hanya itu?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Job impor stok jalan tiap malam, tanpa pengguna HTTP. Pagi ini gudang bilang
  separuh barang masih memakai angka kemarin, padahal job tercatat 'sukses'. Lognya puluhan ribu
  baris 'baris diproses' berisi baris CSV utuh, termasuk harga beli dari pemasok. Metriknya satu
  counter bertag kode barang." Apa yang salah, dan rancang ulang observabilitasnya.
- **Kriteria tuntas:** (1) Tiap jalan punya id di MDC, dipasang di awal dan dilepas di akhir.
  (2) Harga beli dan baris utuh tidak dicatat; yang dicatat id jalan, jumlah, dan alasan tolak.
  (3) Counter diproses, ditolak, dan gagal dengan tag dari daftar pendek, bukan kode barang; timer
  lama job. (4) Alert dari sisi hasil: tidak ada jalan yang lengkap sampai jam tertentu, atau rasio
  baris ditolak melewati ambang, dengan pemilik dan langkah pertama. Nilai tambah (tidak wajib):
  "sukses" baru dipercaya kalau jumlah masuk sama dengan yang diproses ditambah yang ditolak.
  TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
