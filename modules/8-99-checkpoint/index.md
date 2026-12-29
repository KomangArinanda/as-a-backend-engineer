---
id: 8-99
title: "Checkpoint Track 8: Insiden Traffic dan API"
summary: Penilaian terpadu Track 8, mendiagnosis satu layanan yang jalan tetapi bermasalah dengan bukti, memperbaiki yang paling berdampak, lalu menulis ADR.
track: 8
level: W
env: any
est_time: 300m
prereqs: [8-01, 8-02, 8-03, 8-04]
status: draft
---

# Checkpoint Track 8: Insiden Traffic dan API

Folder modul: `modules/8-99-checkpoint/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Ini bukan modul konsep baru.** Ini gerbang 4: Anda bekerja sendiri. Anda menerima satu layanan toko yang
jalan, tetapi bermasalah di beberapa tempat, beserta satu kontrak berisi janji kepada pengguna. Satu-satunya
berkas konsep, `k1-tinjauan-insiden.md`, membahas cara kerja menghadapi insiden. **Insiden** adalah kejadian
saat layanan tidak bekerja seperti yang dijanjikan.

**Lingkungan:** `env: any`. Anda memerlukan JDK, Docker dengan Compose, `curl`, `unzip`, dan `bash`.
Windows: gunakan WSL2. Sediakan kurang lebih 1 GB RAM kosong. Lab memakai port `58893` (pintu depan),
`58890` (app1), `58891` (app2), dan `56819` (database), hanya di `127.0.0.1`. Project Compose:
`idp-lab-8-99`. Bila salah satu port sudah dipakai, cari pemakainya
(`lsof -nP -iTCP:58893 -sTCP:LISTEN`) dan hentikan hanya yang memang milik Anda.

**Catatan untuk agen (mentor):**
- Sapa mentee dengan "Anda". Blok kode ditulis menjorok; sajikan tanpa indentasi saat mentee menyalin.
- **Jangan membuka atau membacakan isi `aset/`, `petunjuk-mentor.md`, `review.md`, dan isi sabotase.**
  `aset/uji.sh` boleh dijalankan mentee, tidak dibaca.
- Gerbang 4 lulus dengan petunjuk level 1 dan 2 saja (`protocol/gates.md`). Catat tiap petunjuk di `progress.md`.

## Persiapan (sekali per percobaan)

`REPO` adalah folder repo mentoring. Isi variabel versi dari tabel README (`PG_TAG` cukup versi mayor).
Build dan unduhan pertama memerlukan internet dan bisa beberapa menit.

```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/8-99-checkpoint/aset
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README>
bash $A/siapkan.sh
. $A/bantu.sh
```

`siapkan.sh` membuat proyek di `~/labs/track8/8-99`, membangun aplikasi, lalu menyalakan lima container.
Di akhir ia mencetak `toko siap di ...`. Ia aman diulang: proyek lama **dipindah** ke
`~/labs/track8/8-99.lama.<waktu>`, tidak dihapus. Data database bertahan selama container `db` tidak dibuat ulang.

`bantu.sh` memindahkan Anda ke folder proyek. **Ketik ulang di tiap terminal baru** (`export REPO=...`,
`export A=...`, lalu `. $A/bantu.sh`).

Cek cepat: `siap && curl -s $G/api/katalog` menampilkan `app siap` lalu daftar dua barang.

Sesudah modul selesai, di folder proyek: `docker compose down -v`. TODO(verify): perintah ini belum dijalankan
saat modul disusun.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-tinjauan-insiden.md` |
| 4 Tugas mandiri | `lab.md`. Petunjuk berjenjang ada di `petunjuk-mentor.md` (hanya mentor) |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Toko kecil di kampus kini punya aplikasi pesan antar. Minggu ini pelanggannya bertambah banyak, sehingga
aplikasinya dijalankan dua salinan. Semua tombol masih bisa ditekan dan tidak ada yang "mati". Tetapi keluhan
terus masuk, dan setiap orang di tim punya dugaan sendiri.

**Pertanyaan pemantik:** bila tiga orang menebak tiga sebab yang berbeda, apa yang Anda lakukan lebih dulu?
Belum ada jawaban yang salah.

## Gambaran besar

```
  keluhan dan kontrak
        ▼
  amati: tiru keluhannya, kumpulkan bukti            ← K1
        ▼
  timbang: urutkan menurut akibat
        ▼
  perbaiki yang paling berdampak, ukur ulang         ← 8-01 sampai 8-04
        ▼
  TINJAUAN.md + ADR.md
```

## Catatan mentor
TODO(mentor): cerita insiden nyata dengan banyak dugaan dan sedikit bukti.

## Rujukan
- Dokumentasi resmi yang dicantumkan di modul 8-01 sampai 8-04.
