# Debrief

## Jelaskan balik
1. Ceritakan apa yang terjadi pada password sejak diketik saat daftar sampai dipakai saat login.
2. Sesudah login, bagaimana server tahu request berikutnya berasal dari orang yang sama?
3. Bagian mana yang paling membingungkan, dan dengan contoh apa Anda akhirnya memahaminya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Perpustakaan daerah punya meja komputer bersama. Anggota login untuk memesan buku, dan
  petugas dapat menonaktifkan anggota yang menunggak. Ada usulan menambahkan tombol 'Masuk dengan akun
  email kampus'." Rancang: apa yang disimpan untuk tiap akun, apa yang terjadi pada session saat logout, diam
  lama, ganti password, dan penonaktifan, serta data apa yang Anda percaya dari penyedia email kampus.
- **Kriteria tuntas:** (1) Password disimpan sebagai hash bersalt yang lambat; akun dari penyedia luar tidak
  punya password di sini. (2) Logout menghapus session di server; ada idle timeout; ganti password dan
  penonaktifan mengakhiri session yang masih hidup (atau status akun diperiksa tiap request). (3) Memakai
  OIDC authorization code: `state` diperiksa, identitas diambil dari ID token yang diverifikasi dan dikenali
  lewat penerbit beserta `sub`. (4) Menyebut satu risiko komputer bersama. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
