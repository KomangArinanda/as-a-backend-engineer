INSERT INTO customers (email, full_name, internal_note)
SELECT 'pelanggan' || g || '@mail.test', 'Pelanggan ' || g,
       'RAHASIA: skor risiko ' || (g % 5)
FROM generate_series(1, 20) g;

INSERT INTO stok (produk, harga, sisa) VALUES
    ('Kopi Susu', 18000, 100), ('Teh Tarik', 12000, 100), ('Roti Bakar', 15500, 100),
    ('Nasi Goreng', 28000, 100), ('Mie Ayam', 22000, 100);

INSERT INTO orders (order_no, customer_id, status, total_amount, created_at)
SELECT 'ORD-' || lpad(g::text, 5, '0'), 1 + (g - 1) % 20,
       CASE WHEN g % 3 = 0 THEN 'PAID' ELSE 'PENDING' END,
       0, timestamptz '2026-01-01 08:00+07' + g * interval '1 hour'
FROM generate_series(1, 200) g;

INSERT INTO order_items (order_id, product_name, quantity, unit_price)
SELECT o.id, s.produk, 1 + (o.id + n) % 3, s.harga
FROM orders o
CROSS JOIN generate_series(1, 3) n
JOIN (SELECT produk, harga, row_number() OVER (ORDER BY produk) AS urut FROM stok) s
  ON s.urut = 1 + (o.id + n) % 5
WHERE n <= 1 + (o.id % 3)
ORDER BY o.id, n;

UPDATE orders o
SET total_amount = s.total + CASE WHEN o.id <= 180 THEN 15000 ELSE 0 END
FROM (SELECT order_id, sum(quantity * unit_price) AS total FROM order_items GROUP BY order_id) s
WHERE s.order_id = o.id;
