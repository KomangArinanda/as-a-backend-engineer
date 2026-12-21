---
id: 3-02
title: Data Modeling Relasional, 3NF, Tipe Data, Constraint, dan Denormalisasi Terkendali
summary: Membaca skema yang buruk dan menyebut anomali yang ditimbulkannya, merancang ulang ke 3NF, memilih tipe data yang tepat, memakai constraint sebagai penjaga data, dan tahu kapan denormalisasi boleh.
track: 3
level: W
env: any
est_time: 240m
prereqs: [3-01]
status: draft
---

# Data Modeling Relasional, 3NF, Tipe Data, Constraint, dan Denormalisasi Terkendali

Folder modul: `modules/3-02-data-modeling/`. Setiap berkas maksimal 200 baris.
Versi PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Kamu memakai database dari modul 3-01 di `~/labs/db`.
Modul ini **tidak** memakai tabel `transactions`. Semua data lab hidup di database
terpisah bernama `idpmodel` pada server yang sama, jadi `transactions` tetap
utuh untuk modul 3-03 sampai 3-07. Windows: kerjakan di WSL2.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee
menyalin, sajikan tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup
`EOF` di kolom pertama). Mentee bisa `SELECT` dan `JOIN` dasar. Data legacy
**diberikan**, tidak ditulis mentee. Skema 3NF, `migrasi.sql`, dan `TEMUAN.md`
ditulis mentee sendiri. Jangan membocorkan solusi acuan sebelum ia mencoba.
Nama tabel dan kolom target dikunci di `lab.md` supaya `review.md` bisa jalan.

## Persiapan data (sekali saja, sebelum K1)

Database dari 3-01 harus jalan. Dari `~/labs/db`:
```
cd ~/labs/db
docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -c "CREATE DATABASE idpmodel"
```
`CREATE DATABASE` gagal dengan "already exists" kalau kamu mengulang. Itu
aman, lanjut saja. Tulis data legacy ke `~/labs/db/sql/legacy.sql`:
```
cat > sql/legacy.sql <<'EOF'
DROP TABLE IF EXISTS orders_legacy, price_list_legacy;
CREATE TABLE price_list_legacy (item_name text PRIMARY KEY, price numeric(12,2));
INSERT INTO price_list_legacy VALUES
  ('Kopi Susu', 18000.10), ('Teh Tarik', 12000.20), ('Roti Bakar', 15500.35),
  ('Nasi Goreng', 28000.45), ('Mie Ayam', 22000.15), ('Es Jeruk', 8000.05),
  ('Pisang Goreng', 10500.30), ('Soto Ayam', 25000.55);
CREATE TABLE orders_legacy (
  order_id       integer PRIMARY KEY,
  order_no       text,
  customer_name  text,
  customer_email text,
  item_names     text,
  total_amount   double precision,
  status         text,
  is_express     char(1),
  created_at     timestamp
);
INSERT INTO orders_legacy
SELECT g.i, 'ORD-' || lpad(g.i::text, 6, '0'),
  CASE (g.i - 1) / 120 % 3 WHEN 0 THEN n.nm WHEN 1 THEN lower(n.nm) ELSE replace(n.nm, ' ', '  ') END,
  CASE (g.i - 1) / 120 % 4 WHEN 1 THEN upper(n.em) WHEN 3 THEN n.em || ' ' ELSE n.em END,
  it.csv, it.total,
  (ARRAY['PAID','PAID','PAID','PAID','paid','paid','Paid ','PENDING','PENDING','pending'])[g.i % 10 + 1],
  CASE WHEN g.i % 6 = 0 THEN 'Y' ELSE 'N' END,
  timestamp '2026-01-01 08:00' + g.i * interval '37 minutes'
FROM generate_series(1, 1200) g(i)
CROSS JOIN LATERAL (SELECT CASE WHEN g.i > 1197 THEN g.i - 1077 ELSE (g.i - 1) * 13 % 120 + 1 END AS k) c
CROSS JOIN LATERAL (
  SELECT (ARRAY['Budi','Sari','Agus','Dewi','Made','Wayan','Putu','Ayu','Rina','Joko'])[c.k % 10 + 1] || ' ' ||
         (ARRAY['Santoso','Wijaya','Pratama','Lestari','Saputra','Hidayat','Kusuma','Nugroho','Utami','Wibowo','Susanto','Permata','Gunawan'])[c.k / 10 + 1] AS nm,
         'user' || c.k || '@mail.test' AS em) n
CROSS JOIN LATERAL (
  SELECT string_agg(p.item_name, CASE WHEN g.i % 4 = 1 THEN ', ' ELSE ',' END ORDER BY s.j) AS csv,
         sum(p.price::float8) AS total
  FROM generate_series(0, g.i % 4) s(j)
  JOIN (SELECT item_name, price, row_number() OVER (ORDER BY item_name) - 1 AS r FROM price_list_legacy) p
    ON p.r = (g.i * 7 + s.j * s.j * 3) % 8) it;
ANALYZE orders_legacy;
EOF
```
Lalu definisikan jalan pintas `pm` (ketik ulang di tiap terminal baru) dan muat data:
```
pm() { docker compose exec -T db psql -U idp -d idpmodel -v ON_ERROR_STOP=1 "$@"; }
pm -f /sql/legacy.sql
pm -c "SELECT count(*) FROM orders_legacy"
```
Hasil: `1200`. Data ini deterministik, tanpa `random()` dan `now()`. Muat ulang
`legacy.sql` kapan saja untuk mengembalikan tabel legacy ke keadaan awal.
Untuk sesi interaktif: `docker compose exec db psql -U idp -d idpmodel`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-normalisasi.md`, `k2-tipe-data.md`, `k3-constraint.md`, `k4-denormalisasi.md`, `k5-index-fk.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim finance menarik laporan "pendapatan order PAID bulan ini" dan angkanya
kurang dari yang dikirim bank. Ternyata sebagian order tersimpan sebagai
`paid` huruf kecil. Di tempat lain, pelanggan yang sama muncul dengan tiga
ejaan nama dan dua alamat email, jadi "total belanja per pelanggan" terpecah.
Total order juga disimpan sebagai angka pecahan biner yang tidak bisa
dibandingkan dengan `=`. Tidak satu pun tabel ini ditolak database. Semuanya
masuk dengan rapi dan salah.

**Pertanyaan pemantik:** kalau database bisa menolak data yang salah di pintu
masuk, kenapa kita membiarkan aplikasi dan laporan yang membersihkannya
berulang kali? Dan kalau kamu menyalin nama pelanggan ke tabel order "supaya
laporan cepat", apa yang kamu janjikan pada diri sendiri?

## Gambaran besar

```
  orders_legacy (satu tabel, penuh anomali)
     │  K1 normalisasi: pecah menurut siapa menentukan apa
     ▼
  customers ◄── orders ──► order_items ──► products
     │             │             │
     K2 tipe data  K3 constraint K4 snapshot + total
     (NUMERIC, BIGINT, TIMESTAMPTZ)  (denormalisasi terkendali)
                   K5 [S] index di sisi FK
```

Urutannya: pahami dulu kenapa skema lama menyakitkan (K1), pilih tipe yang
tepat (K2), pasang penjaga di pintu masuk (K3), baru pertimbangkan menyalin
data dengan sengaja (K4). Denormalisasi tanpa tiga langkah pertama hanyalah
kekacauan yang lebih cepat.

## Catatan mentor
TODO(mentor): cerita insiden nyata (status huruf kecil di laporan, selisih
sen di rekonsiliasi, atau kolom `customer_name` yang basi).

## Rujukan
- Dokumentasi PostgreSQL: bab Data Types (numeric, date/time, boolean) dan bab
  Constraints. TODO(verify): URL
- Dokumentasi PostgreSQL: `string_to_table` dan `ALTER TABLE ... ALTER COLUMN TYPE`.
  TODO(verify): URL
