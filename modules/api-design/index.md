---
id: api-design
title: "API Design: Pagination, Versioning, OpenAPI"
summary: Membentuk response yang konsisten, memotong daftar dengan offset dan cursor, membatasi filter dan sort, mengubah kontrak tanpa merusak client, dan menerbitkan dokumentasi OpenAPI.
track: 4
level: W
env: any
est_time: 240m
prereqs: [4-06, 4-07, 8-01]
status: draft
---

# API Design: Pagination, Versioning, OpenAPI

Folder modul: `modules/api-design/`. Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi
referensi" di `README.MD`.

**API** adalah daftar permintaan yang boleh dikirim program lain kepada aplikasi Anda, beserta bentuk
jawabannya. Di modul ini Anda memakai aplikasi papan pengumuman yang sudah jalan, lalu memperbaikinya
sedikit demi sedikit. Tiap tahap punya pemeriksa otomatis.

**Lingkungan:** `env: any`. Perlu JDK, Docker dengan Compose, `curl`, `unzip`, `bash`, `python3`, dan RAM
kosong kurang lebih 1 GB. Windows memakai WSL2. Aplikasi memakai port `8640`, database `5640`, keduanya di
`127.0.0.1`. Project Compose: `idp-lab-api-design`.

**Catatan untuk agen (mentor):**
- Sapa mentee dengan "Anda". Blok kode ditulis menjorok; sajikan tanpa indentasi saat mentee menyalin.
- **Jangan membuka atau membacakan** `aset/rusak.sh`, `aset/ekspor.py`, `break-it.md`, dan `review.md`.
- Satu tahap per pesan. Jalankan `uji.sh` tahap itu bersama mentee sebelum pindah.

## Persiapan (sekali)

`<repo>` adalah folder repo mentoring. Isi versi dari tabel README (`PG_TAG` cukup versi mayor).

    export REPO=<repo>
    export A=$REPO/modules/api-design/aset
    export BOOT_VERSION=<isi dari README>
    export JAVA_VERSION=<isi dari README>
    export PG_TAG=<versi mayor dari README>
    bash $A/siapkan.sh
    . $A/bantu.sh
    nyala
    bash $A/uji.sh 0

**Hasil diharapkan:** `lab siap di ...`, `aplikasi siap`, `TAHAP 0 LULUS`. Build pertama bisa beberapa menit.
Bila `siapkan.sh` dijalankan lagi, proyek lama dipindah ke folder `api-design.lama.<waktu>`; database tidak
diulang.

`bantu.sh` memindahkan Anda ke `~/labs/spring/api-design` dan menyediakan `nyala` (bangun ulang lalu
jalankan), `mati`, `api` (panggil endpoint, tampilkan status), `pm` (bertanya ke database), dan `J` (header
JSON). Di terminal baru, ketik ulang dua baris `export REPO` dan `export A`, lalu `. $A/bantu.sh`.

**Selesai belajar hari ini:** `mati`, lalu `docker compose stop`. Lanjutkan dengan
`docker compose up -d --wait`, lalu `nyala`.

**Membersihkan sesudah modul selesai** (data lab hilang), di folder proyek: `mati`, lalu
`docker compose down -v`. TODO(verify): perintah ini belum dijalankan saat modul disusun.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-bentuk-request-response.md`, `k2-pagination.md`, `k3-filter-dan-sort.md`, `k4-versioning.md`, `k5-openapi.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Himpunan mahasiswa punya aplikasi papan pengumuman. Ketika pengumuman masih belasan, semuanya terasa
baik. Sesudah ratusan, halaman di ponsel lama terbuka, teman yang membuat aplikasi ponsel bingung karena
bentuk jawaban tidak dijelaskan di mana pun, dan setiap perubahan kecil di server membuat seseorang
mengeluh.

**Pertanyaan pemantik:** bila Anda membuka daftar pengumuman di ponsel, berapa yang ingin Anda lihat
sekaligus, dan bagaimana Anda melihat sisanya?

## Gambaran besar

    client ──► GET /api/pengumuman?page=0&size=10&kategori=BEASISWA&urut=terbaru
           ◄── {"data": [...], "page": 0, "size": 10, "totalData": 30, "totalHalaman": 3}

    bentuk konsisten ─► pagination ─► filter dan sort ─► versioning ─► OpenAPI

## Catatan mentor
TODO(mentor): cerita perubahan API yang pernah membuat client lain rusak.

## Rujukan
- Dokumentasi OpenAPI: https://spec.openapis.org/oas/latest.html
- Dokumentasi springdoc: https://springdoc.org/
- Problem Details (RFC 9457): https://www.rfc-editor.org/rfc/rfc9457
