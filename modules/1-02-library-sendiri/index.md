---
id: 1-02
title: Membuat dan Memakai Library Sendiri
summary: Membuat library Java kecil sebagai project Maven, memasangnya ke repository lokal dengan install, lalu memakainya dari project lain dan mengelola versinya.
track: 1
level: W
env: any
est_time: 120m
prereqs: [1-01]
status: draft
---

# Membuat dan Memakai Library Sendiri

Folder modul: `modules/1-02-library-sendiri/`. Setiap berkas maksimal 200 baris.
Versi Java mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Bisa di laptop (macOS, Linux, Windows lewat WSL2) atau VPS.
Modul ini memakai `catalog-service` dari modul 1-01. Kerjakan 1-01 dulu.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-library-adalah-project.md`, `k2-install-dan-repository-lokal.md`, `k3-snapshot-dan-release.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` (skrip sabotase di `aset/`) |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Kamu menulis satu fungsi kecil yang berguna, misalnya untuk menyusun kalimat sapaan.
Dua project memerlukannya, jadi kamu menyalin file itu ke keduanya. Seminggu kemudian
kamu menemukan bug dan memperbaikinya di satu project. Project yang satunya lupa
diperbaiki, dan tidak ada yang sadar sampai muncul keluhan.

**Pertanyaan pemantik:** bagaimana caranya berbagi kode antar project tanpa copy-paste,
dan bagaimana semua pemakainya tahu versi mana yang mereka pakai?

## Gambaran besar

```
 greeting-lib                     ~/.m2/repository                catalog-service
 (project library)   install      (gudang lokal)      dependency  (project pemakai)
 src + pom.xml  ───────────────►  id/lab/greeting-lib/  ◄───────  <dependency> GAV </dependency>
                                  1.0.0-SNAPSHOT/*.jar
```

Kamu membuat **library** (kode yang dipakai project lain), memasangnya ke repository lokal
dengan `install`, lalu memakainya di `catalog-service` lewat GAV, persis seperti library
orang lain. Intinya: library buatan sendiri diperlakukan Maven sama seperti library dari
Maven Central. Bedanya hanya di mana ia disimpan. Di modul berikutnya (1-03), kamu
menaruhnya di repository yang bisa diakses orang lain.

## Catatan mentor
TODO(mentor): cerita nyata tentang library internal yang dicopy-paste di banyak project,
atau insiden "di laptop saya jalan" karena library hanya ada di cache lokal.

## Rujukan
- Maven: Introduction to the Build Lifecycle, Guide to Installing 3rd party JARs. TODO(verify): URL
- Maven: POM Reference (packaging, coordinates). TODO(verify): URL
