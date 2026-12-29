---
id: 9-01
title: "SQL vs NoSQL: Memilih Penyimpanan"
summary: Memilih penyimpanan dari pola akses, memahami model relasional, key-value, dokumen, wide-column, dan search beserta harga konsistensi dan join-nya, lalu mencatat keputusan dalam ADR.
track: 9
level: W
env: any
est_time: 180m
prereqs: [3-02]
status: draft
---

# SQL vs NoSQL: Memilih Penyimpanan

Folder modul: `modules/9-01-sql-vs-nosql/`. Setiap berkas maksimal 200 baris.
Versi PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Perlu Docker Engine dan Compose, serta bash (Windows:
WSL2). Folder kerja Anda `~/labs/track9/9-01/`. Modul ini berdiri sendiri: satu
server PostgreSQL di port `56911`, tanpa server NoSQL. Model lain dipelajari
sebagai konsep, dan dua di antaranya ditiru dengan `jsonb` dan tabel.

**Catatan untuk agen:** bahasa modul ini formal, sapa "Anda", istilah teknis
tetap bahasa Inggris. Blok kode ditulis menjorok, sajikan tanpa indentasi.
Mentee sudah menyelesaikan 3-02. Jangan membuka `aset/rusak.sh` di depan mentee
dan jangan membocorkan isi `lab.md` yang harus ia tulis sendiri.

## Persiapan lab (sekali saja, sebelum K1)

Salin berkas dari folder modul di repo, lalu buat `.env`. Ganti `<repo>` dengan
lokasi repo, `<PG_TAG>` dengan tag mayor PostgreSQL dari tabel "Versi referensi",
dan `<password-latihan>` dengan password acak milik Anda:
```
mkdir -p ~/labs/track9/9-01/sql
cd ~/labs/track9/9-01
cp <repo>/modules/9-01-sql-vs-nosql/aset/compose.yaml <repo>/modules/9-01-sql-vs-nosql/aset/rusak.sh .
cp <repo>/modules/9-01-sql-vs-nosql/aset/seed.sql sql/
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' '<PG_TAG>' '<password-latihan>' > .env
docker compose up -d --wait
```
Jalan pintas `pm` (definisikan lagi di tiap terminal baru), lalu muat data:
```
pm() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
pm -f /sql/seed.sql
pm -c "SELECT (SELECT count(*) FROM toko) AS toko, (SELECT count(*) FROM produk) AS produk, (SELECT count(*) FROM pesanan) AS pesanan, (SELECT count(*) FROM pesanan_item) AS item"
```
Hasil: `20 | 200 | 20000 | 50000`. Data deterministik. `seed.sql` menghapus lalu
membuat ulang tabelnya, jadi aman diulang (ada pesan `NOTICE`, itu wajar).

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-pola-akses.md`, `k2-model-penyimpanan.md`, `k3-join-dan-konsistensi.md`, `k4-adr.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim Anda membangun aplikasi transaksi. Di rapat, seorang rekan berkata "kita
pakai NoSQL saja supaya bisa scale". Rekan lain menjawab "semua di PostgreSQL,
titik". Tidak ada yang bisa menyebut query apa yang paling sering dijalankan,
data mana yang harus berubah bersama, dan apa yang terjadi bila dua salinan
data berbeda.

**Pertanyaan pemantik:** informasi apa yang harus Anda kumpulkan sebelum berani
menyebut nama database?

## Gambaran besar

```
  pola akses (siapa membaca/menulis apa, seberapa sering)   ← K1
        │
        ▼
  model penyimpanan: relasional, key-value, dokumen,        ← K2
                     wide-column [B], search
        │  apa harganya?
        ▼
  join dan konsistensi                                       ← K3
        │
        ▼
  ADR: keputusan, alasan, konsekuensi, kapan ditinjau        ← K4
```

Nama produk database datang paling akhir. Banyak aplikasi cukup dengan satu
database relasional dan baru menambah store lain ketika ada pola akses yang
terbukti tidak terlayani.

## Catatan mentor
TODO(mentor): cerita insiden nyata (pemilihan database karena tren, atau
salinan data yang tidak pernah disinkronkan).

## Rujukan
- Dokumentasi PostgreSQL: JSON Types, JSON Functions and Operators, Using EXPLAIN,
  dan `pg_trgm`. TODO(verify): URL
- Michael Nygard, "Documenting Architecture Decisions". TODO(verify): URL
