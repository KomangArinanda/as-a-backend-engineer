# K5. Architecture Decision Record (ADR) [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Enam bulan kemudian tidak ada yang ingat mengapa sesuatu dibuat begitu, lalu seseorang
  "merapikannya" dan masalah lama muncul lagi.
- **Inti:** ADR adalah catatan pendek untuk satu keputusan arsitektur: konteks, pilihan, keputusan, konsekuensi.
- **Istilah:** *arsitektur* (keputusan bentuk sistem yang mahal diubah), *ADR*, *trade-off* (mendapat sesuatu
  dengan melepas yang lain), *superseded* (digantikan keputusan yang lebih baru).
- **Analogi:** Notula rapat yang mencatat alasan. Analogi berhenti di sini: notula merekam semua obrolan, ADR hanya
  satu keputusan.
- **Mekanisme:**
  1. Tulis konteks berupa fakta dan batasan.
  2. Tulis minimal dua pilihan, termasuk "tidak berubah" bila masuk akal.
  3. Tulis keputusan dan alasannya.
  4. Tulis konsekuensi baik dan buruk, serta kapan ditinjau lagi.
  5. Simpan di repo. Bila berubah, buat ADR baru dan tandai yang lama superseded.
- **Contoh:** "Harga disalin ke pesanan karena nota tidak boleh berubah. Harganya: data harga ada di dua tempat."
- **Salah kaprah:** "ADR adalah dokumen desain panjang." "Cukup tulis keputusannya." "ADR lama dihapus bila usang."
- **Rangkuman:** satu ADR satu keputusan; alasan dan harga ditulis; riwayat tidak dihapus.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim menulis ADR "Kami memakai antrean." tanpa isi lain. Apa yang hilang, dan mengapa itu
  merugikan orang baru?
- **Pertanyaan varian:** Keputusan lama ternyata tidak cocok lagi. Apa yang dilakukan pada ADR lama?
- **Kriteria tuntas:** menyebut konteks, pilihan lain, dan konsekuensi beserta akibat praktisnya. Varian: ditandai
  superseded dan dirujuk ADR baru, tidak dihapus.
- **Jawaban keliru yang lazim:** "Tinggal diedit saja supaya bersih."

## Hands-on
- **Persiapan penjelasan:** `adr-templat.md` berisi kerangka. Kita menghitung bagian yang masih perlu diisi.
- **Prediksi (pertanyaan ke mentee):** Judul bagian apa saja yang harus ada?
- **Perintah:**
  ```
  mkdir -p latihan && cp adr-templat.md latihan/adr.md
  grep '^## ' latihan/adr.md
  grep -c '<' latihan/adr.md
  ```
- **Hasil diharapkan:** `## Konteks`, `## Pilihan`, `## Keputusan`, `## Konsekuensi`, lalu `9` (baris yang masih
  memuat tempat isian).
- **Gerbang 2:** Kerangka memaksa alasan dan harga ikut tertulis, bukan hanya hasil.
