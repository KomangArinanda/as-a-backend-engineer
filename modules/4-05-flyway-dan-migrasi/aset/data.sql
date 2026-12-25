-- Data "produksi" kecil untuk lab, diisi sesudah V1. Bukan migrasi.
-- total_amount sengaja 0: nanti diisi backfill.
INSERT INTO customers (email, full_name)
SELECT 'pelanggan' || g || '@mail.test', 'Pelanggan ' || g FROM generate_series(1, 10) g;

INSERT INTO orders (order_no, customer_id, status, total_amount, created_at)
SELECT 'ORD-' || lpad(g::text, 4, '0'), 1 + (g % 10),
       CASE WHEN g % 3 = 0 THEN 'PAID' ELSE 'PENDING' END,
       0, timestamptz '2026-01-01 08:00+07' + g * interval '1 day'
FROM generate_series(1, 50) g;

INSERT INTO order_items (order_id, product_name, quantity, unit_price)
SELECT o.id, 'Produk ' || n, 1 + (o.id + n) % 3, 10000 * n
FROM orders o, generate_series(1, 4) n
WHERE n <= 1 + (o.id % 4);
