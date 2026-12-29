---
id: 0-04
title: "Git dan GitHub Dasar"
summary: Menyimpan riwayat pekerjaan dengan Git, memahami working tree, staging, dan commit, membaca log dan diff, mengabaikan berkas, bekerja dengan branch, serta push dan pull ke remote.
track: 0
level: W
env: any
est_time: 210m
prereqs: [0-01]
status: draft
---

# Git dan GitHub Dasar

Folder modul: `modules/0-04-git-dasar/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`. Cukup komputer dengan terminal dan Git. Internet hanya perlu untuk memasang Git
dan untuk latihan GitHub yang opsional. Semua latihan berada di `~/labs/dasar/0-04`.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

## Menyiapkan Git (sebelum K1)

Ketik `git --version`. Bila muncul nomor versi, Git sudah ada. Bila belum:

| Sistem | Cara |
|---|---|
| Linux (Ubuntu, Debian, WSL2) | `sudo apt update` lalu `sudo apt install git` |
| macOS | `xcode-select --install`, lalu ikuti jendela yang muncul. TODO(verify) |

`sudo` menjalankan perintah dengan hak administrator; di sini hanya dipakai untuk memasang paket.
Git menulis pesannya dalam bahasa Inggris. Bila komputer Anda diatur ke bahasa lain, pesannya dapat
diterjemahkan.

Bila `git log` atau `git diff` memenuhi layar dan terminal tidak bisa diketik, tekan `q` untuk keluar.
Selalu pakai `git commit -m "pesan"`. Tanpa `-m`, Git membuka editor teks; bila telanjur terbuka dan
editornya `vim`, tekan `Esc`, ketik `:q!`, lalu `Enter`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-repository-dan-commit.md`, `k2-riwayat-dan-gitignore.md`, `k3-branch.md`, `k4-remote-push-pull.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** jangan menyebutkan isi `aset/rusak.sh` sebelum mentee mendiagnosis. Saat meminta
mentee menjalankan skrip di `aset/`, berikan path lengkapnya (hasil penggantian `<path-repo>`), dan jika
path mengandung spasi, apit dengan tanda kutip. Folder latihan modul ini terpisah dari repo mentoring;
jangan menjalankan perintah latihan di dalam repo mentoring.

Program kasir pada tugas mandiri disediakan oleh `aset/siapkan.sh`, sehingga modul 0-03 tidak diperlukan.

## Masalah

Tugas kuliah Anda berisi berkas `laporan.txt`, `laporan-revisi.txt`, `laporan-final.txt`, lalu
`laporan-final-beneran.txt`. Semalam sebelum dikumpulkan, dosen meminta satu paragraf yang minggu lalu
Anda hapus. Anda tidak tahu berkas mana yang masih memuatnya, dan teman sekelompok mengirim versi lain
lewat chat.

**Pertanyaan pemantik:** ceritakan cara Anda selama ini menyimpan versi lama sebuah tugas. Kapan cara itu
pernah membuat bingung? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 folder kerja ──add──► ruang siap simpan ──commit──► riwayat (di komputer Anda)
                                                        │     ▲
                                                   push │     │ pull
                                                        ▼     │
                                                    salinan bersama (misalnya di GitHub)
```

Anda akan memakai **Git**, program yang mencatat riwayat isi sebuah folder. Anda memilih kapan sebuah
keadaan dicatat, sehingga bisa melihat apa yang berubah, mencoba sesuatu tanpa merusak yang sudah jalan,
dan menyalin riwayat itu ke tempat lain. **GitHub** adalah layanan di internet untuk menaruh salinannya.
Git dapat dipakai tanpa GitHub.

## Catatan mentor
TODO(mentor): cerita nyata pekerjaan hilang atau rahasia bocor, dan kebiasaan commit yang Anda pakai.

## Rujukan
- Dokumentasi Git: https://git-scm.com/doc
- Buku Pro Git (gratis): https://git-scm.com/book
- Dokumentasi GitHub: https://docs.github.com
