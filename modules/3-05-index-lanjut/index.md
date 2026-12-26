---
id: 3-05
title: Index Lanjut, Sargability, Partial Index, Sorting dan Pagination, serta Biaya Write
summary: Menulis predikat yang bisa memakai index, merancang partial index untuk status minoritas, index untuk filter plus sort plus pagination (keyset melawan OFFSET) dan sisi join, mengukur biaya write dari jumlah index, dan membuat index di tabel besar secara aman dengan CONCURRENTLY.
track: 3
level: W
env: any
est_time: 270m
prereqs: [3-04]
status: draft
---

# Index Lanjut, Sargability, Partial Index, Sorting dan Pagination, serta Biaya Write

Folder modul: `modules/3-05-index-lanjut/`. Setiap berkas maksimal 200 baris.
Versi PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan Docker. Windows: pakai WSL2.
Modul ini memakai database dari 3-01 di `~/labs/db`, tabel `transactions` berisi
2.000.000 baris, cara membaca plan dari 3-03, dan B-tree, composite, serta
covering index dari 3-04. Semua itu **tidak diulang** di sini. Kalau `Index
Cond`, `Index Searches`, `Heap Fetches`, atau urutan kolom composite terasa
asing, kembali ke 3-03 dan 3-04 dulu.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee
menyalin, sajikan tanpa indentasi, terutama blok heredoc (penutup `SQL` di
kolom pertama). **Angka waktu milik mentee akan berbeda.** Yang dinilai: jenis
node, `Index Cond` versus `Filter`, ukuran relatif, dan penalaran. Hasil
deterministik (jumlah baris, jumlah halaman, hitungan per status) boleh dicocokkan
persis. Tabel lab ini kecil untuk ukuran RAM modern dan hampir selalu di cache,
jadi `Seq Scan` paralel tidak selambat di slide. Itu bagian pelajarannya, jangan
dihaluskan. Satu fakta data yang memengaruhi banyak hasil: `created_at` di seed
tersebar acak terhadap urutan blok tabel, jadi rentang waktu yang lebar tetap
membaca banyak blok. Jangan biarkan mentee membawa index ke 3-06: lab berakhir
dengan `transactions` kembali hanya berisi primary key. Skip scan dan perilaku
planner di versi referensi sudah dibahas di 3-04. Jangan mengulangnya, dan jangan
mengajarkan Flyway di sini (K6 hanya merujuk ke Track 4). `TODO(mentor)`: kuis
penempatan singkat (apa itu sargable, apa bedanya `Filter` dan `Index Cond`).

## Persiapan (sekali per terminal)

```
cd ~/labs/db
docker compose up -d --wait
pl() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
ex() { pl -c "EXPLAIN (ANALYZE, COSTS OFF) $1" | grep -E "Scan.*(on|using)|Index Cond|Filter|Rows Removed|Index Searches|Heap Fetches|Sort|Join|Nested|Hash Cond|Memoize|Execution Time"; }
pl -At -c "SELECT count(*) FROM transactions"
pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"
```
Hasil: `2000000`, lalu `transactions_pkey`. `ex "<query>"` menjalankan `EXPLAIN
(ANALYZE)` dan hanya menampilkan baris penting. Untuk plan penuh, pakai `pl -c
"EXPLAIN (ANALYZE, BUFFERS) ..."`. Kalau ada index lain (sisa 3-04), buang
dengan `DROP INDEX nama` supaya titik awalmu bersih. Kalau tabel hilang (kamu
pernah `down -v`), pulihkan dulu dengan `schema.sql` dan `seed.sql` dari 3-01.
Jalankan tiap pengukuran dua kali dan catat yang kedua: jalan pertama bisa
lebih lambat karena cache.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-sargability.md`, `k2-partial-index.md`, `k3-sort-pagination.md`, `k4-index-join.md`, `k5-biaya-write.md`, `k6-index-produksi.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim punya index di `created_at`, dan laporan harian tetap membaca seluruh tabel,
karena query memakai `date(created_at)`. Halaman "riwayat transaksi" cepat di
halaman satu dan butuh belasan detik di halaman 5000. Job yang mengambil
transaksi `PENDING` memakai index setebal 75 MB untuk 8 persen baris. Seseorang
menambah index dengan `CREATE INDEX` biasa di jam sibuk, dan semua penulisan
berhenti beberapa menit. Masing-masing kejadian punya satu penyebab yang
masuk akal, dan tidak satu pun diselesaikan dengan "tambah index lagi".

Di 3-04 kamu belajar **memilih** index. Di sini kamu belajar kenapa index yang
sudah dipilih **tidak dipakai**, **berlebihan**, atau **berbahaya dibuat**.

**Pertanyaan pemantik:** kalau sebuah index sudah ada tetapi query tetap lambat,
apa saja yang bisa salah, dan bagaimana kamu membuktikan penyebabnya dari plan?

## Gambaran besar

```
  predikat yang bisa memakai index (sargable)       ← K1   (Lab 3.12)
      ▼
  partial index: hanya baris yang dicari            ← K2   (Lab 3.13)
      ▼
  filter + sort + LIMIT, OFFSET vs keyset          ← K3   (Lab 3.14)
      ▼
  index di sisi join, kapan Hash Join cukup         ← K4   (Lab 3.14)
      ▼
  biaya tulis: INSERT, UPDATE, HOT, idx_scan       ← K5   (Lab 3.15)
      ▼
  membuat index di tabel hidup: CONCURRENTLY       ← K6 [S]
```

Satu tabel, satu pertanyaan di tiap langkah: apakah index ini **bisa** dipakai
query ini, apakah ia **layak** dipertahankan, dan apa harganya? Di akhir kamu
menyusun set index minimal dengan bukti, bukan dengan kebiasaan.

## Kondisi awal modul berikutnya

Modul 3-06 dan 3-07 mengandaikan `transactions` **hanya punya primary key**
(`transactions_pkey`), berisi 2.000.000 baris, tanpa tabel bantu atau foreign
key yang kamu pasang di sini. Lab berakhir dengan membuang semuanya, dan
`review.md` memeriksanya. Hanya `INDEX2.md` yang kamu bawa.

## Catatan mentor
TODO(verify): enam halaman `pages/` belum dicek di browser selebar 375px (geser
horizontal, mode gelap, kuis, diagram, Pip).
TODO(mentor): cerita insiden nyata (halaman riwayat yang lambat di halaman dalam,
atau index `CONCURRENTLY` yang gagal dan tertinggal tidak valid).

## Rujukan
- Dokumentasi PostgreSQL: bab Indexes (partial indexes, indexes on expressions,
  operator class). TODO(verify): URL
- Dokumentasi `CREATE INDEX` (bagian "Building Indexes Concurrently") dan
  `DROP INDEX CONCURRENTLY`. TODO(verify): URL
- Dokumentasi `pg_stat_user_indexes` dan HOT (heap-only tuples). TODO(verify): URL
