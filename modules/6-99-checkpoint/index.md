---
id: 6-99
title: "Checkpoint Track 6: Tinjauan Kesiapan Produksi Order Service"
summary: Penilaian terpadu Track 6, meninjau 12 potongan kode Order Service yang cacat, memperbaiki yang bisa dijalankan sampai lolos uji perilaku, lalu menulis ADR kesiapan produksi.
track: 6
level: W
env: any
est_time: 300m
prereqs: [6-01, 6-02, 6-03, 6-04, 6-05, 6-06]
status: draft
---

# Checkpoint Track 6: Tinjauan Kesiapan Produksi Order Service

Folder modul: `modules/6-99-checkpoint/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Ini bukan modul konsep baru.** Ini gerbang 4: kamu bekerja sendiri. Kamu menerima 12
potongan kode `order-service` yang akan rilis, satu proyek yang bisa dijalankan, dan satu
kontrak. Sebagian potongan ada di proyek itu, sebagian hanya bisa kamu tinjau di atas
kertas. Satu-satunya berkas konsep, `k1-tinjauan-kesiapan.md`, adalah cara meninjaunya.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, Docker plus Compose, `curl`, `unzip`,
`openssl`, dan `bash`. Windows: pakai WSL2. Sediakan kurang lebih 1,5 GB RAM kosong. Lab
memakai port `58690` dan `58691` (aplikasi), `58692` (gateway tiruan), dan `56619` (database). Kalau salah satunya sudah dipakai, cari pemakainya (`lsof -nP -iTCP:56619 -sTCP:LISTEN`) dan hentikan yang memang milikmu.
Project Compose bernama `idp-lab-6-99`.

**Catatan untuk agen (mentor):**
- Blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi.
- **Jangan membuka atau membacakan isi `aset/`** kepada mentee. Mentee membaca salinan
  `potongan/` dan `KONTRAK.md` di folder proyeknya. `aset/uji.sh` boleh ia jalankan,
  tidak ia baca. Kunci temuan ada di `review.md`.
- Gerbang 4 lulus dengan **petunjuk level 1 dan 2 saja** (`protocol/gates.md`). Catat tiap
  petunjuk di `progress.md`.
- `TODO(mentor)`: cerita insiden nyata untuk dibuka di awal.

## Persiapan (sekali per percobaan)

`REPO` adalah folder repo mentoring ini. Isi variabel versi dari tabel README. `PG_TAG` cukup
versi mayor.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/6-99-checkpoint/aset
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README>
bash $A/siapkan.sh
. $A/bantu.sh
```
`siapkan.sh` membuat proyek di `~/labs/spring/6-99`, menyalakan database, dan meng-compile.
Di akhir ia mencetak `order-service siap di ...`. Ia aman diulang: proyek lama **dipindah**
ke `~/labs/spring/6-99.lama.<waktu>`, tidak dihapus. Isi database tetap ada.

`bantu.sh` memindahkanmu ke folder proyek. **Ketik ulang di tiap terminal baru**
(`export REPO=...`, `export A=...`, lalu `. $A/bantu.sh`):

| Perkakas | Isi |
|---|---|
| `nyala [argumen]`, `mati` | build lalu jalankan aplikasi (log di `app.log`); hentikan |
| `stub_nyala`, `stub_mati` | gateway pembayaran tiruan di port `58692` |
| `api <customerId> <path> [opsi curl]` | panggil API dengan token pelanggan itu |
| `token <customerId>` | terbitkan token tiruan |
| `pm` | `psql` ke `idpspring` |

Cek cepat: `nyala && api 1 /ping` berakhir `status 200`, lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-tinjauan-kesiapan.md` |
| 4 Tugas mandiri | `lab.md`. Petunjuk berjenjang ada di `petunjuk-mentor.md` (hanya mentor) |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

`order-service` akan rilis Senin. Di laptop semuanya hijau: order bisa dibuat, dibayar, dan
dilihat. Kamu diminta menandatangani "siap produksi".

**Pertanyaan pemantik:** apa bedanya "jalan di laptop" dengan "siap produksi", dan bukti apa
yang membuatmu berani berkata salah satunya?

## Gambaran besar

```
  12 potongan kode
      ▼
  tinjau: apa yang rusak, siapa yang kena, bagaimana membuktikannya   ← K1
      ▼
  prioritas: urutkan menurut akibat (P0 paling mendesak, lalu P1, P2)
      ▼
  perbaiki yang ada di proyek, buktikan dengan uji perilaku           ← 6-01 sampai 6-06
      ▼
  TINJAUAN.md + ADR.md (rilis atau tidak, dengan syarat apa)
```

## Catatan mentor
TODO(mentor): cerita rilis yang lolos semua uji lalu gagal di produksi.

## Rujukan
- Modul 6-01 sampai 6-06: semua rujukan di modul masing-masing berlaku.
