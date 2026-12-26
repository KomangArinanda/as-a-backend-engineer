# Debrief

## Jelaskan balik
1. Apa saja yang diperiksa sebelum sebuah token dipercaya, dan apa akibat melewatkan tiap poin?
2. Kenapa resource server bawaan dipilih dibanding filter sendiri?
3. Beda "sudah login", "punya peran", dan "pemilik data".
4. Kapan `401`, `403`, `404`?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Aplikasi klinik: pasien melihat rekam medisnya, dokter melihat pasien yang
  dirawatnya, admin mengelola akun tetapi tidak boleh membaca diagnosis. Draf rekanmu: satu rahasia
  HMAC dibagi ke semua layanan, token umur 30 hari, endpoint `GET /rekam/{id}` cukup
  `authenticated()`." Rancang ulang otentikasi dan otorisasinya.
- **Kriteria tuntas:** (1) Kunci asimetris atau pemeriksaan terpusat: layanan pemeriksa tidak bisa
  menerbitkan token. (2) Access token pendek, refresh bisa dicabut. (3) Cek relasi dokter dan
  pasien di data, bukan hanya peran. (4) Admin tidak otomatis boleh membaca semua. (5) `aud` per
  layanan, dan akses ke rekam medis dicatat. TODO(mentor): bobot tiap poin.
