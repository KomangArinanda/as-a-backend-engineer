---
id: 0-06
title: "Linux dan SSH Dasar"
summary: Mengenal sistem operasi dan Linux, process dan cara menghentikannya, permission berkas, package manager, environment variable, serta SSH dan pasangan key, seluruhnya dilatih di folder lab tanpa mengubah pengaturan server.
track: 0
level: W
env: any
est_time: 210m
prereqs: [0-05]
status: draft
---

# Linux dan SSH Dasar

Folder modul: `modules/0-06-linux-dan-ssh/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`. Komputer Linux, VPS, macOS, atau Windows lewat WSL2. Tidak perlu `sudo`,
Maven, atau Docker. Latihan berada di `~/labs/dasar/0-06`. Keluaran contoh diambil dari Linux (Ubuntu);
di macOS tampilannya bisa sedikit berbeda (TODO(verify): tidak ada perintah yang dijalankan di macOS
atau WSL2 saat modul ditulis).

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

**Batas keselamatan:** jangan mengubah pengaturan server SSH, firewall, atau user di komputer mana pun.
Jangan memakai `kill` pada process yang bukan Anda nyalakan sendiri. Key latihan dibuat di folder lab,
bukan di `~/.ssh`.

## Persiapan (sekali saja, sebelum K1)

```
mkdir -p ~/labs/dasar/0-06/coba
cd ~/labs/dasar/0-06/coba
```

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-sistem-operasi-dan-linux.md`, `k2-process.md`, `k3-permission.md`, `k4-package-manager.md`, `k5-environment-variable.md`, `k6-ssh-dan-key.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** satu konsep satu putaran. Jangan menyebutkan isi `aset/rusak.sh` sebelum mentee
mendiagnosis. Berikan path lengkapnya, dan apit dengan tanda kutip bila mengandung spasi.

## Masalah

Kelompok Anda membuat program pengingat jadwal. Di laptop Anda program itu jalan. Teman memindahkannya
ke komputer kampus yang menyala terus, lalu muncul tiga keluhan: "tidak mau dijalankan", "masih jalan
padahal sudah saya tutup", dan "kata programnya alamatnya belum diisi". Komputer itu tidak punya layar.
Semua harus diurus lewat terminal dari jauh.

**Pertanyaan pemantik:** bila Anda meminjamkan kunci kamar kos kepada teman, apa yang Anda pikirkan
sebelum memberikannya? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 laptop Anda ──── sambungan aman (SSH, dibuktikan dengan key) ────► komputer Linux
                                                                     │
          sistem operasi mengatur: program yang berjalan (process), siapa boleh apa
          (permission), pemasangan program (package manager), nilai pengaturan
          (environment variable)
```

Server umumnya memakai Linux dan diurus lewat terminal. Modul ini mengenalkan hal yang paling sering
Anda perlukan di sana. Semuanya dapat dilatih di komputer Anda sendiri, tanpa server kedua.

## Catatan mentor
TODO(mentor): cerita pertama kali masuk ke server, dan kebiasaan Anda menjaga key.

## Rujukan
- Ubuntu Server, pengelolaan paket: https://ubuntu.com/server/docs/package-management
- GNU Bash Reference Manual: https://www.gnu.org/software/bash/manual/
- Manual OpenSSH: https://www.openssh.com/manual.html
