# K1. OWASP API dan hak atas data [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Anggota koperasi boleh masuk ruangan, tetapi bisa membuka
  loker siapa saja.
- **Inti:** Login hanya membuktikan siapa pemanggilnya. Tiap data yang diminta
  masih harus dicek: apakah pemanggil ini berhak atas data **itu**.
- **Istilah:** *API* (pintu yang dipakai program lain untuk meminta data),
  *OWASP API Security Top 10* (daftar risiko API yang paling sering, disusun
  organisasi nirlaba OWASP), *BOLA* atau *IDOR* (mengganti nomor data lalu
  mendapat milik orang lain).
- **Analogi:** Resepsionis hotel. Analogi berhenti di sini: resepsionis mengenali
  wajah, sedangkan aplikasi hanya tahu apa yang ia periksa sendiri.
- **Mekanisme:**
  1. Authentication: siapa Anda. Gagal dijawab `401`.
  2. Authorization: bolehkah Anda, untuk data ini. Gagal dijawab `403` atau `404`.
  3. Syarat pemilik ditaruh di query: `WHERE id = ? AND pemilik = ?`.
  4. Kolom yang dikirim dipilih satu per satu, bukan `SELECT *`.
- **Contoh:** `GET /api/alamat/2` oleh budi padahal alamat 2 milik sari.
- **Salah kaprah:** "Sudah login berarti aman." "Tombolnya disembunyikan, jadi
  tidak bisa dipanggil."
- **Rangkuman:** login bukan izin; periksa pemilik di tiap endpoint; kirim kolom
  seperlunya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Guru yang sudah login bisa membuka `GET /api/nilai/{siswaId}`. Aplikasi hanya
  memeriksa bahwa pemanggil berperan guru. Apa yang masih kurang, dan bagaimana
  Anda memeriksanya?
- **Pertanyaan varian:** `POST /api/transfer` menerima field `dariRekening` dari pemanggil yang sudah
  login. Apa yang harus diperiksa sebelum uang dipindahkan?
- **Kriteria tuntas:** Menyebut bahwa peran tidak membuktikan hubungan dengan data itu; guru mana pun
  bisa membaca siswa mana pun; pemeriksaan hubungan guru dan kelas siswa di
  server. Varian: rekening itu harus milik pemanggil.
- **Jawaban keliru yang lazim:** "Perannya sudah guru, jadi aman."

## Hands-on
- **Persiapan penjelasan:** Jalankan `nyala`. `-u budi:...` berarti login sebagai budi. Semua data ini palsu.
- **Prediksi (pertanyaan ke mentee):** Budi login, lalu meminta alamat nomor 2 yang milik sari. Apa jawabannya?
- **Perintah:**
  ```
  nyala
  curl -s -u budi:$SANDI_LATIHAN $U/api/alamat/2; echo
  curl -s -u budi:$SANDI_LATIHAN $U/api/profil; echo
  mati
  ```
- **Hasil diharapkan:** `app siap`, lalu alamat milik sari (`"jalan":"Jalan Kenanga 17"`), lalu profil
  budi yang ikut membawa `sandi_hash` dan `peran`.
- **Gerbang 2:** Aplikasi tahu budi siapa, tetapi tidak pernah membandingkannya dengan pemilik data.
