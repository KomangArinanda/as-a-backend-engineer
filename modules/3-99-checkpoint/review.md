# Review hasil

Dijalankan pada folder `~/labs/db` (laptop atau VPS) setelah mentee selesai. Semua
perintah hanya membaca (query pada `idpcheck` lewat `psql` dan `EXPLAIN` tanpa
`ANALYZE` kecuali bila disebut). Database harus jalan. Fungsi `xq` menjalankan
`sql/<nama>.sql` mentee dengan variabel `jam` dan `batas` terisi. Muat dulu:

```
source sql/uji.sh
Q() { docker compose exec -T db psql -U idp -d idpcheck -At -c "$1"; }
isi() { xq "$1" "" -At | grep -c "$2"; }
ada() { xq "$1" "EXPLAIN (COSTS OFF)" -At | grep -c "$2"; }
sama() { diff <(xq "$1" "" -At) <(Q "$2") > /dev/null && echo sama || echo beda; }
taksir() { Q "EXPLAIN SELECT 1 FROM transactions WHERE status = '$1'" | grep -o 'rows=[0-9]*' | head -1 | cut -d= -f2 | awk '{print ($1 > 200000)}'; }
nl() { { echo "EXPLAIN (COSTS OFF)"; cat sql/lama/expired.sql; } | pc -At | grep -c "Nested Loop"; }
```

Kolom pertama menunjuk temuan (T1 skema, T2 laporan lambat, T3 estimasi basi,
T4 ranking dan hierarki, T5 flash sale, T6 index). Tiap angka di bawah
**deterministik** untuk seed `transactions` dari 3-01 dan `siapkan.sh` apa
adanya, kecuali yang tertulis "atau lebih". Kalau seed mentee berbeda, hitungan
`transactions` dan hasil `q_jam` dan `q_merchant` bergeser: pakai kolom
"sama" (bandingkan dengan query pembanding), bukan angka mutlak.

| Temuan | Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|---|
| - | Berkas lengkap | `ls INSIDEN.md sql/perbaikan.sql sql/q_jam.sql sql/q_merchant.sql sql/q_top3.sql sql/q_grup.sql sql/beli_fix.sql \| wc -l \| tr -d ' '` | `7` |
| T1 | Tipe uang dan waktu | `Q "SELECT concat(column_name, '=', data_type) FROM information_schema.columns WHERE table_name = 'payouts' AND column_name IN ('amount', 'paid_at') ORDER BY 1"` | `amount=numeric` lalu `paid_at=timestamp with time zone` |
| T1 | Skala uang dua desimal | `Q "SELECT numeric_scale FROM information_schema.columns WHERE table_name = 'payouts' AND column_name = 'amount'"` | `2` |
| T1 | Kolom inti NOT NULL | `Q "SELECT count(*) FROM information_schema.columns WHERE table_name = 'payouts' AND column_name IN ('merchant_id', 'period', 'amount', 'status') AND is_nullable = 'YES'"` | `0` |
| T1 | Satu pencairan per merchant per periode | `Q "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conrelid = 'payouts'::regclass AND contype = 'u'"` | `UNIQUE (merchant_id, period)` |
| T1 | CHECK status dan jumlah | `Q "SELECT count(*) FROM pg_constraint WHERE conrelid = 'payouts'::regclass AND contype = 'c' AND convalidated AND pg_get_constraintdef(oid) ~ '(status\|amount)'"` | `2` |
| T1 | FK ke merchants | `Q "SELECT count(*) FROM pg_constraint WHERE conrelid = 'payouts'::regclass AND contype = 'f' AND convalidated"` | `1` |
| T1 | Tidak ada baris kembar | `Q "SELECT count(*) \|\| '\|' \|\| count(DISTINCT (merchant_id, period)) FROM payouts"` | `400\|400` |
| T1 | Status bersih | `Q "SELECT string_agg(status \|\| '=' \|\| n, ' ' ORDER BY status) FROM (SELECT status, count(*) n FROM payouts GROUP BY 1) s"` | `FAILED=40 PAID=280 PENDING=80` |
| T1 | Total pencairan | `Q "SELECT sum(amount) FROM payouts"` | `602079796.00` |
| T1 | Jam WIB menjadi UTC | `Q "SELECT paid_at AT TIME ZONE 'UTC' FROM payouts WHERE id = 1"` | `2026-08-05 03:00:00` |
| T2 | Laporan jam tanpa Seq Scan | `ada q_jam 'Seq Scan on transactions'` | `0` |
| T2 | Laporan jam hasilnya benar | `sama q_jam "SELECT count(*) \|\| '\|' \|\| sum(amount) FROM transactions WHERE created_at >= (SELECT date_trunc('hour', max(created_at)) - interval '1 hour' FROM transactions) AND created_at < (SELECT date_trunc('hour', max(created_at)) FROM transactions) AND status = 'COMPLETED'"` | `sama` |
| T2 | Ringkasan merchant tanpa Seq Scan | `ada q_merchant 'Seq Scan on transactions'` | `0` |
| T2 | Ringkasan merchant memakai index berawalan merchant_id | `ada q_merchant 'Index Cond: ((merchant_id'` | 1 atau lebih |
| T2 | Ringkasan merchant hasilnya benar | `sama q_merchant "SELECT count(*) \|\| '\|' \|\| sum(amount) FROM transactions WHERE merchant_id = 77 AND created_at >= (SELECT max(created_at) - interval '30 days' FROM transactions)"` | `sama` |
| T3 | Autovacuum tidak lagi dimatikan | `Q "SELECT reloptions IS NULL FROM pg_class WHERE relname = 'transactions'"` | `t` |
| T3 | Estimasi EXPIRED mendekati nyata | `taksir EXPIRED` | `1` |
| T3 | Dashboard kadaluarsa tanpa Nested Loop | `nl` | `0` |
| T3 | Data tidak dihapus | `Q "SELECT count(*) \|\| '\|' \|\| count(*) FILTER (WHERE status = 'EXPIRED') FROM transactions"` | `2300000\|300000` |
| T4 | Top 3 per wilayah: jumlah baris | `isi q_top3 .` | `16` |
| T4 | Seri di JAWA ikut semua | `isi q_top3 '^JAWA'` | `4` |
| T4 | Query top 3 memakai RANK | `grep -ciE 'rank\(\)' sql/q_top3.sql` | 1 atau lebih |
| T4 | Pohon grup 3 terhitung | `xq q_grup '' -At` | `15\|242\|3149475000.00` |
| T4 | Query grup punya proteksi siklus | `grep -ciE 'cycle\|depth\|path\|jalur' sql/q_grup.sql` | 1 atau lebih |
| T4 | Satu akar, tanpa siklus | `Q "WITH RECURSIVE t AS (SELECT id FROM merchant_groups WHERE parent_id IS NULL UNION ALL SELECT g.id FROM merchant_groups g JOIN t ON g.parent_id = t.id) CYCLE id SET c USING p SELECT count(*) FILTER (WHERE c) \|\| '\|' \|\| count(DISTINCT id) FROM t"` | `0\|31` |
| T4 | CHECK induk bukan diri sendiri | `Q "SELECT count(*) FROM pg_constraint WHERE conrelid = 'merchant_groups'::regclass AND contype = 'c' AND convalidated"` | 1 atau lebih |
| T5 | Stok SNEAKER nol | `Q "SELECT stock FROM flash_items WHERE id = 1"` | `0` |
| T5 | Order sah SNEAKER tepat 100 | `Q "SELECT coalesce(sum(qty), 0) FROM flash_orders WHERE item_id = 1 AND status = 'OK'"` | `100` |
| T5 | Pembeli ke-101 sampai 120 dibatalkan | `Q "SELECT count(*) FROM flash_orders WHERE item_id = 1 AND status = 'OK' AND id > 100"` | `0` |
| T5 | Jejak order tidak dihapus | `Q "SELECT count(*) FROM flash_orders WHERE item_id = 1"` | `120` |
| T5 | Invarian stok + order sah = 100 | `Q "SELECT count(*) FROM flash_items i WHERE i.stock + coalesce((SELECT sum(qty) FROM flash_orders o WHERE o.item_id = i.id AND o.status = 'OK'), 0) <> 100"` | `0` |
| T5 | CHECK stok tidak negatif | `Q "SELECT count(*) FROM pg_constraint WHERE conrelid = 'flash_items'::regclass AND contype = 'c' AND convalidated AND pg_get_constraintdef(oid) ~ 'stock'"` | `1` |
| T5 | Skrip beli_fix memakai pengaman | `grep -ciE 'stock >= \|for update\|version = ' sql/beli_fix.sql` | 1 atau lebih |
| T5 | Tidak ada sesi idle in transaction | `Q "SELECT count(*) FROM pg_stat_activity WHERE datname = 'idpcheck' AND state LIKE 'idle in transaction%'"` | `0` |
| T5 | Tidak ada lock menunggu | `Q "SELECT count(*) FROM pg_locks WHERE NOT granted"` | `0` |
| T6 | Tidak ada index INVALID | `Q "SELECT count(*) FROM pg_index WHERE NOT indisvalid"` | `0` |
| T6 | Tidak ada index di amount | `Q "SELECT count(*) FROM pg_indexes WHERE tablename = 'transactions' AND indexdef ~ '\(amount\)'"` | `0` |
| T6 | Index berawalan user_id tidak kembar | `Q "SELECT count(*) FROM pg_indexes WHERE tablename = 'transactions' AND indexdef ~ '\(user_id'"` | 0 atau 1 |
| T6 | Index merchant_id lalu created_at ada | `Q "SELECT count(*) FROM pg_indexes WHERE tablename = 'transactions' AND indexdef ~ '\(merchant_id, created_at'"` | 1 atau lebih |
| T6 | Index urutan salah sudah hilang | `Q "SELECT count(*) FROM pg_indexes WHERE tablename = 'transactions' AND indexdef ~ '\(created_at, merchant_id'"` | `0` |
| T6 | Index tambahan paling banyak empat | `Q "SELECT count(*) <= 4 FROM pg_indexes WHERE tablename = 'transactions' AND indexname <> 'transactions_pkey'"` | `t` |
| - | INSIDEN.md punya empat bagian | `grep -cE '^## (Ringkasan\|Kronologi\|Temuan\|ADR)' INSIDEN.md` | `4` |
| - | Enam temuan atau lebih | `grep -c '^### T[0-9]' INSIDEN.md` | 6 atau lebih |
| - | Tiap temuan berlabel | `for w in 'Bukti:' 'Akar masalah:' 'Perbaikan:' 'Pencegahan:'; do grep -c "$w" INSIDEN.md; done` | Empat angka, masing-masing 6 atau lebih |
| - | perbaikan.sql memuat jenis perbaikan | `for w in ANALYZE 'CREATE INDEX' 'DROP INDEX' UNIQUE CHECK; do grep -ci "$w" sql/perbaikan.sql; done` | Lima angka, masing-masing 1 atau lebih |

## Kunci temuan (hanya mentor)
Jangan tunjukkan sebelum mentee selesai. Angka di bawah dari `siapkan.sh` apa adanya.
- **T1 Skema `payouts`** (3-02). `amount double precision` (`sum` per periode berekor
  `...49999994`), `paid_at` tanpa zona (WIB tersimpan seolah UTC), 12 baris kembar
  (merchant kelipatan 8, periode 2026-11), enam ejaan status (`PAID`, `paid`, `Paid `,
  `PENDING`, `pending`, `FAILED`), tanpa `NOT NULL`, `UNIQUE`, `CHECK`, `FK`. Acuan:
  hapus kembaran (simpan `id` terkecil), `upper(btrim(status))`, `numeric(15,2)` lewat
  `USING round(amount::numeric, 2)`, `timestamptz` lewat `AT TIME ZONE 'Asia/Jakarta'`
  **dengan penjaga tipe supaya idempoten**, lalu `NOT NULL`, `UNIQUE (merchant_id,
  period)`, dua `CHECK`, `FK`. Hasil: 400 baris, total `602079796.00`.
- **T2 Laporan lambat** (3-03 sampai 3-05). `lama/jam.sql` memakai `date_trunc('hour',
  created_at) = ...`: fungsi pada kolom, `Seq Scan`, kurang lebih 2,3 juta baris dibuang.
  Acuan: rentang setengah terbuka memakai `idx_trx_created`. `lama/merchant.sql`
  jatuh ke `Bitmap Index Scan` pada `(created_at, merchant_id)`: range di depan,
  equality di belakang. Acuan: `(merchant_id, created_at)`.
- **T3 Estimasi basi** (3-03 K5). Backfill 300.000 baris `EXPIRED` dengan
  `autovacuum_enabled=false` dan tanpa `ANALYZE`: planner menaksir `rows=1`, memilih
  `Nested Loop` ke `merchant_monthly` tanpa index (`Rows Removed by Join Filter` kurang
  lebih 149,7 juta), kurang lebih 10 detik. Acuan: `ANALYZE transactions` dan
  `RESET (autovacuum_enabled)`. Jebakan: menambah index untuk "mempercepat" tidak
  menyentuh akarnya. Kurang lebih 90 ms sesudahnya.
- **T4 Ranking dan hierarki** (3-06). `ROW_NUMBER` menjatuhkan merchant 40 yang seri
  97.500.000 dengan merchant 30 di JAWA. Acuan: `RANK()` (16 baris) atau
  `DENSE_RANK()`, plus keputusan bisnis tertulis tentang seri. `merchant_groups`:
  `parent_id` grup 1 diubah ke 7, siklus `1 > 3 > 7 > 1`, `UNION ALL` tak berhenti.
  Acuan: `parent_id = NULL` untuk grup 1 (akar yang tertulis di nama dan
  strukturnya), `CHECK (parent_id IS DISTINCT FROM id)`, `FK`, dan `CYCLE` di query
  (`CHECK` tidak mencegah siklus panjang: sebutkan di pencegahan). Hasil `15|242|3149475000.00`.
- **T5 Flash sale** (3-07). Satu instance aplikasi menahan `UPDATE flash_items ... WHERE
  id = 2` dalam transaksi terbuka (`idle in transaction`): `flash` dan `ADD CONSTRAINT`
  menunggu. `lama/beli.sql` adalah baca-hitung-tulis: SNEAKER 120 order, stok `-20`.
  Acuan: periksa sesi (`query`, `xact_start`) baru dimatikan, `UPDATE ... WHERE stock >=
  :qty` dengan `ROW_COUNT`, batalkan order ke-101 sampai 120 (status, tanpa hapus),
  stok 0, lalu `CHECK (stock >= 0)` (gagal selama masih ada `-20`).
- **T6 Index** (3-05). `idx_trx_code` INVALID tapi tetap dirawat tiap tulis,
  `idx_trx_amount` tidak ada yang memakai, `idx_trx_user` dan `idx_trx_user_created`
  berawalan sama, `idx_trx_created_merchant` urutan salah. Total index 391 MB dibanding
  tabel 229 MB. Acuan akhir: primary key, `idx_trx_created`, `idx_trx_user_created`,
  `idx_trx_merchant_created`. Mentee boleh memilih set lain bila beralasan dan lolos poin T6.

## Uji ulang (menulis, hanya di database lab)
Buktikan `perbaikan.sql` mentee bisa diulang. Ini mengubah `idpcheck`, jadi
jalankan sesudah pemeriksaan di atas:
```
bash sql/siapkan.sh
pc -At -c "SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = 'idpcheck' AND state LIKE 'idle in transaction%'"
pc -f /sql/perbaikan.sql
pc -f /sql/perbaikan.sql
```
Keduanya tanpa `ERROR` (`NOTICE` boleh). Lalu jalankan ulang tabel di atas: harus lolos.
Kalau `perbaikan.sql` mentee sendiri mematikan sesi, itu boleh dengan penjaga yang
jelas. Kalau ia menggeser jam tanpa penjaga tipe, jalan kedua mengubah `paid_at`: temuan.

## Catatan untuk mentor
- `grep` dan hitungan hanya memeriksa keadaan. Buka `INSIDEN.md`: tiap temuan punya bukti
  berupa hasil perintah (bukan klaim), perbaikan menyentuh akar, dan pencegahan masuk
  akal. Tanya: "Dari temuan ini, mana yang bisa muncul lagi tanpa ada yang tahu?"
- Pada kondisi awal, hampir semua baris T1, T3, T4 (grup), T5, dan T6 gagal. Baris T2
  gagal sampai mentee menulis `q_jam.sql` dan `q_merchant.sql`. Itu titik periksa wajar.
- Nama constraint dan index boleh berbeda. Yang dinilai: ada dan benar.
- Kalau seed `transactions` mentee berbeda dari 3-01, tabel `payouts`, `merchant_*`,
  dan flash tidak berubah (dibangun dari rumus), hanya hitungan `transactions` bergeser.
