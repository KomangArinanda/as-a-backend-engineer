# Debrief

## Jelaskan balik
Minta mentee menjawab seolah menjelaskan kepada teman sekelas, tanpa istilah yang tidak ia pahami.
1. Apa beda bertanya berkala, menahan jawaban, SSE, dan WebSocket?
2. Mengapa sambungan yang diam bisa diputus, dan apa yang mencegahnya?
3. Apa yang dilakukan client dan server sesudah sambungan putus?
4. Mengapa menambah server bisa membuat sebagian orang tidak mendapat kabar?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Kampus membuat layar skor pertandingan antarjurusan. Ribuan penonton hanya melihat, skor
  berubah beberapa kali per menit, sinyal di lapangan sering hilang, dan satu server tidak cukup." Pilih cara
  mengirim kabar, jelaskan apa yang terjadi saat sinyal seorang penonton hilang lalu kembali, dan bagaimana
  semua penonton tetap mendapat skor yang sama.
- **Kriteria tuntas:** (1) Memilih SSE (atau polling jarang dengan alasan yang masuk akal) karena arahnya satu.
  (2) Menyambung ulang dengan jeda dan mengambil skor yang terlewat atau skor terbaru. (3) Semua server
  menerima kabar lewat perantara bersama. (4) Menyebut heartbeat dan perantara yang tidak boleh menahan kabar.
  (5) Menyebut cara mengujinya. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
