---
id: 0-02
title: "Java Pertama: Compile dan Run HelloWorld"
summary: Mengenal source code, compiler, bytecode, JVM, dan JDK, lalu meng-compile dan menjalankan satu berkas Java di terminal, membaca pesan error compile, dan memberi argumen pada program.
track: 0
level: W
env: any
est_time: 180m
prereqs: [0-01]
status: draft
---

# Java Pertama: Compile dan Run HelloWorld

Folder modul: `modules/0-02-java-pertama/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`. Komputer dengan terminal dan JDK (dipasang sebelum K1). Tidak perlu Maven,
IDE, atau server. Semua latihan berada di `~/labs/dasar/0-02`.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

## Memasang JDK (sebelum hands-on K1)

JDK (Java Development Kit) adalah paket alat untuk membuat dan menjalankan program Java. Periksa dulu:
```
javac -version
java -version
```
Bila keduanya menampilkan nomor versi yang sesuai dengan tabel "Versi referensi" di `README.MD`, lewati
bagian ini. Bila tidak, pasang JDK. Ganti `<versi>` dengan angka di tabel itu.

| Sistem | Cara |
|---|---|
| Linux (Ubuntu, Debian) dan WSL2 | `sudo apt update`, lalu `sudo apt install openjdk-<versi>-jdk`. TODO(verify): pemasangan tidak dijalankan |
| macOS dengan Homebrew | `brew install openjdk@<versi>`, lalu ikuti petunjuk "Caveats" yang ditampilkan agar `javac` dikenali. TODO(verify) |
| macOS tanpa Homebrew | unduh pemasang JDK dari https://adoptium.net . TODO(verify) |

`sudo` menjalankan perintah sebagai pengelola komputer, sehingga meminta kata sandi. Saat diketik, kata
sandi tidak terlihat di layar. Ketik saja, lalu tekan `Enter`. Jangan memberikan kata sandi ke agen.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-source-sampai-jvm.md`, `k2-anatomi-compile-run.md`, `k3-membaca-error.md`, `k4-argumen-program.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** jangan menyebutkan isi `aset/rusak.sh` sebelum mentee mendiagnosis. Saat meminta
mentee menjalankan berkas di `aset/`, berikan path lengkapnya (hasil penggantian `<path-repo>`), dan bila
path mengandung spasi, apit dengan tanda kutip.

## Masalah

Panitia acara kampus meminta Anda menampilkan kalimat sapaan di layar untuk tiap peserta. Anda bisa
mengetiknya satu per satu, tetapi pesertanya banyak. Akan lebih ringan bila komputer diberi daftar
langkah sekali, lalu mengerjakannya kapan saja diminta. Persoalannya: komputer tidak memahami kalimat
bahasa Indonesia, dan juga tidak langsung memahami tulisan yang nyaman dibaca manusia.

**Pertanyaan pemantik:** pernahkah Anda menyampaikan petunjuk kepada orang yang tidak memahami bahasa
Anda? Apa yang Anda lakukan? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 HelloWorld.java ──► javac (penerjemah) ──► HelloWorld.class ──► java (menjalankan) ──► tulisan di layar
  ditulis Anda                              dibuat otomatis
```

Anda akan menulis dan menjalankan program Java sungguhan hanya dengan terminal. Tombol "Run" di aplikasi
editor mengerjakan langkah serupa, hanya tersembunyi. Java dipakai di banyak modul berikutnya, dan pesan
error yang Anda pelajari membacanya di sini akan sering muncul lagi.

## Catatan mentor
TODO(mentor): cerita saat pertama kali program Anda menolak dijalankan.

## Rujukan
- Panduan belajar Java resmi: https://dev.java/learn/
- Dokumentasi `javac` dan `java`: https://docs.oracle.com/en/java/javase/
