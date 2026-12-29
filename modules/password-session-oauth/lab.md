# Tugas mandiri: registrasi, login, session, logout

Folder kerja: `~/labs/spring/password-session-oauth` (Persiapan ada di `index.md`). Kerjakan berurutan.
Sesudah mengubah kode, jalankan `nyala`, lalu `bash $A/uji.sh <nomor tahap>`. Pemeriksa membuat akun uji
sendiri, jadi boleh diulang. Mulai dari baris `gagal` paling atas.

Sumber kode ada di `src/main/java/lab/idp/akun/`. Cari bagian kosong dengan `grep -rn TODO src`.
Endpoint yang belum dikerjakan menjawab `501`. Anda hanya mengubah `service/AuthService.java` dan
`controller/AuthController.java`.

| Endpoint | Isi request | Sukses | Gagal |
|---|---|---|---|
| `POST /api/daftar` | `email`, `password` | `201` | `400`, `409` |
| `POST /api/login` | `email`, `password` | `200` + cookie | `400`, `401` |
| `GET /api/saya` | cookie | `200` | `401` |
| `POST /api/logout` | cookie | `204` | - |

## Tahap 1: registrasi (40 menit)
Lengkapi `daftar` di `AuthService`. Alat yang sudah tersedia: `repository` (lihat `AkunRepository`) dan
`encoder` (lihat `PasswordConfig`; cari method untuk membuat hash). Email yang sudah ada ditolak dengan
`KonflikException`. Jawaban memakai `AkunResponse`, yang tidak punya field password.

**Hasil:** `TAHAP 1 LULUS`. Lihat buktinya: `pm -c 'SELECT id, email, password_hash FROM akun'`.

## Tahap 2: periksa login (40 menit)
Lengkapi `periksa`. Cocokkan password dengan `encoder.matches(yangDiketik, hashTersimpan)`; jangan membuat
hash baru lalu membandingkan teksnya. Email yang tidak dikenal dan password yang salah harus menghasilkan
jawaban yang sama persis. Coba juga membuat keduanya sama lamanya: untuk apa `hashPalsu` disediakan?

**Hasil:** `TAHAP 2 LULUS`.

## Tahap 3: session (45 menit)
Di `AuthController`, lengkapi `login` dan `saya`. Method yang Anda perlukan ada pada `HttpServletRequest`
(`getSession`) dan `HttpSession` (`setAttribute`, `getAttribute`, `invalidate`). Perhatikan bedanya
`getSession(false)` dengan `getSession(true)`. Login selalu menghasilkan session ID baru.

**Hasil:** `TAHAP 3 LULUS`. Lihat sendiri cookie-nya:

    api /api/daftar -H "$J" -d '{"email":"sari@contoh.test","password":"kucing-oren-99"}'
    api /api/login -c s.cookie -H "$J" -d '{"email":"sari@contoh.test","password":"kucing-oren-99"}'
    cat s.cookie
    api /api/saya -b s.cookie

## Tahap 4: logout (20 menit)
Lengkapi `logout`. Sesudahnya, salinan cookie lama harus ditolak. Logout tanpa session tetap `204`.

**Hasil:** `TAHAP 4 LULUS` (pemeriksa ini juga mengulang tahap 1 sampai 3).

## Keadaan akhir
`TAHAP 4 LULUS`, dan Anda dapat menjelaskan tiap baris yang Anda tulis. Buat `CATATAN.md` di folder proyek:
tiga hal yang belum ditangani aplikasi ini (misalnya percobaan password berulang atau HTTPS).

## Petunjuk
Minta kepada mentor. Mentor menjawab bertahap, dimulai dari pertanyaan penuntun.
