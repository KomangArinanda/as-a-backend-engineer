---
id: 3-07
title: Transaksi, Isolation Level, dan Locking, Mencegah Race Condition di Database
summary: Memahami ACID secara praktis, mereproduksi lost update dan oversell dengan dua sesi, memperbaikinya dengan atomic UPDATE, SELECT FOR UPDATE, atau optimistic locking, membaca anomali tiap isolation level, mengenali deadlock, dan memilih strategi dengan alasan tertulis.
track: 3
level: W
env: any
est_time: 300m
prereqs: [3-01]
status: draft
---

# Transaksi, Isolation Level, dan Locking: Mencegah Race Condition di Database

Folder modul: `modules/3-07-transaksi-dan-locking/`. Setiap berkas maksimal 200 baris.
Versi PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan Docker. Windows: pakai WSL2.
Modul ini memakai server dari 3-01 di `~/labs/db`, tetapi **tidak** memakai tabel
`transactions`. Semua data lab hidup di database terpisah bernama `idpconc` pada
server yang sama (cara yang sama dengan `idpmodel` di 3-02). Alasannya: tabel kecil
dengan nilai yang bisa dihitung di kepala membuat hasil konkurensi mudah dibaca, dan
`transactions` tetap utuh. Modul ini bukan tentang Spring atau JPA. `@Transactional`
dan `@Version` ada di Track 4. Di sini kamu belajar apa yang database lakukan di
bawahnya, karena anotasi itu hanya membungkus apa yang kamu lihat di sini.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin,
sajikan tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom
pertama). Mentee bisa `SELECT`, `UPDATE`, dan `JOIN`, tetapi belum pernah memakai dua
sesi sekaligus. Jangan membocorkan solusi acuan lab sebelum ia mencoba. Dua sesi di
terminal adalah cara utama belajar. Skrip dengan `pg_sleep` dipakai untuk mengulang
hasil yang sama persis dan untuk review. Hasil skrip bersifat deterministik: boleh
dicocokkan persis. Angka dari `pgbench` bergantung mesin: tulis "kurang lebih".
`TODO(mentor)`: kuis penempatan singkat (apa itu `COMMIT`, kenapa `UPDATE` bisa
membuat sesi lain menunggu).

## Persiapan (sekali saja, sebelum K1)

Server dari 3-01 harus jalan. Dari `~/labs/db`:
```
cd ~/labs/db
docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -c "CREATE DATABASE idpconc"
```
`CREATE DATABASE` gagal dengan "already exists" kalau kamu mengulang. Itu aman.
Tulis data lab ke `~/labs/db/sql/konkuren.sql`:
```
cat > sql/konkuren.sql <<'EOF'
SET client_min_messages = warning;
DROP TABLE IF EXISTS ticket_orders, event_ticket_tiers, accounts, shift_staff, job_queue, processed_event CASCADE;
CREATE TABLE event_ticket_tiers (
  id              bigint PRIMARY KEY,
  name            text NOT NULL UNIQUE,
  available_quota integer NOT NULL,
  version         integer NOT NULL DEFAULT 0,
  updated_at      timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE ticket_orders (
  id         bigserial PRIMARY KEY,
  tier_id    bigint NOT NULL REFERENCES event_ticket_tiers (id),
  buyer      text NOT NULL,
  qty        integer NOT NULL CHECK (qty > 0),
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE accounts (id bigint PRIMARY KEY, owner text NOT NULL, balance numeric(15,2) NOT NULL);
CREATE TABLE shift_staff (name text PRIMARY KEY, on_duty boolean NOT NULL);
CREATE TABLE job_queue (id bigserial PRIMARY KEY, task text NOT NULL, status text NOT NULL DEFAULT 'NEW');
INSERT INTO event_ticket_tiers (id, name, available_quota) VALUES (1, 'VIP', 5), (2, 'Regular', 500), (3, 'Festival', 100);
INSERT INTO accounts VALUES (1, 'Ayu', 1000.00), (2, 'Budi', 1000.00);
INSERT INTO shift_staff VALUES ('Sari', true), ('Made', true);
INSERT INTO job_queue (task) SELECT 'kirim-email-' || g FROM generate_series(1, 6) g;
EOF
```
Lalu definisikan jalan pintas `pc` (ketik ulang di tiap terminal baru) dan muat data:
```
pc() { docker compose exec -T db psql -U idp -d idpconc -v ON_ERROR_STOP=1 -q "$@"; }
pc -f /sql/konkuren.sql
pc -At -c "SELECT id || ' ' || name || ' ' || available_quota FROM event_ticket_tiers ORDER BY id"
```
Hasil: `1 VIP 5`, `2 Regular 500`, `3 Festival 100`. Muat ulang `konkuren.sql` kapan saja
untuk **mengembalikan semua data ke awal** (`reset` di seluruh modul ini). Untuk sesi
interaktif (dua terminal, T1 dan T2): `docker compose exec db psql -U idp -d idpconc`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-transaksi.md`, `k2-lost-update.md`, `k3-perbaikan.md`, `k4-isolation.md`, `k5-deadlock.md`, `k6-idempotency.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim tiket menjual 500 kursi VIP. Di staging semuanya rapi: terjual 500, kuota nol.
Di produksi, saat flash sale dibuka, laporan menunjukkan 503 tiket terjual, dan
kuota di tabel tidak menunjukkan nol. Tidak ada error di log. Engineer yang menulis kodenya
bersumpah kodenya benar: ia membaca kuota, memeriksa cukup atau tidak, lalu menulis
kuota baru. Di tim lain, transfer saldo antar dua rekening gagal sesekali dengan
"deadlock detected", tidak pernah saat dites, selalu saat ramai.

Dua-duanya bukan bug PostgreSQL, dan keduanya tidak muncul di tes satu pengguna.
Yang pertama soal **baca lalu tulis yang tidak satu kesatuan**. Yang kedua soal
**urutan mengunci**. Database menjamin sangat banyak, tetapi hanya yang kamu minta.

**Pertanyaan pemantik:** kalau dua pembeli membaca "sisa 5" pada detik yang sama,
siapa yang menjamin hanya satu yang menang? Dan kenapa bug ini tidak pernah muncul
di laptopmu?

## Gambaran besar

```
  BEGIN ... COMMIT / ROLLBACK, atomicity                  ← K1
      ▼
  baca-hitung-tulis di aplikasi: lost update, oversell    ← K2  (Lab 3.8)
      ▼
  atomic UPDATE, FOR UPDATE, kolom version                ← K3  (Lab 3.8, 3.18)
      ▼
  isolation level dan anomalinya, kode 40001              ← K4  (Lab 3.17)
      ▼
  deadlock, urutan lock, idle in transaction              ← K5
      ▼
  UNIQUE + ON CONFLICT: idempotency                       ← K6 [S]
```

**Dua sesi, dua cara.** (1) Interaktif: buka dua terminal, T1 dan T2, ketik
bergantian. Ini cara belajar utama, karena kamu merasakan sesi yang menunggu. (2) Skrip:
dua perintah `pc ... &` yang dijalankan bersamaan, dengan `pg_sleep` di tengah supaya
urutan kejadian **selalu sama**. Skrip dipakai untuk mengulang percobaan dan untuk
review. Di dunia nyata kamu tidak bisa mengatur waktu: jarak antar request bisa satu
milidetik, jadi bug seperti ini muncul acak, sering hanya di beban tinggi. Itu sebabnya
`pg_sleep` di skrip bukan "perbaikan", melainkan **kaca pembesar** yang memperlebar
jendela balapan sampai selalu terkena. Di shell, `&` menjalankan perintah di latar dan
`wait` menunggu semuanya selesai.

## Catatan mentor
TODO(mentor): cerita insiden nyata (stok negatif saat promo, atau deadlock yang hanya
muncul di jam sibuk).
TODO(verify): buka enam `pages/*.html` di lebar 375px (terang dan gelap): tanpa geser
horizontal, kuis, diagram per langkah, Bit dan Pip jalan.

## Rujukan
- Dokumentasi PostgreSQL: bab "Concurrency Control" (Transaction Isolation, Explicit
  Locking) dan "Monitoring Database Activity". TODO(verify): URL
- Dokumentasi PostgreSQL: `INSERT ... ON CONFLICT` dan klausa locking di `SELECT`
  (`FOR UPDATE`, `NOWAIT`, `SKIP LOCKED`). TODO(verify): URL
