---
id: 3-01
title: PostgreSQL di Docker Compose, Volume, psql, dan Seed 2 Juta Baris
summary: Menjalankan PostgreSQL lewat Docker Compose, memahami bahwa data hidup di volume dan bukan di container, memakai psql dengan nyaman, lalu mengisi tabel transactions dengan 2.000.000 baris deterministik yang dipakai modul database berikutnya.
track: 3
level: W
env: any
est_time: 240m
prereqs: []
status: draft
---

# PostgreSQL di Docker Compose, Volume, psql, dan Seed 2 Juta Baris

Folder modul: `modules/3-01-postgresql-di-compose/`. Setiap berkas maksimal 200 baris.
Versi PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS, asal ada Docker. Windows: pakai WSL2
dan kerjakan semuanya di dalam WSL2. Latihan konsep di `~/labs/db-latihan`.
Tugas mandiri di `~/labs/db`, folder yang dipakai ulang oleh modul 3-03 sampai 3-07.

**Prasyarat alat:** Docker Engine dan plugin Compose sudah terpasang. Periksa:
```
docker version
docker compose version
```
Kedua perintah harus mencetak versi, bukan `command not found`. Kalau
`docker version` mengeluh soal permission, pakai `sudo` atau tambahkan user kamu
ke grup docker. Pemasangan Docker bukan bagian modul ini.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee
menyalin, sajikan tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup
`EOF` harus di kolom pertama). Mentee belum pernah memakai Compose, tetapi sudah
bisa shell dan SQL dasar. Jangan memberi seed jadi di Lab: mentee menulisnya
sendiri. `PG_TAG` diisi mentee dari tabel "Versi referensi" di `README.MD`
(tag mayor). Semua perintah memakai `docker compose` tanpa `-p`, nama project
mengikuti nama folder. `TODO(mentor)`: kuis penempatan 5 soal di awal.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-compose.md`, `k2-volume.md`, `k3-psql.md`, `k4-seed.md`, `k5-ukuran.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Laptop seorang engineer baru rusak. Dia pasang ulang, clone repo, jalankan
`docker compose up`, dan database-nya kosong. Dua minggu data uji hilang.
Di tim lain, ada yang mengganti password di file konfigurasi, restart, dan
aplikasi tetap ditolak dengan "password authentication failed".

Dua-duanya bukan bug PostgreSQL. Keduanya soal **di mana data hidup** dan
**kapan konfigurasi dibaca**. Modul-modul database berikutnya (EXPLAIN, index,
transaksi) butuh tabel besar yang isinya sama setiap kali, jadi kamu juga perlu
cara mengisi data yang bisa diulang.

**Pertanyaan pemantik:** kalau container dihapus, apa yang ikut hilang dan apa
yang selamat? Dan bagaimana kamu membuat dua juta baris yang sama persis di
laptop mana pun?

## Gambaran besar

```
  compose.yaml + .env ──► container "db" (PostgreSQL)   ← K1
                              │  menulis data ke
                              ▼
                        named volume "dbdata"           ← K2
                              ▲
  psql (di dalam container) ──┘ membaca/menulis           ← K3
  schema.sql, seed.sql ──► tabel transactions, 2 juta baris ← K4
  ukuran dan statistik tabel                            ← K5 [S]
```

Modul ini juga pengenalan Compose untuk semua lab sesudahnya (Spring Boot,
Kafka). Kalau kamu nyaman di sini, Track 3 sampai 6 terasa lebih ringan.

## Catatan mentor
TODO(mentor): cerita insiden nyata (database kosong setelah ganti laptop, atau
`down -v` yang tidak sengaja di server).

## Rujukan
- Dokumentasi image PostgreSQL resmi di Docker Hub (bagian environment variables
  dan data directory). TODO(verify): URL
- Dokumentasi Compose: `healthcheck`, `volumes`, interpolasi `${VAR:?pesan}`. TODO(verify): URL
