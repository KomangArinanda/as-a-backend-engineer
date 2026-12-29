---
id: kerja-tim
title: "Pull Request, Code Review, Clean Code Dasar"
summary: Bekerja bersama di satu repository lewat branch kerja, commit yang bisa dibaca, pull request, code review, penyelesaian merge conflict, serta penamaan dan fungsi kecil.
track: 0
level: W
env: any
est_time: 240m
prereqs: [0-04]
status: draft
---

# Pull Request, Code Review, Clean Code Dasar

Folder modul: `modules/kerja-tim/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`. Cukup terminal dan Git. Tanpa Docker, tanpa akun GitHub, tanpa internet.
Semua latihan berada di `~/labs/dasar/kerja-tim`. Di Windows gunakan WSL2.
TODO(verify): perintah modul ini belum dicoba di macOS dan WSL2.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-branch-dan-commit.md`, `k2-pull-request.md`, `k3-code-review.md`, `k4-merge-conflict.md`, `k5-nama-dan-fungsi-kecil.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** jangan menyebutkan isi `aset/rusak.sh`, `break-it.md`, atau `petunjuk-mentor.md`
sebelum mentee menjawab sendiri. Saat meminta mentee menjalankan skrip di `aset/`, berikan path lengkap
(hasil penggantian `<path-repo>`), diapit tanda kutip bila mengandung spasi. Folder latihan terpisah dari
repo mentoring; jangan menjalankan perintah latihan di dalam repo mentoring.

## Masalah

Kelompok Anda berisi tiga orang dan mengerjakan satu program. Andi mengubah berkas yang sama dengan Anda.
Budi mengirim "versi terbaru" lewat chat tanpa menjelaskan apa yang ia ubah. Malam sebelum demo, program
tidak jalan, dan tidak ada yang tahu perubahan siapa penyebabnya.

**Pertanyaan pemantik:** pernahkah Anda mengerjakan tugas kelompok dalam satu dokumen? Bagaimana kelompok
Anda memastikan bagian yang ditulis orang lain sudah benar? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 main ──► branch kerja ──► commit ──► push ──► pull request ──► review ──► merge ke main
                                                     ▲             │
                                                     └─ perbaikan ─┘
```

Perubahan dibuat di jalur terpisah (**branch**), dicatat dalam **commit** yang jelas, lalu diajukan lewat
**pull request** agar orang lain membacanya (**code review**) sebelum digabungkan. Bila dua orang mengubah
baris yang sama, Git meminta manusia memutuskan (**merge conflict**). Kode yang namanya jelas dan
fungsinya kecil membuat semua langkah itu lebih mudah.

## Catatan mentor
TODO(mentor): contoh ulasan yang pernah menyelamatkan Anda, dan aturan review di tim Anda.

## Rujukan
- Buku Pro Git (gratis): https://git-scm.com/book
- GitHub Docs, pull request: https://docs.github.com/pull-requests
- Google Engineering Practices, code review: https://google.github.io/eng-practices/review/
