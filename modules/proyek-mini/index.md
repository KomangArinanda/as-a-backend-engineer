---
id: proyek-mini
title: "Proyek Mini: Satu Aplikasi CRUD Utuh"
summary: Menggabungkan bekal SQL dan Spring Boot menjadi satu aplikasi peminjaman buku yang utuh, dari kebutuhan, tabel, endpoint, layer, validasi, dan migrasi sampai dokumentasi.
track: 4
level: W
env: any
est_time: 600m
prereqs: [sql-dasar, 4-03, 4-05, 4-06, 4-07]
status: draft
---

# Proyek Mini: Satu Aplikasi CRUD Utuh

Folder modul: `modules/proyek-mini/`. Setiap berkas maksimal 200 baris. Versi Java, Spring Boot, dan
PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**CRUD** singkatan dari Create, Read, Update, Delete: membuat, membaca, mengubah, dan menghapus data.
Di modul ini Anda menyelesaikan satu aplikasi peminjaman buku yang memakai keempatnya. Kerangkanya sudah
jalan; Anda mengisi bagian kecil, satu tahap demi satu tahap, dan tiap tahap punya pemeriksa otomatis.

**Lingkungan:** `env: any`. Anda memerlukan JDK, Docker dengan Compose, `curl`, `unzip`, `bash`, dan RAM
kosong kurang lebih 1 GB. Windows memakai WSL2. Aplikasi memakai port `8630`, database `5630`, keduanya
hanya di `127.0.0.1`. Project Compose: `idp-lab-proyek-mini`. Unduhan pertama memerlukan internet.

**Catatan untuk agen (mentor):**
- Sapa mentee dengan "Anda". Blok kode ditulis menjorok; sajikan tanpa indentasi saat mentee menyalin.
- **Jangan membuka atau membacakan** `aset/rusak.sh`, `break-it.md`, dan `review.md` kepada mentee.
- Satu tahap per pesan. Jalankan `uji.sh` tahap itu bersama mentee sebelum pindah.

## Persiapan (sekali)

`<repo>` adalah folder repo mentoring. Isi versi dari tabel README (`PG_TAG` cukup versi mayor).

    export REPO=<repo>
    export A=$REPO/modules/proyek-mini/aset
    export BOOT_VERSION=<isi dari README>
    export JAVA_VERSION=<isi dari README>
    export PG_TAG=<versi mayor dari README>
    bash $A/siapkan.sh
    . $A/bantu.sh
    nyala
    bash $A/uji.sh 0

**Hasil diharapkan:** `lab siap di ...`, lalu `aplikasi siap`, lalu `TAHAP 0 LULUS`. Build pertama bisa
beberapa menit. Bila `siapkan.sh` dijalankan lagi, proyek lama **dipindah** ke folder
`proyek-mini.lama.<waktu>`, tidak dihapus. Database lab **tidak** ikut diulang, sehingga proyek baru akan
ditolak oleh riwayat migrasi lama. Untuk mulai dari nol (seluruh data lab hilang), jalankan sebelum `nyala`:
`pm -c 'DROP SCHEMA public CASCADE' -c 'CREATE SCHEMA public'`.

`bantu.sh` memindahkan Anda ke `~/labs/spring/proyek-mini` dan menyediakan `nyala` (membangun ulang lalu
menjalankan aplikasi), `mati`, `api` (memanggil endpoint dan menampilkan status), `pm` (bertanya ke
database), dan `J` (header JSON). **Di terminal baru**, ketik ulang dua baris `export REPO` dan `export A`,
lalu `. $A/bantu.sh`.

**Selesai belajar hari ini:** `mati`, lalu `docker compose stop`. Data tetap ada. Lanjutkan dengan
`docker compose up -d --wait`, lalu `nyala`.

**Membersihkan sesudah modul selesai** (menghapus data lab), di folder proyek: `mati`, lalu
`docker compose down -v`. TODO(verify): `down -v` belum dijalankan saat modul disusun.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-dari-kebutuhan-ke-tabel.md`, `k2-merancang-endpoint.md`, `k3-layer.md`, `k4-validasi-dan-error.md`, `k5-migrasi.md`, `k6-selesai-dan-dokumentasi.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Perpustakaan himpunan mahasiswa mencatat peminjaman di spreadsheet. Ada buku yang tercatat tersedia
padahal raknya kosong, ada nama peminjam yang tertimpa, dan tidak ada yang tahu apakah buku sudah kembali.
Pengurus meminta satu aplikasi kecil: daftar buku beserta stoknya, pencatatan pinjam dan kembali, dan
riwayat yang tidak hilang.

**Pertanyaan pemantik:** bila Anda menjadi petugasnya, informasi apa yang ingin Anda lihat saat seorang
teman datang meminjam buku?

## Gambaran besar

    kebutuhan ─► tabel ─► endpoint ─► layer ─► validasi ─► migrasi ─► dokumentasi

    klien ──HTTP──► controller ──► service ──► repository ──► PostgreSQL
                    (menerima)     (aturan)    (menyimpan)

## Catatan mentor
TODO(mentor): cerita proyek pertama yang "hampir selesai" tetapi tidak bisa dijalankan orang lain.

## Rujukan
- Dokumentasi Spring Boot: https://docs.spring.io/spring-boot/
- Dokumentasi Flyway: https://documentation.red-gate.com/flyway
