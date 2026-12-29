---
id: 10-99
title: "Capstone: Real System Design"
summary: Proyek akhir, merancang satu sistem nyata dari kebutuhan sampai ADR, lalu membangun satu irisannya dan mengujinya dengan beban kecil.
track: 10
level: W
env: any
est_time: 300m
prereqs: [10-02, 10-03, 10-04, 8-99, 9-05, 9-06, 9-07]
status: draft
---

# Capstone: Real System Design

Folder modul: `modules/10-99-capstone/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Ini proyek akhir (fase 5 di `timeline.md`), bukan modul konsep baru.** **Capstone** artinya tugas penutup yang
memakai gabungan bekal sebelumnya. Anda menerima permintaan sistem pengisian KRS, merancangnya, membangun satu
irisan, lalu mengujinya. **Irisan** adalah satu fitur kecil yang utuh dari ujung ke ujung: dari request masuk
sampai data tersimpan. Satu-satunya berkas konsep, `k1-cara-merancang.md`, membahas cara kerja merancang.

**Lingkungan:** `env: any`. Anda memerlukan JDK, Docker dengan Compose, `curl`, `unzip`, dan `bash`.
Windows: gunakan WSL2. Sediakan kurang lebih 1 GB RAM kosong. Aplikasi memakai port `59090`, database `57019`,
keduanya hanya di `127.0.0.1`. Project Compose: `idp-lab-10-99`. Data database disimpan di memori dan hilang
bila container berhenti. Unduhan pertama memerlukan internet.

**Batas keselamatan:** uji beban hanya ke komputer Anda sendiri. `Beban.java` membatasi diri sampai 1.000
request dan 50 bersamaan.

**Catatan untuk agen (mentor):**
- Sapa mentee dengan "Anda". Blok kode ditulis menjorok; sajikan tanpa indentasi saat mentee menyalin.
- **Jangan membuka atau membacakan** `petunjuk-mentor.md`, `review.md`, dan `aset/rusak.sh`.
- Gerbang 4 lulus dengan petunjuk level 1 dan 2 saja (`protocol/gates.md`). Catat tiap petunjuk di `progress.md`.
- Kerjakan satu tahap per pesan. Periksa hasil tahap itu sebelum pindah.

## Persiapan (sekali per percobaan)

`<repo>` adalah folder repo mentoring. Isi variabel versi dari tabel README (`PG_TAG` cukup versi mayor).

    export REPO=<repo>
    export A=$REPO/modules/10-99-capstone/aset
    export BOOT_VERSION=<isi dari README>
    export JAVA_VERSION=<isi dari README>
    export PG_TAG=<isi dari README>
    bash $A/siapkan.sh
    . $A/bantu.sh
    nyala

`siapkan.sh` membuat proyek di `~/labs/track10/10-99`, membangun aplikasi, lalu menyalakan database. Ia mencetak
`lab siap di ...`. Aman diulang: proyek lama **dipindah** ke `~/labs/track10/10-99.lama.<waktu>`, tidak dihapus,
jadi salin kembali tulisan Anda dari sana. `nyala` mencetak `aplikasi siap`.

`bantu.sh` memindahkan Anda ke folder proyek dan memberi singkatan: `nyala`, `mati`, `pm` (bertanya ke
database), `skema` (menjalankan berkas SQL), `beban` (generator beban), `ulangdata` (mengosongkan data latihan). **Ketik ulang di tiap
terminal baru:** `export REPO=...`, `export A=...`, lalu `. $A/bantu.sh`.

Cek cepat: `curl -s localhost:59090/api/kelas` menampilkan daftar kelas.

Sesudah modul selesai, di folder proyek: `mati`, lalu `docker compose down -v`.
TODO(verify): `docker compose down -v` belum dijalankan saat modul disusun.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-cara-merancang.md` |
| 4 Tugas mandiri | `lab.md`. Petunjuk berjenjang ada di `petunjuk-mentor.md` (hanya mentor) |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Kelas Anda ingin mengadakan wisata. Kalau langsung memesan bus, Anda bisa salah: berapa orang yang ikut,
kapan berangkat, dan apa yang dilakukan bila bus mogok? Orang yang berpengalaman menulis dulu kebutuhannya,
menghitung, memilih, menyiapkan cadangan, baru memesan. Merancang perangkat lunak sama: keputusan yang salah
di awal mahal diperbaiki sesudah ribuan orang memakainya.

**Pertanyaan pemantik:** bila teman Anda berkata "buatkan aplikasi pengisian KRS", apa tiga hal pertama yang
ingin Anda tanyakan kepadanya?

## Gambaran besar

    kebutuhan ─► estimasi ─► rancangan ─► kegagalan ─► ADR ─► irisan ─► uji beban
       T1           T2          T3            T4       T5       T6          T7
                                    ▲                                        │
                                    └──── hasil ukur boleh mengubah rancangan ┘

## Catatan mentor
TODO(mentor): cerita nyata rancangan yang berubah sesudah diukur.

## Rujukan
- Dokumentasi resmi yang dicantumkan di modul 10-01 sampai 10-04, 8-99, dan 9-99.
