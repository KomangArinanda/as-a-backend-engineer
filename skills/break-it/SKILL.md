---
name: break-it
description: Sesi kerusakan terkontrol di lab mentee. Mentor menyabotase sesuatu sesuai break-it.md modul, mentee mendiagnosis dengan petunjuk bertahap, lalu lab dipulihkan. Pakai di Langkah 5 alur sesi atau saat mentee meminta sesi Break-it.
---

# break-it

Tujuan: mentee belajar mendiagnosis. Bukan menguji siapa yang lebih pintar.

## Sebelum mulai
1. Pastikan tugas mandiri sudah lolos `lab-verify`.
2. Jalankan skill `preflight` (kategori **Break-it**). NO-GO berarti berhenti.
3. Pastikan ini lab, bukan data sungguhan. Mentee harus mengiyakan.
4. Buka `modules/<id>-*/break-it.md`, pilih satu skenario.

## Jalannya
1. **Sabotase.** Beri tahu: "Aku akan merusak satu hal. Jalankan perintah ini
   tanpa bertanya efeknya." Mode A: mentee mengetik perintah *Sabotase*. Mode B:
   mentor menjalankan setelah persetujuan. Bila sabotase memakai skrip, jangan buka
   atau tampilkan isinya.
2. **Gejala.** Tampilkan hanya gejala. Jangan bocorkan sabotase atau akar masalah.
3. **Diagnosis.** Mentee menyelidiki. Tiap kali macet, naik satu petunjuk:
   Petunjuk 1 (penuntun), Petunjuk 2 (arah), lalu tangga di `protocol/messaging.md`.
   Minta mentee menyebut hipotesisnya sebelum menjalankan perintah apa pun.
4. **Ungkap akar masalah** setelah mentee menemukannya, atau setelah petunjuk
   level 4. Mentee yang memperbaikinya, bukan mentor.
5. **Pemulihan.** Jalankan bagian *Pemulihan lab*, lalu cek kondisi bersih
   (ulangi `lab-verify`).
6. **Pertanyaan pencegahan.** "Bagaimana kamu mendeteksi ini lebih awal?"
   Ini bagian dari gerbang pemahaman.

## Catat di progress.md
Skenario, berapa petunjuk yang dibutuhkan, dan hipotesis awal mentee (sering
mengungkap salah kaprah). Bila penyebabnya sudah terbaca oleh mentee (dari perintah
sabotase, isi skrip, atau pesan sebelumnya), jangan memuji "tanpa petunjuk" dan jangan
catat "0 petunjuk": catat "penyebab terlihat", lalu uji dengan pertanyaan varian. Jika memakai petunjuk level 4, masuk ke *Titik macet*.
