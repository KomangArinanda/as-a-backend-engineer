# K4. CORS, CSRF, dan header keamanan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Seseorang yang sedang login membuka halaman lain, lalu halaman
  itu menyuruh browsernya mengirim permintaan atas namanya.
- **Inti:** Browser punya aturan tambahan. CORS mengatur web mana boleh membaca
  jawaban, pelindung CSRF memastikan permintaan memang dari halaman kita, header
  keamanan memberi petunjuk perilaku kepada browser.
- **Istilah:** *origin* (skema, host, dan port), *cookie* (catatan kecil yang
  dikirim browser otomatis), *CSRF* (situs lain menumpang cookie Anda).
- **Analogi:** Stempel. Analogi berhenti di sini: CORS hanya dipatuhi browser,
  program lain tidak peduli.
- **Mekanisme:**
  1. CORS: server menjawab header `Access-Control-Allow-Origin` hanya untuk
     origin yang diizinkan. Bukan pengganti login.
  2. CSRF: form asli membawa token rahasia; situs lain tidak bisa membacanya.
     Perlu bila kredensial terkirim otomatis.
  3. Header: `nosniff`, `Content-Security-Policy`, `X-Frame-Options`,
     `Cache-Control`.
- **Contoh:** preflight dari origin asing yang dijawab dengan izin.
- **Salah kaprah:** "CORS melindungi API dari semua orang." "CSRF boleh
  dimatikan supaya POST tidak `403`."
- **Rangkuman:** allowlist origin; CSRF aktif bila memakai cookie; pasang header.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi memakai cookie dan pelindung CSRF bawaan menyala. Seorang rekan membuat
  `GET /akun/hapus` agar bisa dipasang sebagai tautan. Mengapa ini tetap berbahaya?
- **Pertanyaan varian:** API katalog publik tanpa login dan tanpa cookie diminta bisa dibaca web mana
  pun. Apakah `Access-Control-Allow-Origin: *` di sini berbahaya?
- **Kriteria tuntas:** Pelindung CSRF bawaan hanya memeriksa request pengubah data seperti `POST`, bukan
  `GET`; tautan atau gambar di situs lain memicu `GET` berikut cookie. Ubah menjadi
  `POST`. Varian: boleh, karena
  datanya memang publik dan tidak ada kredensial yang ikut.
- **Jawaban keliru yang lazim:** "Aman karena CSRF menyala."

## Hands-on
- **Persiapan penjelasan:** *Preflight* adalah permintaan `OPTIONS` yang dikirim browser lebih dulu untuk
  bertanya apakah suatu origin diizinkan. Di sini `curl` meniru browser.
- **Prediksi (pertanyaan ke mentee):** Apakah server mengizinkan `http://jahat.contoh.test` membaca jawaban?
- **Perintah:**
  ```
  nyala
  curl -s -D - -o /dev/null -X OPTIONS -H 'Origin: http://jahat.contoh.test' -H 'Access-Control-Request-Method: GET' $U/api/profil
  mati
  ```
- **Hasil diharapkan:** Status `200` dengan `Access-Control-Allow-Origin: http://jahat.contoh.test` dan
  `Access-Control-Allow-Credentials: true`.
- **Gerbang 2:** Pola `*` membuat server memantulkan origin apa pun, lengkap dengan izin kredensial.
