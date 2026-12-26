---
id: 3-06
title: SQL Lanjutan, CTE, Window Function, dan Recursive Query
summary: Menulis query analitik yang bersih dengan CTE, memakai window function untuk ranking dan perbandingan antar baris tanpa kehilangan baris, menyusun hierarki dengan recursive CTE yang aman dari siklus, dan memilih alat yang tepat di antara GROUP BY, window, subquery, dan LATERAL.
track: 3
level: W
env: any
est_time: 270m
prereqs: [3-01]
status: draft
---

# SQL Lanjutan: CTE, Window Function, dan Recursive Query

Folder modul: `modules/3-06-sql-lanjutan/`. Setiap berkas maksimal 200 baris.
Versi PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan Docker. Windows: pakai WSL2.
Modul ini memakai database dari 3-01 di `~/labs/db`: tabel `transactions` berisi
2.000.000 baris. Mentee diasumsikan sudah nyaman dengan `SELECT`, `JOIN`, dan
`GROUP BY`. Cara membaca plan (3-03) dipakai di K1 dan K5 untuk membuktikan
klaim, tetapi modul 3-04 dan 3-05 **tidak** wajib: modul ini hampir tidak memakai
index.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee
menyalin, sajikan tanpa indentasi, terutama blok heredoc (penutup `SQL` di
kolom pertama). **Angka waktu milik mentee akan berbeda.** Hasil deterministik
(jumlah baris, user pemenang, total) boleh dicocokkan persis, **asalkan seed
mentee sama dengan seed 3-01 yang tertulis**. Kalau hitungan dasar (`count`
per status) berbeda dari 3-01, pakai selisih itu sebagai penjelasan dan nilai
dari penalaran, bukan dari angka. Titik awal: `transactions` hanya punya
primary key. Index percobaan di K1 dan K5 dibuang lagi di langkah yang sama.
Tabel `categories` (85 baris) dibuat di K4 dan **tetap ada** sesudah modul ini.
Jangan mengajarkan optimasi index di sini: itu 3-04 dan 3-05. `TODO(mentor)`:
kuis penempatan singkat (beda `WHERE` dan `HAVING`, apa itu subquery).

## Persiapan (sekali per terminal)

```
cd ~/labs/db
docker compose up -d --wait
pl() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
ex() { pl -c "EXPLAIN (ANALYZE, COSTS OFF) $1" | grep -E "Scan.*(on|using)|CTE|Subquery Scan|Recursive Union|WorkTable|WindowAgg|Run Condition|Index Cond|Index Searches|Filter|Rows Removed|Sort Key|Sort Method|Aggregate|Join|Nested|Limit|Execution Time"; }
pl -At -c "SELECT count(*) FROM transactions"
pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"
```
Hasil: `2000000`, lalu `transactions_pkey`. `ex "<query>"` menjalankan `EXPLAIN
(ANALYZE)` dan hanya menampilkan baris penting. Kalau ada index lain (sisa 3-05),
buang dengan `DROP INDEX nama`. Kalau tabel hilang (kamu pernah `down -v`),
pulihkan dulu dengan `schema.sql` dan `seed.sql` dari 3-01. Pengukuran waktu:
jalankan dua kali dan catat yang kedua.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-cte.md`, `k2-window-dasar.md`, `k3-antar-baris.md`, `k4-recursive-cte.md`, `k5-memilih-alat.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim produk minta "tiga pelanggan teratas per metode pembayaran". Seorang engineer
menulis `ROW_NUMBER() ... WHERE rn <= 3` dan laporan terlihat benar: lima metode,
tiga baris masing-masing. Seminggu kemudian pelanggan komplain: "Kami sama-sama
sembilan transaksi, kenapa kami tidak masuk?" Di tim lain, query pohon kategori
berjalan dari pagi dan tidak selesai: seseorang memindahkan satu kategori ke
bawah turunannya sendiri, dan query rekursif berputar tanpa henti sambil
menulis file sementara ke disk.

Dua-duanya bukan bug PostgreSQL. Yang pertama soal **apa arti "teratas" saat
nilainya sama**. Yang kedua soal **kapan rekursi berhenti**. Window function dan
recursive CTE memberi kamu kuasa untuk menjawab pertanyaan yang tidak muat di
`GROUP BY`, dan harganya satu: kamu harus menentukan sendiri hal-hal yang
selama ini diam-diam diputuskan database untukmu.

**Pertanyaan pemantik:** kalau lima pelanggan punya nilai yang sama persis,
siapa yang "tiga teratas"? Dan kalau data hierarki bisa berputar, apa yang
menghentikan query-mu?

## Gambaran besar

```
  WITH: beri nama pada langkah antara                 ← K1  (CTE, inline vs materialize)
      ▼
  OVER (PARTITION BY ... ORDER BY ...)                ← K2  (ranking, tie, Top-N)  Lab 3.6
      ▼
  LAG, LEAD, running total, frame ROWS                ← K3  (antar baris)          Lab 3.16
      ▼
  WITH RECURSIVE: anchor + langkah rekursif           ← K4  (hierarki, siklus)     Lab 3.7
      ▼
  GROUP BY vs window vs LATERAL, FILTER, ROLLUP       ← K5 [S]
```

Satu tabel (`transactions`), satu tabel kecil (`categories`), satu pertanyaan di
tiap langkah: **berapa baris yang masuk, berapa yang keluar, dan siapa yang
memutuskan kalau nilainya sama?** Di akhir kamu menulis tiga query di `SQL.md`
dengan alasan memilih alatnya.

## Kondisi awal modul berikutnya

Modul 3-07 mengandaikan `transactions` **hanya punya primary key**, berisi
2.000.000 baris. Index percobaan dari modul ini dibuang. Tabel `categories`
(85 baris) boleh tetap ada. Tabel `categories_rusak` dan view dari Break-it dan
K1 harus hilang. `review.md` memeriksanya.

## Catatan mentor
TODO(verify): tampilan halaman `pages/*.html` di lebar 375px (terang, gelap,
kuis, diagram, tanpa geser horizontal) belum dicek di browser.
TODO(mentor): cerita insiden nyata (laporan "top N" yang berbeda tiap dijalankan,
atau query rekursif yang menghabiskan disk sementara).

## Rujukan
- Dokumentasi PostgreSQL: bab "Window Functions" (tutorial), "WITH Queries
  (Common Table Expressions)", dan bagian `CYCLE` serta `SEARCH`. TODO(verify): URL
- Dokumentasi PostgreSQL: "Window Function Processing" (frame `ROWS`, `RANGE`,
  `GROUPS`) dan `GROUPING SETS`. TODO(verify): URL
