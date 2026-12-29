---
id: password-session-oauth
title: "Password Hashing, Session, OAuth"
summary: Menyimpan password sebagai hash bersalt, membuat login dengan session dan cookie yang benar-benar berakhir saat logout, serta memahami token, OAuth, dan OIDC secara konsep.
track: 6
level: W
env: any
est_time: 300m
prereqs: [4-06, 4-07]
status: draft
---

# Password Hashing, Session, OAuth

Folder modul: `modules/password-session-oauth/`. Setiap berkas maksimal 200 baris. Versi Java, Spring Boot,
dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

Hampir setiap aplikasi meminta pengguna login. Di modul ini Anda melengkapi registrasi, login, dan logout
pada aplikasi kecil. Kerangkanya sudah jalan; Anda hanya mengisi empat bagian. JWT tidak dibahas di sini
(ada di modul 6-03).

**Lingkungan:** `env: any`. Anda memerlukan JDK, Docker dengan Compose, `curl`, `unzip`, `openssl`, `bash`,
dan RAM kosong kurang lebih 1 GB. Windows memakai WSL2. Aplikasi memakai port `8650`, tiruan OAuth `8651`,
database `5650`, semuanya hanya di `127.0.0.1`. Project Compose: `idp-lab-password-session-oauth`.
Unduhan pertama memerlukan internet.

**Catatan untuk agen (mentor):**
- Sapa mentee dengan "Anda". Blok kode ditulis menjorok; sajikan tanpa indentasi saat mentee menyalin.
- **Jangan membuka atau membacakan** `aset/rusak.sh`, `aset/sabotase/`, `break-it.md`, dan `review.md`
  kepada mentee.
- Satu tahap per pesan. Jalankan `uji.sh` tahap itu bersama mentee sebelum pindah.

## Persiapan (sekali)

`<repo>` adalah folder repo mentoring. Isi versi dari tabel README (`PG_TAG` cukup versi mayor).

    export REPO=<repo>
    export A=$REPO/modules/password-session-oauth/aset
    export BOOT_VERSION=<isi dari README>
    export JAVA_VERSION=<isi dari README>
    export PG_TAG=<versi mayor dari README>
    bash $A/siapkan.sh
    . $A/bantu.sh
    nyala
    bash $A/uji.sh 0

**Hasil diharapkan:** `lab siap di ...`, lalu `aplikasi siap`, lalu `TAHAP 0 LULUS`. Build pertama bisa
beberapa menit. Bila `siapkan.sh` dijalankan lagi, proyek lama **dipindah** ke folder
`password-session-oauth.lama.<waktu>`, tidak dihapus. Database lab tidak ikut diulang.

`bantu.sh` memindahkan Anda ke `~/labs/spring/password-session-oauth` dan menyediakan `nyala` (membangun
ulang lalu menjalankan aplikasi), `mati`, `api` (memanggil endpoint dan menampilkan status), `pm` (bertanya
ke database), dan `J` (header JSON). **Di terminal baru**, ketik ulang dua baris `export REPO` dan
`export A`, lalu `. $A/bantu.sh`.

**Selesai belajar hari ini:** `mati`, lalu `docker compose stop`. Data tetap ada. Lanjutkan dengan
`docker compose up -d --wait`, lalu `nyala`.

**Membersihkan sesudah modul selesai** (menghapus data lab), di folder proyek: `mati`, lalu
`docker compose down -v`. TODO(verify): `down -v` belum dijalankan saat modul disusun.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-password-hashing.md`, `k2-session-dan-cookie.md`, `k3-session-dan-token.md`, `k4-oauth-dan-oidc.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Himpunan mahasiswa punya aplikasi peminjaman alat. Siapa pun yang mengetik nama orang lain bisa meminjam
atas namanya. Pengurus meminta: "Tiap anggota harus login." Banyak anggota memakai password yang sama
dengan email mereka, sehingga kebocoran di aplikasi kecil ini bisa menjalar ke mana-mana.

**Pertanyaan pemantik:** bila Anda lupa password di sebuah situs, apa yang biasanya terjadi: dikirimi
password lama, atau diminta membuat yang baru?

## Gambaran besar

    daftar:  password ──► hash bersalt ──► disimpan di database
    login:   password ──► dicocokkan dengan hash ──► session dibuat ──► cookie ke browser
    sesudah: cookie ──► server mencari session ──► "ini Sari"
    logout:  session dihapus di server

## Catatan mentor
TODO(mentor): cerita nyata tentang kebocoran password atau akun yang tetap aktif.

## Rujukan
- OWASP Password Storage Cheat Sheet dan Session Management Cheat Sheet: https://cheatsheetseries.owasp.org/
- Spring Security, penyimpanan password: https://docs.spring.io/spring-security/reference/
- OAuth 2.0 (RFC 6749), PKCE (RFC 7636), OpenID Connect: https://openid.net/developers/how-connect-works/
