# Review hasil

Dijalankan pada folder `~/labs/db` (laptop atau VPS). Semua perintah hanya
membaca. Database harus jalan dan `pm` terdefinisi. Tambahkan jalan pintas
untuk keluaran ringkas (`-At` mencetak tanpa hiasan, kolom dipisah `|`):

```
pq() { docker compose exec -T db psql -U idp -d idpmodel -At "$@"; }
```

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls sql/skema.sql sql/migrasi.sql TEMUAN.md HASIL.md` | Keempat nama tercetak, tanpa `No such file` |
| Temuan cukup | `grep -c '^## ' TEMUAN.md` | 6 atau lebih (satu bagian `##` per temuan) |
| Empat tabel 3NF ada, legacy tetap | `pq -c "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_name = ANY (ARRAY['customers','products','orders','order_items','orders_legacy'])"` | `5` |
| Order tidak hilang | `pq -c "SELECT (SELECT count(*) FROM orders), (SELECT count(*) FROM orders_legacy)"` | `1200\|1200` |
| Pelanggan, produk, item | `pq -c "SELECT (SELECT count(*) FROM customers), (SELECT count(*) FROM products), (SELECT count(*) FROM order_items), (SELECT sum(quantity) FROM order_items)"` | `123\|8\|2700\|3000` |
| Status bersih | `pq -c "SELECT status, count(*) FROM orders GROUP BY 1 ORDER BY 1"` | `PAID\|840` lalu `PENDING\|360` |
| Email dan nama bersih | `pq -c "SELECT count(*) FROM customers WHERE email <> lower(btrim(email)) OR full_name <> initcap(regexp_replace(btrim(full_name), '\s+', ' ', 'g'))"` | `0` |
| Nama dari order terbaru | `pq -c "SELECT full_name FROM customers WHERE email = 'user1@mail.test'"` | `Sari Santoso` |
| Total per pelanggan sama | `pq -c "SELECT count(*) FROM (SELECT lower(btrim(customer_email)) AS e, sum(total_amount::numeric) AS t FROM orders_legacy GROUP BY 1) a FULL JOIN (SELECT c.email AS e, sum(o.total_amount) AS t FROM orders o JOIN customers c ON c.id = o.customer_id GROUP BY 1) b ON a.e = b.e WHERE a.e IS NULL OR b.e IS NULL OR abs(a.t - b.t) > 0.01"` | `0` |
| Total seluruhnya | `pq -c "SELECT sum(total_amount) FROM orders"` | `50550772.50` |
| Total sama dengan jumlah item | `pq -c "SELECT count(*) FROM orders o WHERE total_amount <> (SELECT sum(quantity * unit_price) FROM order_items i WHERE i.order_id = o.id)"` | `0` |
| Snapshot harga | `pq -c "SELECT count(*) FROM order_items i JOIN products p ON p.id = i.product_id WHERE i.unit_price <> p.price"` | `0` (harga saat migrasi sama dengan katalog) |
| Boolean dan waktu benar | `pq -c "SELECT count(*) FILTER (WHERE is_express), min(created_at AT TIME ZONE 'Asia/Jakarta'), max(created_at AT TIME ZONE 'Asia/Jakarta') FROM orders"` | `200\|2026-01-01 08:37:00\|2026-02-01 04:00:00` |
| Tipe data | `pq -c "SELECT concat(table_name, '.', column_name, '=', data_type) FROM information_schema.columns WHERE (table_name, column_name) IN (('orders','total_amount'),('orders','created_at'),('orders','is_express'),('customers','id'),('order_items','unit_price')) ORDER BY 1"` | `customers.id=bigint`, `order_items.unit_price=numeric`, `orders.created_at=timestamp with time zone`, `orders.is_express=boolean`, `orders.total_amount=numeric` |
| Presisi uang | `pq -c "SELECT numeric_precision, numeric_scale FROM information_schema.columns WHERE table_name = 'orders' AND column_name = 'total_amount'"` | `15\|2` |
| VARCHAR terukur | `pq -c "SELECT character_maximum_length FROM information_schema.columns WHERE table_name = 'customers' AND column_name = 'email'"` | Sebuah angka (referensi: `128`), bukan kosong |
| Semua kolom NOT NULL | `pq -c "SELECT count(*) FROM information_schema.columns WHERE table_schema = 'public' AND table_name = ANY (ARRAY['customers','products','orders','order_items']) AND is_nullable = 'YES'"` | `0` |
| UNIQUE email dan order_no | `pq -c "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE contype = 'u' AND conrelid = ANY (ARRAY['customers'::regclass, 'orders'::regclass]) ORDER BY 1"` | `UNIQUE (email)` lalu `UNIQUE (order_no)` |
| CHECK status | `pq -c "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conrelid = 'orders'::regclass AND contype = 'c' AND pg_get_constraintdef(oid) ILIKE '%status%'"` | Satu baris `CHECK`, hanya menyebut `'PENDING'` dan `'PAID'` |
| CHECK quantity | `pq -c "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conrelid = 'order_items'::regclass AND contype = 'c' AND pg_get_constraintdef(oid) ILIKE '%quantity%'"` | `CHECK ((quantity > 0))` |
| Satu produk sekali per order | `pq -c "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conrelid = 'order_items'::regclass AND contype = 'u'"` | `UNIQUE (order_id, product_id)` |
| Foreign key lengkap | `pq -c "SELECT count(*) FROM pg_constraint WHERE contype = 'f' AND convalidated AND conrelid = ANY (ARRAY['orders'::regclass, 'order_items'::regclass])"` | `3` |
| Item ikut order dihapus | `pq -c "SELECT confdeltype FROM pg_constraint WHERE contype = 'f' AND conrelid = 'order_items'::regclass AND confrelid = 'orders'::regclass"` | `c` (CASCADE) |
| Index sisi FK | `pq -c "SELECT count(*) FROM pg_indexes WHERE schemaname = 'public' AND tablename = ANY (ARRAY['orders','order_items']) AND (indexdef ILIKE '%(customer_id)%' OR indexdef ILIKE '%(product_id)%')"` | `2` |
| Migrasi satu transaksi | `grep -ci '^begin' sql/migrasi.sql; grep -ci '^commit' sql/migrasi.sql` | `1` lalu `1` |
| Migrasi hanya INSERT, memecah CSV | `grep -ci -e '^ *update' -e '^ *delete' -e '^ *drop' -e '^ *truncate' sql/migrasi.sql; grep -ci -e string_to_table -e unnest sql/migrasi.sql` | `0` lalu 1 atau lebih |

## Catatan untuk mentor
- Uji perilaku (menulis, tidak masuk tabel di atas): minta mentee menjalankan
  satu `INSERT` ber-status `'paid'`, satu ber-`quantity` 0, satu email kembar,
  dan satu `customer_id` tidak ada. Keempatnya harus ditolak. Nomor `id` akan
  loncat (sequence tidak dibatalkan), itu wajar.
- Jumlah pelanggan 123 dengan aturan email `lower(btrim(...))`. Kalau mentee
  mendapat 363, ia belum membersihkan email. Kalau 120, ia melewatkan tiga
  pelanggan yang hanya punya satu order (cek `INNER JOIN` yang menjatuhkan).
- Nama constraint boleh berbeda dari referensi. Yang dinilai: ada dan benar.
- Baca `TEMUAN.md`: butir normalisasi (data pelanggan berulang, CSV), tipe
  data (FLOAT, `char(1)`, `timestamp`), dan constraint (tanpa PK/UNIQUE/CHECK
  selain `order_id`). Bukti harus berupa hasil perintah, bukan klaim.
- Baca `HASIL.md`: apakah mentee menyebut `order_items` sebagai sumber
  kebenaran `total_amount` dan satu hal yang masih lolos (misal: email
  `salah@mail.test`, harga negatif yang dihalangi, nama pelanggan keliru).
