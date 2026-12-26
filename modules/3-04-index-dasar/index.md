---
id: 3-04
title: Index Dasar, B-Tree, Composite, dan Covering Index
summary: Membuat index yang tepat untuk query laporan di tabel transactions 2 juta baris, membuktikan manfaatnya dengan EXPLAIN (ANALYZE, BUFFERS), memahami kapan planner sengaja tidak memakainya, aturan urutan kolom pada composite index, dan covering index untuk Index Only Scan.
track: 3
level: W
env: any
est_time: 270m
prereqs: [3-03]
status: draft
---

# Index Dasar, B-Tree, Composite, dan Covering Index

Folder modul: `modules/3-04-index-dasar/`. Setiap berkas maksimal 200 baris.
Versi PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan Docker. Windows: pakai WSL2.
Modul ini memakai database dari 3-01 di `~/labs/db`, tabel `transactions` berisi
2.000.000 baris, dan cara membaca plan dari 3-03. Cara membaca plan **tidak
diulang** di sini: kalau `Bitmap Heap Scan`, `Buffers`, atau `Rows Removed by
Filter` terasa asing, kembali ke 3-03 dulu.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee
menyalin, sajikan tanpa indentasi, terutama blok heredoc (penutup `SQL` di
kolom pertama). Mentee sudah bisa membaca plan. **Angka waktu milik mentee
akan berbeda.** Yang dinilai: jenis node, urutan kolom, dan penalaran.
Tabel lab ini kecil untuk ukuran RAM modern (sekitar 200 MB) dan hampir selalu
sudah ada di cache, jadi Seq Scan paralel cepat dan keuntungan index lebih
kecil daripada di slide. Itu bagian pelajarannya, jangan dihaluskan. Jangan
biarkan mentee membawa index dari modul ini ke 3-05: lab berakhir dengan
`transactions` kembali hanya berisi primary key. Skip scan (versi referensi)
mengubah aturan leftmost prefix, jadi jangan mengajarkan aturan lama sebagai
hukum. `TODO(mentor)`: kuis penempatan singkat (apa yang disimpan sebuah index).

## Persiapan (sekali per terminal)

```
cd ~/labs/db
docker compose up -d --wait
pl() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
pl -At -c "SELECT count(*) FROM transactions"
pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"
```
Hasil: `2000000`, lalu `transactions_pkey`. Kalau ada index lain (sisa eksperimen),
buang dengan `DROP INDEX nama` supaya titik awalmu bersih. Kalau tabel hilang
(kamu pernah `down -v`), pulihkan dulu dengan `schema.sql` dan `seed.sql` dari 3-01.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-btree.md`, `k2-selektivitas.md`, `k3-composite.md`, `k4-covering.md`, `k5-biaya-index.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Laporan 7 hari terakhir lambat, dan engineer di tim itu menambah index. Satu
tidak cukup, jadi tambah lagi. Enam bulan kemudian tabel transaksi punya tujuh
index, `INSERT` terasa berat, disk bertambah ratusan megabyte, dan laporan yang
tadinya lambat masih lambat. Tidak ada yang tahu index mana yang benar-benar
dipakai planner.

Index bukan obat umum. Ia struktur data tambahan yang harus dirawat di setiap
penulisan, dan planner hanya memakainya kalau hitungan biayanya menang. Kamu
perlu bisa memilih index karena **bukti**, bukan karena kebiasaan.

**Pertanyaan pemantik:** kalau sebuah index sudah ada, bagaimana kamu tahu
bahwa planner memakainya, bahwa ia membuat query lebih cepat, dan bahwa harganya
sepadan?

## Gambaran besar

```
  B-tree di satu kolom, apa dan harganya        ← K1   (Lab 3.3)
      │  kapan planner SENGAJA tidak memakainya ← K2   (selektivitas)
      ▼
  composite: urutan kolom, leftmost, skip scan  ← K3   (Lab 3.4)
      ▼
  covering: INCLUDE, Index Only Scan, VACUUM    ← K4   (Lab 3.5)
      ▼
  biaya: ukuran, write, index tak terpakai      ← K5 [S]
```

Satu tabel, tiga query laporan, dan satu pertanyaan di tiap langkah: apa yang
berubah di plan, dan apa harga yang saya bayar? Di akhir kamu menilai apakah tiga
index terpisah lebih baik daripada satu index yang dirancang dengan benar.

## Kondisi awal modul berikutnya

Modul 3-05 mengandaikan `transactions` **hanya punya primary key** (`transactions_pkey`)
dan berisi 2.000.000 baris. Lab di sini berakhir dengan membuang semua index buatan
kamu, dan `review.md` memeriksanya. Hanya `INDEX.md` yang kamu bawa.

## Catatan mentor
TODO(verify): cek lima halaman di browser lebar 375px (geser horizontal, terang dan
gelap, kuis, diagram, Pip). Belum dijalankan karena browser diblokir di sesi agen.
TODO(mentor): cerita insiden nyata (tabel dengan tujuh index, atau index yang
dibuat tanpa `CONCURRENTLY` sampai menahan tulis di jam sibuk).

## Rujukan
- Dokumentasi PostgreSQL: bab Indexes (tipe index, multicolumn, index-only
  scan dan covering index). TODO(verify): URL
- Dokumentasi `CREATE INDEX` (opsi `INCLUDE` dan `CONCURRENTLY`) dan `VACUUM`.
  TODO(verify): URL
