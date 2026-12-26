# Tugas mandiri (Lab 4.9 dan 4.17)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/6-03` (dari Persiapan di `index.md`). Fungsi `nyala`, `mati`, `api`, `token`,
`pakai` dan variabel `A`, `J` harus terdefinisi. Folder `latihan` dari K1 sampai K6 sudah dihapus.

## Hasil akhir
API order hanya melayani token yang sah, hanya memberi data milik pemanggil, dan menolak dengan
Problem Details. Plus `TINJAUAN.md`.

## Aturan yang harus berlaku (Lab 4.9)
- `/api/v1/katalog` publik. Selain itu wajib login, **termasuk URL yang belum kamu buat**.
- Token: resource server bawaan, HS256, rahasia dari `JWT_SECRET`. Cek `exp` (wajib ada), `iss`,
  `aud`. Aplikasi **gagal start** kalau rahasia kosong atau kurang dari 32 byte.
- Stateless: tanpa sesi.
- Pengguna biasa hanya membaca dan mendaftar ordernya sendiri; order orang lain `404`. Admin
  (`roles` berisi `ADMIN`) boleh semua.
- `POST`: pemilik order diambil dari token, tidak dari body (`customerId` di body diabaikan).
- `DELETE` hanya admin, dengan `@PreAuthorize`; selain admin `403`.
- `401` dan `403` berbentuk `problem+json`; `401` tetap membawa `WWW-Authenticate`.

## Langkah
1. **Lihat keadaan awal.**
  ```
  nyala && sh $A/uji.sh | tee sebelum.txt; mati
  ```
2. **Lab 4.9.** Buat `keamanan/SecurityConfig` dan ubah `OrderController` serta
   `web/ApiExceptionHandler`.
3. **Buktikan** (aplikasi baru start, karena data di memori):
  ```
  nyala && sh $A/uji.sh | tee sesudah.txt; mati
  (unset JWT_SECRET; nyala; mati); grep -m1 -o "Could not resolve placeholder 'JWT_SECRET'" app.log
  JWT_SECRET=pendek nyala; grep -m1 -o 'JWT_SECRET minimal 32 byte' app.log; mati
  ```
   Keduanya harus `app gagal start`, lalu baris log yang dicari (pesan rahasia pendek boleh
   berbeda; yang penting menyebut panjang minimal).
4. **Lab 4.17, tinjauan.** Baca `$A/tinjau/JwtAuthFilter.java` (jangan dijalankan di aplikasimu).
   Tulis `TINJAUAN.md`: tabel **minimal 8** celah dengan kolom baris, celah, cara mengeksploitasi,
   dan perbaikan. Lalu `## Perbaikan` berisi satu paragraf: kamu tambal filternya atau ganti, dan
   kenapa.

`sesudah.txt` harus sama persis dengan ini:
```
katalog-publik     200 json
tanpa-token        401 problem
token-rusak        401 problem
alg-none           401 problem
kunci-salah        401 problem
kedaluwarsa        401 problem
tanpa-exp          401 problem
iss-salah          401 problem
aud-salah          401 problem
milik-sendiri      200 json
milik-orang-lain   404 problem
admin-baca         200 json
user-hapus         403 problem
admin-hapus        204 -
path-tak-dikenal   401 problem
buat-pemilik       1
daftar-user-A      1 
```

## Petunjuk khusus modul
- `user-hapus` `204`: "Apa yang dibutuhkan supaya `@PreAuthorize` dibaca?"
- `user-hapus` `500`: "Siapa yang menangkap `AccessDeniedException` lebih dulu?"
- Admin `403`: "Klaim mana yang dibaca bawaan, dan apa awalan yang dicari `hasRole`?"
- `tanpa-exp` `200`: "Validator waktu menolak klaim yang tidak ada, atau melewatinya?"
- `401 -`: "Penolakan di filter sampai ke advice atau tidak?"
- Rahasia pendek tetap start: "Kapan panjang kunci baru diperiksa? Kamu mau tahu kapan?"
