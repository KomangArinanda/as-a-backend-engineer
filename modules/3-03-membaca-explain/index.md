---
id: 3-03
title: Membaca EXPLAIN dan EXPLAIN ANALYZE, Rencana Query, Buffers, dan Statistik Planner
summary: Menjalankan EXPLAIN (ANALYZE, BUFFERS) pada tabel 2 juta baris, membaca pohon plan dari dalam ke luar, membedakan estimasi dan kenyataan, membaca shared hit dan read, dan memahami peran statistik planner.
track: 3
level: W
env: any
est_time: 210m
prereqs: [3-01]
status: draft
---

# Membaca EXPLAIN dan EXPLAIN ANALYZE, Rencana Query, Buffers, dan Statistik Planner

Folder modul: `modules/3-03-membaca-explain/`. Setiap berkas maksimal 200 baris.
Versi PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan Docker. Windows: pakai WSL2.
Modul ini memakai database dari 3-01 di `~/labs/db`, tabel `transactions` berisi
2.000.000 baris. Modul ini **tidak membuat index apa pun** di `transactions`.
Index baru dibahas di 3-04 dan 3-05. Yang kamu pelajari di sini: membaca, bukan memperbaiki.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee
menyalin, sajikan tanpa indentasi, terutama blok heredoc (penutup `SQL` di
kolom pertama). Mentee sudah punya `~/labs/db` yang hidup dan terisi dari 3-01.
**Angka waktu, cost, dan hit/read milik mentee akan berbeda** dari contoh di
modul, dan seed mentee sendiri membuat hitungan per status sedikit berbeda.
Yang dinilai adalah bentuk plan dan penalaran, bukan angka persis. Satu pengecualian:
`count(*)` dari `transactions` harus tetap `2000000`. Jangan biarkan mentee
membuat index di `transactions`. `TODO(mentor)`: kuis penempatan singkat
(apa beda `EXPLAIN` dan `EXPLAIN ANALYZE`).

## Persiapan (sekali per terminal)

```
cd ~/labs/db
docker compose up -d --wait
pl() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
pl -At -c "SELECT count(*) FROM transactions"
```
Hasil: `2000000`. Fungsi `pl` adalah jalan pintas: ketik ulang di tiap terminal
baru. Kalau tabel hilang (kamu pernah `down -v`), pulihkan dulu dengan
`schema.sql` dan `seed.sql` dari 3-01.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-explain-analyze.md`, `k2-pohon-plan.md`, `k3-jenis-scan.md`, `k4-buffers.md`, `k5-statistik.md`, `k6-join.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Laporan 7 hari terakhir terasa lambat. Seorang engineer langsung bilang
"tambah index saja", tanpa melihat apa yang sebenarnya dikerjakan database. Di
tim lain, ada yang ingin "melihat plan" sebuah `DELETE` di produksi, mengetik
`EXPLAIN ANALYZE DELETE ...`, dan baris-barisnya benar-benar terhapus. Di
tempat ketiga, query yang tadinya cepat tiba-tiba lambat sesudah bulk load
besar, dan semua orang sibuk menebak.

Ketiganya punya akar yang sama: tidak ada yang **membaca plan**. Database
sebenarnya sudah memberi tahu apa yang ia lakukan, berapa yang ia kira, dan
berapa yang terjadi. Kamu hanya perlu tahu cara membacanya.

**Pertanyaan pemantik:** kalau query lambat, bagaimana kamu tahu di mana
waktunya habis, tanpa menebak, dan tanpa merusak data?

## Gambaran besar

```
  query ──► planner (menebak biaya dari STATISTIK) ──► plan (pohon node)   ← K5, K2
                                                          │
                       EXPLAIN        : hanya plan + estimasi, tidak jalan   ← K1
                       EXPLAIN ANALYZE: plan dijalankan, ada angka nyata     ← K1
                                                          │
                  tiap node: jenis scan (K3), cost, rows, loops (K2)
                  buffers: hit di memori atau read dari luar (K4)
                  join antar tabel: Hash, Merge, Nested Loop (K6, [S])
```

Urutan belajar: aman dulu (K1: kapan `ANALYZE` berbahaya), lalu baca pohonnya
(K2), kenali jenis scan (K3), lihat dari mana data dibaca (K4), lalu pahami
kenapa estimasi bisa meleset (K5). Setelah itu kamu siap memilih index di 3-04.

## Catatan mentor
TODO(mentor): cerita insiden nyata (EXPLAIN ANALYZE pada UPDATE di produksi,
atau plan yang berubah sesudah bulk load).
TODO(verify): cek halaman di lebar 375px (terang, gelap, kuis, diagram, Pip).

## Rujukan
- Dokumentasi PostgreSQL: bab Using EXPLAIN (Performance Tips) dan bab
  Planner Statistics. TODO(verify): URL
- Dokumentasi perintah `EXPLAIN` dan `ANALYZE`. TODO(verify): URL
