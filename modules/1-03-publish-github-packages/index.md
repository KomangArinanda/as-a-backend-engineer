---
id: 1-03
title: Publish Library ke GitHub Packages
summary: Menerbitkan library ke repository remote (GitHub Packages) lewat deploy, mengelola kredensial di settings.xml, lalu memakainya dari project lain seperti library orang lain.
track: 1
level: W
env: any
est_time: 120m
prereqs: [1-02]
status: draft
---

# Publish Library ke GitHub Packages

Folder modul: `modules/1-03-publish-github-packages/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`, butuh koneksi internet. Latihan konsep dan break-it memakai server
repository tiruan di komputer sendiri (`aset/`); tugas mandiri butuh **akun GitHub**.
Modul ini memakai `greeting-lib` dari 1-02. Kerjakan 1-02 dulu.

## Peta berkas

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-repository-remote-dan-deploy.md`, `k2-kredensial-dan-memakai-paket.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` (skrip sabotase di `aset/`) |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Aturan keselamatan modul ini (mentor wajib tegakkan)
- **Token adalah secret.** Jangan dicetak di layar, jangan ditempel di chat, jangan masuk `pom.xml`
  atau Git. Token hanya hidup di environment variable dan `settings.xml` yang izinnya 600.
- **Publish itu keluar dari komputermu.** Lakukan hanya ke repository GitHub milikmu sendiri,
  dan pakai repository **privat** untuk latihan. Paket yang sudah terbit tidak dihapus dengan sembarang.
- Jalankan skill `preflight` (kategori "mengirim data keluar") sebelum `deploy` pertama.

## Masalah

`greeting-lib` hanya ada di `~/.m2` laptopmu. Rekan satu tim tidak bisa memakainya, dan build
di mesin CI juga gagal. Kamu butuh tempat bersama untuk library, yang aman dan bisa diakses
siapa pun yang berhak.

**Pertanyaan pemantik:** di mana library internal tim disimpan, dan bagaimana Maven tahu ke
mana harus mengirim dan dari mana mengambil?

## Gambaran besar

```
 greeting-lib ── deploy ──► GitHub Packages ◄── dependency ── project lain
 (pom: distributionManagement)  (repository remote)   (pom: <repositories>)
        └── kredensial dari ~/.m2/settings.xml (id repository harus sama) ──┘
```

Library lokal berpindah ke **repository remote**. Maven butuh tiga hal: tujuan kirim, tempat
mengambil, dan kredensial yang menghubungkan keduanya lewat `id` yang sama.
Di perusahaan, tempat ini biasanya repository manager (Nexus, Artifactory). Konsepnya sama
dengan yang kamu pelajari di sini, hanya URL dan produknya yang berbeda.

## Catatan mentor
TODO(mentor): cerita nyata tentang token bocor di repo atau library internal yang tak bisa diunduh CI.

## Rujukan
- GitHub Docs: Working with the Apache Maven registry.
  https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-apache-maven-registry
- Maven: Settings Reference (servers, interpolasi `${env.*}`). TODO(verify): URL
