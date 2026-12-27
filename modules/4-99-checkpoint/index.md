---
id: 4-99
title: "Checkpoint Track 4: Insiden di order-service Spring Boot"
summary: Penilaian terpadu Track 4 (gerbang 4), satu insiden di order-service Spring Boot yang menggabungkan bean, konfigurasi, JPA, fetching, migrasi, batas API, dan transaksi tanpa petunjuk per langkah, ditutup dengan laporan insiden, ADR, dan proyek yang sudah diperbaiki.
track: 4
level: W
env: any
est_time: 240m
prereqs: [4-01, 4-02, 4-03, 4-04, 4-05, 4-06, 4-07, 4-08]
status: draft
---

# Checkpoint Track 4: Insiden di order-service Spring Boot

Folder modul: `modules/4-99-checkpoint/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Ini bukan modul konsep baru.** Ini gerbang 4: kamu bekerja sendiri, tanpa dituntun
langkah demi langkah. Kamu menerima satu **tiket insiden** berisi gejala, dan satu
proyek yang sudah jalan di "produksi". Tugasmu mendiagnosis dengan bukti,
memperbaiki dengan benar, lalu menulis laporan. Mentor menilai dengan rubrik (di
`debrief.md`). Satu-satunya berkas konsep, `k1-peta-keputusan.md`, adalah peta "dari
gejala ke penyebab".

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `git`, `curl`, `unzip`, dan
Docker Compose. Windows: pakai WSL2. Butuh PostgreSQL dari 3-01 (folder `~/labs/db`).
Database `idpspring` **dibuat ulang** di Persiapan, jadi isi dari modul sebelumnya
hilang. Aplikasi lab membuka port `58990`. Unduhan Maven pertama bisa makan beberapa menit.

**Catatan untuk agen (mentor):**
- Blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi.
- **Jangan membuka atau membacakan isi `aset/`** kepada mentee: di sana ada kunci
  jawaban (`aset/rilis/`, `aset/uji.sh`, `aset/breakit/`, dan salinan asli proyek).
  Mentee bekerja hanya di salinannya, `~/labs/spring/4-99/order-service`. Kunci temuan
  untuk mentor ada di `review.md` bagian "Kunci temuan".
- Gerbang 4 lulus bila mentee menyelesaikan skenario dengan **petunjuk level 1 dan 2
  saja** (lihat `protocol/gates.md`). Catat tiap petunjuk, per temuan, di `progress.md`.
- Jangan menolong lebih cepat dari tangga. Diam beberapa menit itu bagian dari uji.
- `TODO(mentor)`: cerita insiden nyata dari pengalaman sendiri untuk dibuka di awal.

## Persiapan (mentor atau mentee, sekali per percobaan)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/4-99-checkpoint/aset
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
bash $A/siapkan.sh
. $A/bantu.sh
```
`siapkan.sh` menyalakan database, membangun `idpspring` dari nol, membuat proyek di
`~/labs/spring/4-99/order-service` (dengan riwayat `git`), dan menjalankan migrasi
"rilis sebelumnya". Di akhir ia mencetak `order-service siap di ...`. Ia aman diulang:
proyek lama **dipindah** ke `order-service.lama.<waktu>`, tidak dihapus.

`bantu.sh` memindahkanmu ke folder proyek dan memberi perkakas. **Ketik ulang di tiap
terminal baru** (`export REPO=...`, `export A=...`, lalu `. $A/bantu.sh`):

| Perkakas | Isi |
|---|---|
| `nyala [argumen]` | build, lalu jalankan dengan profil `prod`; log di `app.log`. `PROFIL= nyala` berarti tanpa profil |
| `mati` | hentikan aplikasi yang kamu nyalakan |
| `api <path> [opsi curl]` | panggil API, cetak badan dan status |
| `hitungsql <path>` | jumlah statement Hibernate untuk satu `GET` (aplikasi harus jalan) |
| `pm` | `psql` ke `idpspring` |

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-peta-keputusan.md` (satu konsep: peta gejala ke penyebab) |
| 4 Tugas mandiri | `lab.md` (tiket insiden, aturan main, deliverable). Petunjuk berjenjang ada di `petunjuk-mentor.md` (hanya mentor) |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` (pemeriksaan, kunci temuan) |
| 7 Debrief | `debrief.md` (jelaskan balik, transfer, rubrik penilaian) |

## Masalah

Rilis pagi ini gagal. Sementara itu keluhan dari rilis-rilis sebelumnya menumpuk:
pelanggan melihat data orang lain, finance kehilangan uang, DBA mengeluh, tim
keamanan menemukan data internal di respons API, dan gudang tidak percaya angka stok.
Semuanya dari satu layanan kecil yang "lolos di laptop".

**Pertanyaan pemantik:** kalau kamu hanya diberi gejala, apa yang kamu kumpulkan lebih
dulu, dan bagaimana kamu tahu sebuah perbaikan benar, bukan sekadar membuat gejalanya
diam?

## Gambaran besar

```
  tiket INC-4099: gejala dari lima tim
      ▼
  triase: apa yang memblokir, apa yang merusak data, apa yang lambat   ← K1
      ▼
  diagnosis dengan bukti: log, hitungsql, psql, curl, git              ← 4-01 sampai 4-08
      ▼
  perbaikan di akar, satu per satu, buktikan sesudahnya
      ▼
  INSIDEN.md + ADR + proyek yang sudah diperbaiki
```

## Catatan mentor
TODO(mentor): cerita insiden nyata yang punya beberapa penyebab sekaligus, dan satu
contoh perbaikan "cepat" yang justru menambah masalah.

## Rujukan
- Modul 4-01 sampai 4-08: semua rujukan di modul masing-masing berlaku.
- Dokumentasi Spring Boot dan Spring Framework untuk versi referensi. TODO(verify): URL
