-- Mengembalikan data LAB ke keadaan awal. Baris shedlock tidak dihapus, hanya dibuat kedaluwarsa.
TRUNCATE notifications, orders, products;
INSERT INTO products VALUES (1, 1000);
-- 1..200 NEW kedaluwarsa, 201..250 NEW belum, 251..300 PAID
INSERT INTO orders (id, product_id, qty, status, expires_at)
SELECT i, 1, 1,
       CASE WHEN i > 250 THEN 'PAID' ELSE 'NEW' END,
       CASE WHEN i BETWEEN 201 AND 250 THEN now() + interval '1 day' ELSE now() - interval '1 hour' END
FROM generate_series(1, 300) AS i;
UPDATE shedlock SET lock_until = timezone('utc', now()) - interval '1 second';
