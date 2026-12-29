# Brief umum penulis modul Track 3 (database)

Kamu menulis SATU modul di repo `<REPO>`
sebagai **maintainer-mode** (bukan persona mentor). Abaikan aturan "mentor tidak boleh
membaca maintainer/". Kamu BOLEH dan HARUS membaca berkas maintainer.

## Baca dulu, berurutan
1. `maintainer/AGENTS.md`, `maintainer/authoring.md`, `maintainer/roadmap-track-3-6.md`
2. `maintainer/skills/new-module/SKILL.md`, `maintainer/skills/build-lesson/SKILL.md` dan `guide.md`,
   `maintainer/templates/module/` (semua berkas)
3. `protocol/voice.md` (suara: saya/kamu, kalimat pendek, aktif)
4. Contoh format yang sudah jadi dan lolos lint: SEMUA berkas di `modules/2-05-design-pattern-di-backend/`
   (index, k1..k7, lab, break-it, review, debrief; lihat satu `pages/*.html`).
5. `README.MD` bagian "Versi referensi".
6. Sumber materi: `/Users/komangarinanda/Downloads/IDP 2027 - Week 3.pptx.txt` (baca slide dan lab yang
   relevan untuk modulmu). Slide itu mengandung kesalahan; koreksinya ada di roadmap bagian "Koreksi".
   Jangan menyalin angka atau klaim tanpa memverifikasinya sendiri.
7. Modul Track 3 yang sudah ada di `modules/3-*` (jika ada): baca `index.md` dan `lab.md`-nya supaya
   konsisten dengan folder kerja, compose, skema, dan data seed.

## Pembaca materi
Mahasiswa Computer Science semester 2, baru lulus SMA. Baca `protocol/audience.md` dan
`protocol/explain.md`, dan terapkan pada `k*.md`, halaman HTML, dan bagian "Masalah".

## Konvensi bersama Track 3
- Folder kerja mentee: `~/labs/db`. Berkas Compose bernama `compose.yaml`, layanan `db`, database `idplab`,
  user `idp`, password dari `.env` (`POSTGRES_PASSWORD`), data di named volume `dbdata`.
- Tag image PostgreSQL TIDAK ditulis di modul (aturan: versi hanya di README). Compose memakai
  `image: postgres:${PG_TAG}` dan `.env` berisi `PG_TAG=` yang mentee isi dari tabel "Versi referensi" README.
  Port host: `127.0.0.1:${DB_PORT:-55432}:5432`.
- Modul 3-01 membuat tabel `transactions` (id BIGSERIAL, trx_code, user_id, merchant_id, payment_method,
  amount NUMERIC(15,2), status, created_at TIMESTAMPTZ) berisi 2.000.000 baris deterministik
  (`setseed`), dipakai ulang oleh modul 3-03 sampai 3-07. Jangan membuat ulang seed di modul lain;
  rujuk 3-01 dan prasyarat di frontmatter.
- `env: any` (butuh Docker Compose di laptop atau VPS). Tulis prasyarat Docker di index.md.
- Perintah wajib portabel (macOS dan Linux). Windows diarahkan ke WSL2.

## Aturan penulisan (lint akan memeriksa)
- Bahasa Indonesia, istilah teknis Inggris. Satu berkas `.md` maksimal 200 baris.
- Tiap `k*.md` punya label tebal: **Inti:**, **Mekanisme:**, **Analogi:**, **Salah kaprah umum:**,
  **Pertanyaan varian:**, **Kriteria tuntas:**, **Prediksi**, **Perintah:**, **Hasil diharapkan:**
  (ikuti persis susunan k*.md di modul 2-05).
- Jangan menulis versi tool apa pun di `.md` (pola `java|postgres|docker|spring boot` diikuti angka akan gagal lint).
  Angka versi hanya di README.
- Fakta yang tidak kamu verifikasi dengan menjalankannya: beri `TODO(verify)`. Catatan mentor: sisakan
  `TODO(mentor)`. Angka hasil EXPLAIN/waktu: jangan hardcode dari slide; ukur sendiri, tulis "kurang lebih"
  dan sebut bahwa angka mentee bisa berbeda. Hasil yang deterministik (jumlah baris, hitungan) boleh persis.
- Tiap modul: index.md (frontmatter id, title, summary tanpa karakter `|`, track: 3, level, env, est_time
  maksimal sekitar 300m, prereqs, status: draft), lab.md, break-it.md (minimal 1 skenario, bisa direproduksi),
  review.md (perintah hanya membaca), debrief.md (ada "Pertanyaan transfer" dan "Kriteria tuntas"),
  `pages/<k>.html` untuk tiap konsep dibuat dengan `maintainer/skills/build-lesson/build-page.py new`
  (tulis fragmen di scratchpad, bukan di repo).
- Konsep [W] lengkap. [S]/[B] ditandai di judul.

## VERIFIKASI WAJIB (inti pekerjaanmu)
Semua perintah di `k*.md`, `lab.md`, `break-it.md`, `review.md` HARUS kamu jalankan sungguhan dan keluarannya
cocok dengan "Hasil diharapkan". Tulis juga solusi acuan lab (di luar repo) dan jalankan perintah `review.md`
terhadapnya. Reproduksi tiap skenario Break-it dan pemulihannya.

### Keselamatan Docker
- Di mesin ini ADA container milik pengguna: `postgres`, `redis`, `brain-pgvector`. JANGAN menyentuhnya
  (jangan stop, rm, exec, atau pakai port 5432/5433/6379).
- Pakai project name `idp-lab-<id modul>` (`docker compose -p ...`), `DB_PORT` unik (56432 ke atas), dan nama
  volume yang mengikuti project. Jalankan labmu di direktori scratch yang diberikan, BUKAN di dalam repo.
- Di akhir: `docker compose -p idp-lab-<id> down -v` dan pastikan tidak ada container/volume `idp-lab-*` tersisa.
- Pilih tag image dari container `postgres` lokal pengguna sebagai petunjuk versi (README mengatakan 18).
  Gunakan tag mayor `18` untuk `PG_TAG`.

## Larangan
- JANGAN menjalankan `git add`, `git commit`, `git stage`, atau perintah lain yang mengubah index git.
- JANGAN mengubah berkas di luar `modules/<id-modulmu>/` kecuali `modules/index.md`
  (diperbarui oleh `maintainer/skills/lint-module/make-catalog.sh`).
- Jangan menulis versi tool, jangan menyalin angka dari slide tanpa verifikasi.

## Selesai = ini semua terpenuhi
1. `bash maintainer/skills/lint-module/lint.sh modules/<id-modulmu>` tanpa FAIL (WARN TODO boleh).
2. `bash maintainer/skills/lint-module/check-lines.sh` ok. `make-catalog.sh` sudah dijalankan.
3. Semua verifikasi di atas selesai dan Docker dibersihkan.

## Laporan akhir (maks 20 baris)
Daftar berkas, hasil lint, apa yang kamu verifikasi dengan menjalankan, jumlah TODO(verify)/TODO(mentor)
dan isinya, penyimpangan dari draf slide beserta alasannya, dan hal yang masih meragukan.
