-- Data deterministik: 10 pelanggan, 50 order, tiap order 1 sampai 4 item (125 item).
-- Aman dijalankan ulang: mengosongkan tabel dan mengembalikan id ke 1.
TRUNCATE order_items, orders, customers RESTART IDENTITY CASCADE;

INSERT INTO customers (email, full_name)
SELECT 'pelanggan' || g || '@mail.test', 'Pelanggan ' || g
FROM generate_series(1, 10) g;

INSERT INTO orders (order_no, customer_id, status, total_amount, created_at)
SELECT 'ORD-' || lpad(g::text, 4, '0'), 1 + (g % 10),
       CASE WHEN g % 3 = 0 THEN 'PAID' ELSE 'PENDING' END,
       0, timestamptz '2026-01-01 08:00+07' + g * interval '1 day'
FROM generate_series(1, 50) g;

INSERT INTO order_items (order_id, product_name, quantity, unit_price)
SELECT o.id,
       (ARRAY['Kopi Susu','Teh Tarik','Roti Bakar','Nasi Goreng','Mie Ayam'])[1 + (o.id + n) % 5],
       1 + (o.id + n) % 3,
       (ARRAY[18000,12000,15500,28000,22000])[1 + (o.id + n) % 5]
FROM orders o, generate_series(1, 4) n
WHERE n <= 1 + (o.id % 4);

UPDATE orders o SET total_amount =
  (SELECT sum(quantity * unit_price) FROM order_items i WHERE i.order_id = o.id);
