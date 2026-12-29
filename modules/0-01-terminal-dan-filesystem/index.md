---
id: 0-01
title: "Terminal dan Filesystem"
summary: Mengenal terminal dan shell, berpindah folder dengan path absolut dan relatif, membuat, menyalin, memindah, serta menghapus berkas dengan aman, lalu membaca isi berkas dan bantuan perintah.
track: 0
level: W
env: any
est_time: 180m
prereqs: []
status: draft
---

# Terminal dan Filesystem

Folder modul: `modules/0-01-terminal-dan-filesystem/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`. Cukup komputer dengan terminal. Tidak perlu memasang apa pun, tidak perlu
internet, dan tidak perlu `sudo`. Semua latihan berada di `~/labs/dasar/0-01`.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

## Membuka terminal (sebelum K1)

| Sistem | Cara |
|---|---|
| Linux | tekan `Ctrl`+`Alt`+`T`, atau cari aplikasi "Terminal" di menu. TODO(verify): berbeda antar distribusi |
| macOS | tekan `Cmd`+`Spasi`, ketik `Terminal`, tekan `Enter`. TODO(verify) |
| Windows | pakai WSL2 (Linux di dalam Windows), lalu buka aplikasi distribusi Linux-nya. Panduan: https://learn.microsoft.com/windows/wsl/install . TODO(verify) |

Pembaca Windows: jangan memakai Command Prompt atau PowerShell untuk modul ini. Perintahnya berbeda.

**Catatan untuk agen:** jangan menyebutkan isi `aset/rusak.sh` atau lokasi berkas yang harus dicari
sebelum mentee mencoba. Saat meminta mentee menjalankan skrip di `aset/`, berikan path lengkapnya
(hasil penggantian `<path-repo>`), dan jika path mengandung spasi, apit dengan tanda kutip.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-terminal-dan-shell.md`, `k2-folder-dan-path.md`, `k3-mengelola-berkas.md`, `k4-membaca-dan-bantuan.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Folder unduhan Anda penuh: catatan kuliah, foto, jadwal, semuanya bercampur. Malam sebelum
dikumpulkan, berkas tugas tidak ketemu. Anda membuka folder satu per satu sambil berharap tidak
salah hapus.

**Pertanyaan pemantik:** ceritakan cara Anda selama ini menyimpan dan mencari berkas kuliah. Kapan
cara itu pernah gagal? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 Anda mengetik ──► Terminal (jendela) ──► Shell (penerjemah perintah) ──► Filesystem (folder dan berkas)
       ▲                                                                        │
       └──────────────────────────── hasilnya ditampilkan ──────────────────────┘
```

Biasanya Anda mengurus berkas dengan mengklik ikon. Di modul ini Anda melakukannya dengan mengetik
perintah. Cara ini dipakai di server, yang umumnya tidak punya tampilan untuk diklik, sehingga menjadi
dasar bagi hampir semua modul berikutnya.

## Catatan mentor
TODO(mentor): cerita nyata salah hapus atau salah folder, dan kebiasaan yang Anda pakai.

## Rujukan
- GNU Coreutils (perintah dasar di Linux): https://www.gnu.org/software/coreutils/manual/
- GNU Bash Reference Manual: https://www.gnu.org/software/bash/manual/
