# K2. SQL injection [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Petugas menyalin isi formulir ke surat perintah tanpa
  membedakan mana isian dan mana perintah.
- **Inti:** Bila teks dari pemanggil disambung ke perintah SQL, teks itu bisa
  mengubah arti perintah. Ini disebut SQL injection.
- **Istilah:** *SQL* (bahasa untuk bertanya ke database), *parameter* (tempat
  kosong `?` yang diisi nilai secara terpisah), *allowlist* (daftar pilihan yang
  diizinkan; selain itu ditolak).
- **Analogi:** Formulir dengan kotak isian. Analogi berhenti di sini: manusia
  bisa curiga pada isian aneh, database tidak.
- **Mekanisme:**
  1. Sambungan teks: database membaca gabungan sebagai satu perintah.
  2. Tanda `'` menutup teks lebih awal, `--` membuang sisa perintah.
  3. Parameter: perintah dan nilai dikirim terpisah, nilai tidak pernah dibaca
     sebagai perintah.
  4. Nama kolom dan arah urutan tidak bisa menjadi parameter: pakai allowlist.
- **Contoh:** `nama = 'ketua' --'` membuat pemeriksaan password hilang.
- **Salah kaprah:** "Cukup buang karakter berbahaya." "Sudah pakai library
  database, pasti aman."
- **Rangkuman:** nilai lewat `?`; nama kolom lewat allowlist; jangan menampilkan
  detail error ke pemanggil.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan Anda menghapus semua tanda `'` dari input, lalu menyusun
  `"... WHERE nomor = " + nomor`. Apakah sudah aman? Jelaskan.
- **Pertanyaan varian:** Sesudah pencarian diperbaiki memakai `?`, mengetik `%` saja tetap menampilkan
  semua pesanan milik Anda. Apakah ini SQL injection? Jelaskan.
- **Kriteria tuntas:** Tidak aman: angka tidak memakai kutip, sehingga `1 OR 1=1` tetap mengubah
  syarat; perbaikan memakai parameter. Varian: bukan; `%`
  hanya nilai yang berarti "apa saja" bagi `LIKE`, bentuk perintah dan syarat
  pemilik tidak berubah.
- **Jawaban keliru yang lazim:** "Tanda kutip sudah dibuang, jadi aman."

## Hands-on
- **Persiapan penjelasan:** `%27` adalah tanda `'` yang ditulis untuk alamat web, `%20` spasi, `%3D` tanda
  `=`. Teks kedua dibaca: `' OR 1=1 --`.
- **Prediksi (pertanyaan ke mentee):** Berapa baris muncul untuk pencarian kedua, dan milik siapa saja?
- **Perintah:**
  ```
  nyala
  curl -s -u budi:$SANDI_LATIHAN "$U/api/cari?kata=tas"; echo
  curl -s -u budi:$SANDI_LATIHAN "$U/api/cari?kata=%27%20OR%201%3D1%20--%20"; echo
  mati
  ```
- **Hasil diharapkan:** Baris pertama satu pesanan (`tas kuliah`). Baris kedua empat pesanan, termasuk
  `kalkulator` milik sari.
- **Gerbang 2:** `OR 1=1` selalu benar, sehingga syarat pemilik tidak lagi membatasi.
