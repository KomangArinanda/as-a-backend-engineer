---
id: 0-99
title: "Checkpoint Track 0: Dari Folder Kosong ke Program yang Jalan"
summary: Penilaian terpadu Track 0, satu proyek kecil kiriman teman yang belum bisa jalan, didiagnosis dengan bukti lalu diperbaiki, di-commit, di-push, dan dijelaskan dalam laporan.
track: 0
level: W
env: any
est_time: 180m
prereqs: [0-01, 0-02, 0-03, 0-04, 0-05, 0-06]
status: draft
---

# Checkpoint Track 0: Dari Folder Kosong ke Program yang Jalan

Folder modul: `modules/0-99-checkpoint/`. Setiap berkas maksimal 200 baris.

**Ini bukan modul konsep baru.** Ini gerbang akhir Track 0: Anda bekerja sendiri tanpa dituntun langkah
demi langkah. Semua yang dibutuhkan sudah diajarkan di modul 0-01 sampai 0-06. Satu-satunya berkas konsep
membahas cara kerja saat menghadapi masalah.

**Lingkungan:** `env: any`. Linux, VPS, macOS, atau Windows lewat WSL2, dengan terminal, Git, JDK (versi
di tabel "Versi referensi" `README.MD`), dan `curl`. Tidak perlu `sudo`, Maven, atau Docker. Latihan
berada di `~/labs/dasar/0-99` dan memakai port `58995`. Keluaran contoh berasal dari Linux (Ubuntu).
TODO(verify): tidak dijalankan di macOS atau WSL2.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-cara-mendiagnosis.md` |
| 4 Tugas mandiri | `lab.md`. Petunjuk berjenjang dan kunci ada di `petunjuk-mentor.md` (hanya mentor) |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen (mentor):**
- Jangan membuka, membacakan, atau menyuruh mentee membuka isi `aset/`: di sana ada jawabannya.
- Saat meminta mentee menjalankan skrip di `aset/`, berikan path lengkapnya (hasil penggantian
  `<path-repo>`), dan apit dengan tanda kutip bila mengandung spasi.
- Lulus bila mentee selesai dengan **petunjuk level 1 dan 2 saja** (`protocol/gates.md`). Catat tiap
  petunjuk di `progress.md`. Diam beberapa menit adalah bagian dari ujian.

## Masalah

Rizki, teman satu kelompok, membuat papan pengumuman kelas: sebuah program kecil yang menampilkan
daftar pengumuman di komputer. Ia mengirimkannya lewat Git, lalu tidak bisa dihubungi karena ujian.
Pesannya hanya: "Di laptopku jalan. Tolong nyalakan." Anda mulai dari folder kosong.

**Pertanyaan pemantik:** saat sesuatu yang "jalan di tempat orang lain" tidak jalan di tempat Anda, apa
yang pertama Anda lakukan? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 folder kosong ──► ambil kiriman ──► jalankan ──► amati ──► perbaiki satu hal ──┐
                                        ▲                                       │
                                        └───────────── ulangi ◄─────────────────┘
                                                          │ semua aturan terpenuhi
                                                          ▼
                                             commit, push, dan laporan
```

Keberhasilan diukur dari dua hal: orang lain yang mengambil salinan baru dapat langsung menjalankannya,
dan Anda dapat menjelaskan apa yang salah, dari mana Anda tahu, serta mengapa perbaikan Anda benar.

## Catatan mentor
TODO(mentor): cerita saat menerima program yang "jalan di laptop saya", dan cara Anda menelusurinya.

## Rujukan
- Rujukan di modul 0-01 sampai 0-06 berlaku.
