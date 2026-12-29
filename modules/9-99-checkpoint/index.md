---
id: 9-99
title: "Checkpoint Track 9: Insiden Penyimpanan Data"
summary: Penilaian terpadu Track 9, mendiagnosis satu layanan yang jalan tetapi bermasalah dengan bukti, memperbaiki yang paling berdampak, lalu menulis ADR.
track: 9
level: W
env: any
est_time: 300m
prereqs: [9-01, 9-02, 9-03, 9-04, 9-05, 9-06, 9-07, 9-08]
status: draft
---

# Checkpoint Track 9: Insiden Penyimpanan Data

Folder modul: `modules/9-99-checkpoint/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.
Tag image Redis ada di `aset/versi.env`.

**Ini bukan modul konsep baru.** Ini gerbang 4: Anda bekerja sendiri. Anda menerima satu layanan toko yang
jalan, tetapi bermasalah di beberapa tempat, beserta satu kontrak berisi janji kepada pengguna. Satu-satunya
berkas konsep, `k1-tinjauan-insiden.md`, membahas cara kerja menghadapi insiden. **Insiden** adalah kejadian
saat layanan tidak bekerja seperti yang dijanjikan.

**Lingkungan:** `env: any`. Anda memerlukan JDK, Docker dengan Compose, `curl`, `unzip`, dan `bash`.
Windows: gunakan WSL2. Sediakan kurang lebih 1,2 GB RAM kosong. Lab memakai port `58990` dan `58991`
(dua instance aplikasi), `56919` (database primary), `56939` (replica), dan `56929` (Redis).
Project Compose: `idp-lab-9-99`. Data database disimpan di memori dan hilang bila container berhenti.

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
export A=$REPO/modules/9-99-checkpoint/aset
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README>
bash $A/siapkan.sh
. $A/bantu.sh
nyala
```

`siapkan.sh` membuat proyek di `~/labs/track9/9-99`, membangun aplikasi, lalu menyalakan tiga container
(primary, replica, Redis). Ia mencetak `lab siap di ...`. Ia aman diulang: proyek lama **dipindah** ke
`~/labs/track9/9-99.lama.<waktu>`, tidak dihapus. `nyala` mencetak `dua instance siap`.

`bantu.sh` memindahkan Anda ke folder proyek. **Ketik ulang di tiap terminal baru** (`export REPO=...`,
`export A=...`, lalu `. $A/bantu.sh`). `mati` hanya mematikan aplikasi yang dinyalakan dari terminal yang sama.

Cek cepat: `curl -s $S1/api/produk/1` menampilkan data `Produk 1`.

Sesudah modul selesai, di folder proyek: `mati`, lalu `docker compose down -v`.
TODO(verify): `docker compose down -v` belum dijalankan saat modul disusun.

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

Toko daring kampus Anda kini ramai, sehingga aplikasinya dijalankan dua salinan. Tidak ada yang "mati".
Semua tombol masih bisa ditekan. Tetapi keluhan terus masuk dari pembeli, kasir, dan bagian keuangan, dan
setiap orang di tim punya usulan sendiri. Sebagian usulan menyebut produk baru yang "pasti menyelesaikan
semuanya".

**Pertanyaan pemantik:** bila tiga orang mengusulkan tiga obat berbeda sebelum penyakitnya diperiksa, apa
yang Anda lakukan lebih dulu? Belum ada jawaban yang salah.

## Gambaran besar

```
  keluhan dan kontrak
        ▼
  amati: tiru keluhannya, kumpulkan bukti            ← K1
        ▼
  timbang: urutkan menurut akibat
        ▼
  perbaiki yang paling berdampak, ukur ulang         ← bekal dari Track 9
        ▼
  TINJAUAN.md + ADR.md
```

## Catatan mentor
TODO(mentor): cerita insiden nyata dengan banyak dugaan dan sedikit bukti.

## Rujukan
- Dokumentasi resmi yang dicantumkan di modul 9-01 sampai 9-08.
