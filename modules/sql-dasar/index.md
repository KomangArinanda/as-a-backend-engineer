---
id: sql-dasar
title: "SQL dari Nol"
summary: Mengenal tabel, baris, kolom, dan primary key, lalu membaca, menyaring, mengurutkan, mengubah, menggabungkan, dan meringkas data toko kampus di PostgreSQL lewat psql.
track: 3
level: W
env: any
est_time: 360m
prereqs: [0-01, 0-06]
status: draft
---

# SQL dari Nol

Folder modul: `modules/sql-dasar/`. Setiap berkas maksimal 200 baris. Versi PostgreSQL mengikuti tabel
"Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan Docker Engine dan plugin Compose. Windows memakai WSL2.
Latihan berada di `~/labs/db/sql-dasar`. Database hanya dapat dihubungi dari komputer itu sendiri,
di port `5610`.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

**Cakupan:** dasar pemakaian sehari-hari. Perancangan tabel, index, subquery lanjutan, dan transaksi
bersamaan dibahas di modul Track 3 lain; jangan dibawa ke sini.

## Persiapan (sekali saja, sebelum K1)

**Database** adalah program yang menyimpan data secara teratur dan menjawab pertanyaan tentang data itu.
Database yang dipakai bernama PostgreSQL. **SQL** adalah bahasa untuk berbicara dengannya, dan `psql`
adalah program terminal tempat Anda mengetik SQL. **Docker** adalah alat untuk menjalankan sebuah program
beserta kebutuhannya dalam ruang terpisah yang disebut container. **Compose** membaca satu berkas
(`compose.yaml`) yang menjelaskan container mana yang harus dinyalakan. Berkas itu sudah disediakan.

Periksa bahwa alatnya ada. Keduanya harus mencetak versi:
```
docker version
docker compose version
```
Bila muncul `command not found` atau `permission denied`, minta bantuan mentor. Pemasangan Docker bukan
bagian modul ini.

Siapkan folder latihan. Ganti `<path-repo>` dengan path folder repo mentoring:
```
mkdir -p ~/labs/db/sql-dasar/sql
cd ~/labs/db/sql-dasar
cp <path-repo>/modules/sql-dasar/aset/compose.yaml .
cp <path-repo>/modules/sql-dasar/aset/data.sql <path-repo>/modules/sql-dasar/aset/tugas.sql sql/
nano .env
```
Isi `.env` dengan dua baris. Angka `PG_TAG` adalah versi mayor PostgreSQL dari `README.MD`. Password ini
hanya untuk latihan:
```
PG_TAG=<versi mayor dari README>
POSTGRES_PASSWORD=latihan123
```
Nyalakan, lalu masuk ke `psql`. Pertama kali akan mengunduh image (paket berisi program PostgreSQL),
sehingga lebih lama:
```
docker compose up -d --wait
docker compose exec db psql -U idp -d idplab
```
Prompt `idplab=#` berarti Anda sudah di dalam database. Perintah SQL diakhiri titik koma (`;`). Bila prompt
berubah menjadi `idplab-#`, `psql` masih menunggu titik koma. Keluar dengan `\q`.

**Mengembalikan data ke kondisi awal** (kapan saja, di dalam `psql`):
```
\i /sql/data.sql
```

**Selesai belajar hari ini:** `docker compose stop` menghentikan database tanpa menghapus data, dan
`docker compose up -d --wait` menyalakannya lagi.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-tabel-dan-primary-key.md`, `k2-select-dan-where.md`, `k3-order-by-dan-limit.md`, `k4-insert-update-delete.md`, `k5-join.md`, `k6-group-by.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** satu konsep satu putaran. Jangan menjelaskan akar masalah Break-it sebelum mentee
mendiagnosis.

## Masalah

Koperasi kampus mencatat penjualan di buku tulis. Setiap kali ada yang bertanya "Ayu pernah membeli apa?"
atau "barang apa yang stoknya habis?", petugas membalik halaman satu per satu. Nama pembeli ditulis
berulang-ulang dengan ejaan berbeda, dan harga yang salah dicoret sampai tidak terbaca. Koperasi butuh
catatan yang bisa ditanya dengan cepat dan diubah tanpa merusak data lain.

**Pertanyaan pemantik:** bila Anda membuat daftar belanja bulanan di kertas, informasi apa yang Anda tulis
untuk setiap barang? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 Anda ── mengetik SQL ──► psql ──► PostgreSQL ──► tabel: mahasiswa, produk,
 Anda ◄─── tabel hasil ─── psql ◄───────┘         pesanan, item_pesanan, pembayaran
```

Anda akan bertanya kepada data toko kampus yang kecil, lalu mengubahnya dengan aman.

## Catatan mentor
TODO(mentor): cerita saat data salah ubah atau laporan yang angkanya keliru.

## Rujukan
- Tutorial resmi PostgreSQL: https://www.postgresql.org/docs/current/tutorial.html
- Manual `psql`: https://www.postgresql.org/docs/current/app-psql.html
