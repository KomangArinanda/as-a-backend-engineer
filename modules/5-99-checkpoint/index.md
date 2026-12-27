---
id: 5-99
title: "Checkpoint Track 5: Lima Bug, Lima Level Tes"
summary: Penilaian terpadu Track 5 (gerbang 4), satu aplikasi pesanan dengan suite hijau dan lima bug yang masing-masing hanya terlihat di satu level tes (service, controller, repository, integration, automation API), kamu menulis tes merah di level yang tepat untuk tiap bug lalu memperbaikinya sampai hijau.
track: 5
level: W
env: any
est_time: 240m
prereqs: [5-01, 5-02, 5-03, 5-04, 5-05, 5-06]
status: draft
---

# Checkpoint Track 5: Lima Bug, Lima Level Tes

Folder modul: `modules/5-99-checkpoint/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Ini bukan modul konsep baru.** Ini gerbang 4: kamu bekerja sendiri, tanpa dituntun langkah demi
langkah. Kamu menerima satu **tiket insiden** berisi lima gejala dan satu suite tes yang **hijau**.
Suite itu hijau karena tidak ada tesnya yang melihat kelima bug. Tugasmu: untuk tiap gejala, tentukan
di lapisan mana penyebabnya hidup, tulis tes yang **merah** di level yang tepat, perbaiki kode,
dan buat tesnya hijau. Yang dinilai bukan hanya "bug hilang", tetapi **di level mana tesmu
ditulis**. Satu-satunya berkas konsep, `k1-peta-level.md`, adalah peta level dan aturan pilih.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, `rsync`, dan **Docker beserta
plugin Compose yang sedang berjalan**. Windows: pakai WSL2 dengan integrasi Docker. Modul ini tidak
memakai database dari 3-01: tes memakai container milik Testcontainers dan Compose `idp-lab-5-99`.
Unduhan Maven dan image pertama bisa makan beberapa menit. Port: app `58590`, database `56459`,
WireMock `56469`.

**Catatan untuk agen (mentor):**
- Blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi.
- **Jangan membuka atau membacakan** `aset/uji.sh`, `aset/kunci/`, `aset/app/` (kode awal berbug yang
  disalin `siapkan.sh`), dan bagian "Kunci temuan" di `review.md`. Itu kunci jawaban. Kebocoran yang
  mungkin: mentee yang membaca `toko/src/main` akan melihat bugnya. Itu sah (kode itu miliknya), tetapi
  menemukan bug lewat membaca belum cukup: yang dinilai adalah tes merah di level yang tepat.
- Gerbang 4 lulus bila mentee menyelesaikan skenario dengan **petunjuk level 1 dan 2 saja** (lihat
  `protocol/gates.md` dan tangga di `protocol/messaging.md`). Catat tiap petunjuk di `progress.md`.
- Jangan menolong lebih cepat dari tangga. Diam beberapa menit itu bagian dari uji.
- Waktu tes mentee berbeda (bergantung mesin). Yang deterministik: keluaran tabel `uji.sh`.
- `TODO(mentor)`: cerita insiden nyata "semua tes hijau tetapi produksi rusak" untuk dibuka di awal.

## Persiapan (mentor atau mentee, sekali per percobaan)

Isi variabel dari tabel "Versi referensi" di `README.MD`. `REPO` adalah folder repo mentoring ini.
Docker harus hidup: `docker info` tidak boleh error.
```
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README, versi PostgreSQL>
export REPO=<folder repo mentoring ini>
bash $REPO/modules/5-99-checkpoint/aset/siapkan.sh
```
Skrip itu membuat `~/labs/spring/5-99` berisi `toko` (service, Dockerfile, Compose, `.env`, suite hijau)
dan `tes-api` (proyek tes automation). Ia aman diulang tetapi **membuang** folder itu dulu. Waktu
kurang lebih beberapa menit (unduhan). Di akhir ia mencetak `lab 5-99 siap`.

Di tiap terminal baru, muat variabel lingkungan:
```
cd ~/labs/spring/5-99/toko
set -a; source .env; set +a
export BASE_URL=http://127.0.0.1:$APP_PORT WM_URL=http://127.0.0.1:$WM_PORT REPO=<folder repo>
```
Di tiap terminal baru, jalankan `set -a; source .env; set +a` lagi. Kalau tes gagal dengan `Can't get Docker image: postgres:null`, itu tanda `PG_TAG` belum dimuat.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-peta-level.md` (satu konsep: peta level dan aturan pilih) |
| 4 Tugas mandiri | `lab.md` (tiket insiden, aturan main, deliverable). Petunjuk berjenjang ada di `petunjuk-mentor.md` (hanya mentor) |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` (menjalankan penilai, kunci temuan) |
| 7 Debrief | `debrief.md` (jelaskan balik, transfer, rubrik penilaian) |

## Masalah

Jumat sore, tim rilis menjalankan seluruh suite: hijau. Senin pagi lima tim membuka tiket dari
arah berbeda. Finance: order tepat Rp500.000 tidak dapat diskon. Tim mobile: item berjumlah nol
dijawab `500`, bukan `400`. Operasi: job pembatalan order kadaluarsa ikut membatalkan order yang
sudah dibayar. Support: pembayaran gagal dijawab `502`, tetapi order tertinggal di database.
SRE: pembayaran lambat menggantung dua detik, padahal batas kita setengah detik.

Tidak ada tes yang salah. Tes yang ada memang benar, dan semuanya hijau. Hanya saja tidak satu pun
dari tes itu **melihat** bug tersebut. Tiap bug hidup di lapisan yang berbeda, dan tiap lapisan
hanya terlihat oleh tes yang tidak memalsukannya.

**Pertanyaan pemantik:** kalau kamu hanya diberi gejala, bagaimana kamu memutuskan di level mana
tes yang menangkapnya harus ditulis, dan apa yang membuat tes di level lain buta terhadapnya?

## Gambaran besar

```
  gejala dari pengguna (tiket INC-5099)
      ▼
  di lapisan mana penyebabnya hidup?                         ← K1 (peta level)
      ▼
  level termurah yang tidak memalsukan lapisan itu
      ▼
  tes MERAH di level itu pada kode berbug  →  perbaiki  →  HIJAU
      ▼
  uji.sh: merah sebelum, hijau sesudah, level benar, tes acuan lolos
```

Peta level (sama di semua modul Track 5) dan aturan pilih singkat:

| Level | Nyata | Di-mock | Menjawab | Pilih bila bug ada di |
|---|---|---|---|---|
| Unit service (5-02) | logika service | repository, outbound | aturan bisnis | rumus, aturan, transisi status |
| Unit controller (5-03) | routing, JSON, validasi, error | service | kontrak HTTP | status, bentuk JSON, validasi |
| Unit repository (5-04) | query, constraint, DB nyata | tidak ada | SQL dan skema | query, mapping, constraint |
| Integration (5-05) | semua layer, DB nyata | hanya outbound | layer bekerja bersama | transaksi, wiring antar layer |
| Automation API (5-06) | service di Compose, lewat HTTP | tidak ada (atau stub outbound) | rilisan memenuhi kontrak | konfigurasi, image, jaringan |

Catatan: "outbound" di tabel ini berarti pihak luar HTTP (WireMock di 5-05). Outbound Kafka tidak di-mock di integration test: ia memakai broker nyata (Testcontainers), lihat 7-07.

Aturan pilih: tanyakan "apa yang di-mock di level ini, dan apakah bugku hidup di bagian yang di-mock?"
Kalau ya, tes itu buta. Dari level yang tidak buta, ambil yang termurah. Mock repository tidak menguji SQL.

## Catatan mentor
TODO(mentor): cerita insiden nyata saat suite hijau tetapi produksi rusak, dan tes yang ditulis di
level terlalu tinggi sehingga gagalnya tidak menunjuk ke mana-mana.

## Rujukan
- Modul 5-01 sampai 5-06: semua rujukan di modul masing-masing berlaku.
- Dokumentasi Spring Boot: bab "Testing" (slice test dan Testcontainers). TODO(verify): URL
