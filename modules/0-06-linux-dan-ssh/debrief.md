# Debrief

## Jelaskan balik
1. Apa bedanya program dan process, dan bagaimana Anda menghentikan process dengan sopan?
2. Apa arti `-rwxr-x---`?
3. Mengapa private key tidak pernah perlu dikirim ke server?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tim Anda berbagi satu komputer Linux, tiap orang punya user sendiri. Anda diminta
  merapikan tiga hal. Pertama, folder laporan berhak `drwxr-xr-x`,
  padahal anggota group tim harus bisa menambah berkas di dalamnya dan orang luar group tidak boleh
  mengaksesnya sama sekali. Kedua, ada program yang memakan prosesor, dan seseorang mengusulkan
  mematikan paksa semua process bernama `java`. Ketiga, anggota baru meminta disalinkan private key milik
  Anda supaya cepat bisa masuk." Apa yang Anda lakukan untuk tiap hal, dan mengapa?
- **Kriteria tuntas:** (1) `chmod 770` pada folder itu (group butuh `w` dan `x`, lainnya nol), sesudah
  memastikan group folder memang group tim.
  (2) Cari PID, periksa pemilik dan argumennya, konfirmasi, minta berhenti dengan `kill <PID>` biasa;
  tidak memakai `-9` atau mematikan massal. (3) Menolak; anggota baru membuat pasangan sendiri dan hanya
  mengirim `.pub`, supaya akses bisa dicabut per orang.
  TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
