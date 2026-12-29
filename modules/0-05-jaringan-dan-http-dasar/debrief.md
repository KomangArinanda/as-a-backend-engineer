# Debrief

## Jelaskan balik
1. Apa yang terjadi sejak Anda menekan `Enter` pada alamat di browser sampai isinya muncul?
2. Apa beda peran IP address dan port?
3. Apa saja isi sebuah response HTTP?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Server jadwal kampus dipindah ke komputer baru. Nama kampusnya sudah diarahkan ke alamat
  baru, tetapi program di sana dinyalakan di port `58200`, padahal tautan lama menyebut `58105`. Mahasiswa
  yang membuka tautan lama gagal. Ada pula yang mengganti portnya, mengetik path dengan salah, dan tetap
  dianggap 'berhasil' oleh alat pemeriksa karena server menjawab `200`." Apa saja masalahnya, di tahap
  mana masing-masing terjadi, dan apa yang perlu diubah?
- **Kriteria tuntas:** (1) DNS bukan masalah karena nama sudah mengarah ke alamat baru. (2) Tautan lama
  menuju port yang tidak didengarkan; samakan port server dengan tautan atau perbarui tautan. (3) Path
  salah seharusnya dijawab `404`; server perlu diperbaiki. (4) Menyebut cara memeriksa tiap tahap.
  TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
