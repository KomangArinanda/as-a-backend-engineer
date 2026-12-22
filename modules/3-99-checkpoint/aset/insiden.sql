-- Keadaan layanan transaksi pada pagi insiden. Dijalankan oleh siapkan.sh.
-- Jangan dibaca sebelum kamu selesai: ini kunci jawaban, bukan petunjuk.
\set ON_ERROR_STOP on
SET client_min_messages = warning;

-- Layanan memulai dari transactions yang hanya punya primary key.
DO $$
DECLARE r record;
BEGIN
  FOR r IN SELECT indexrelid::regclass AS i FROM pg_index
           WHERE indrelid = 'transactions'::regclass AND NOT indisprimary
  LOOP EXECUTE 'DROP INDEX ' || r.i; END LOOP;
END $$;
DROP TABLE IF EXISTS payouts, merchant_monthly, merchants, merchant_groups, flash_orders, flash_items CASCADE;

-- Backfill 300.000 transaksi EXPIRED, autovacuum dimatikan "sementara", ANALYZE lupa.
ALTER TABLE transactions SET (autovacuum_enabled = false);
DELETE FROM transactions WHERE status = 'EXPIRED';
SELECT setseed(0.7) \g /dev/null
INSERT INTO transactions (id, trx_code, user_id, merchant_id, payment_method, amount, status, created_at)
SELECT mx + n, 'TRX' || lpad((mx + n)::text, 10, '0'),
       1 + floor(r_user * 50000)::bigint, 1 + floor(r_merchant * 500)::bigint,
       CASE WHEN r_pay < 0.5 THEN 'QRIS' ELSE 'VA_BCA' END,
       round((1000 + r_amount * 499000)::numeric, 2), 'EXPIRED', mt - r_time * interval '30 days'
FROM (SELECT n, random() AS r_user, random() AS r_merchant, random() AS r_pay,
             random() AS r_amount, random() AS r_time,
             (SELECT max(id) FROM transactions) AS mx, (SELECT max(created_at) FROM transactions) AS mt
      FROM generate_series(1, 300000) AS n) AS g;
SELECT setval(pg_get_serial_sequence('transactions', 'id'), max(id)) FROM transactions \gset

-- Index warisan release-release sebelumnya.
CREATE INDEX idx_trx_created ON transactions (created_at);
CREATE INDEX idx_trx_created_merchant ON transactions (created_at, merchant_id);
CREATE INDEX idx_trx_user ON transactions (user_id);
CREATE INDEX idx_trx_user_created ON transactions (user_id, created_at);
CREATE INDEX idx_trx_amount ON transactions (amount);
-- Migrasi `CREATE INDEX CONCURRENTLY` yang gagal di fase akhir: index tetap dirawat tiap tulis, tetapi INVALID.
CREATE INDEX idx_trx_code ON transactions (trx_code);
UPDATE pg_index SET indisvalid = false WHERE indexrelid = 'idx_trx_code'::regclass;

-- Tabel kecil layanan.
CREATE TABLE merchant_groups (id integer PRIMARY KEY, name text NOT NULL, parent_id integer);
INSERT INTO merchant_groups
SELECT g, CASE g WHEN 1 THEN 'Semua Merchant' WHEN 2 THEN 'Barat' WHEN 3 THEN 'Timur'
                 WHEN 4 THEN 'Barat Retail' WHEN 5 THEN 'Barat Online'
                 WHEN 6 THEN 'Timur Retail' WHEN 7 THEN 'Timur Online' ELSE 'Grup ' || g END,
       CASE WHEN g = 1 THEN NULL ELSE g / 2 END
FROM generate_series(1, 31) g;
UPDATE merchant_groups SET parent_id = 7 WHERE id = 1;  -- "pindahkan induk" lewat panel admin

CREATE TABLE merchants (id integer PRIMARY KEY, name text NOT NULL, region text NOT NULL, group_id integer NOT NULL);
INSERT INTO merchants
SELECT g, 'Merchant ' || g, (ARRAY['JAWA','SUMATERA','KALIMANTAN','SULAWESI','BALI'])[1 + g % 5], 1 + (g * 7) % 31
FROM generate_series(1, 500) g;

CREATE TABLE merchant_monthly (merchant_id integer NOT NULL, period date NOT NULL, total_sales numeric(15,2) NOT NULL);
INSERT INTO merchant_monthly
SELECT g, DATE '2026-11-01', (((g::bigint * 7919) % 997) + 1) * 25000 FROM generate_series(1, 500) g;
UPDATE merchant_monthly SET total_sales = CASE merchant_id WHEN 10 THEN 99000000 WHEN 20 THEN 98000000
                                          ELSE 97500000 END
 WHERE merchant_id IN (10, 20, 30, 40);

CREATE TABLE payouts (id serial PRIMARY KEY, merchant_id integer, period varchar(7), amount double precision,
                      status varchar(20), paid_at timestamp);
INSERT INTO payouts (merchant_id, period, amount, status, paid_at)
SELECT m, p, (100000000 + ((m::bigint * 1000003 + pn * 7919) % 3900000000)) / 100.0,
       CASE (m * 3 + pn) % 10 WHEN 0 THEN 'paid' WHEN 1 THEN 'Paid ' WHEN 2 THEN 'pending'
            WHEN 3 THEN 'PENDING' WHEN 4 THEN 'FAILED' ELSE 'PAID' END,
       (p || '-05 10:00')::timestamp
FROM generate_series(1, 100) m,
     (VALUES ('2026-08', 1), ('2026-09', 2), ('2026-10', 3), ('2026-11', 4)) v(p, pn)
ORDER BY p, m;
-- pekerjaan pencairan dijalankan dua kali untuk periode terakhir: 12 baris kembar
INSERT INTO payouts (merchant_id, period, amount, status, paid_at)
SELECT merchant_id, period, amount, status, paid_at + interval '2 hours'
FROM payouts WHERE period = '2026-11' AND merchant_id % 8 = 0 ORDER BY id;

CREATE TABLE flash_items (id integer PRIMARY KEY, sku text NOT NULL, stock integer NOT NULL);
CREATE TABLE flash_orders (id bigserial PRIMARY KEY, item_id integer NOT NULL, buyer text NOT NULL,
                           qty integer NOT NULL, status text NOT NULL DEFAULT 'OK',
                           created_at timestamptz NOT NULL DEFAULT now());
INSERT INTO flash_items VALUES (1, 'SNEAKER-LTD', -20), (2, 'HOODIE-LTD', 100);
INSERT INTO flash_orders (item_id, buyer, qty, created_at)
SELECT 1, 'u' || lpad(g::text, 3, '0'), 1, TIMESTAMPTZ '2026-12-01 09:00:00+07' + g * interval '1 second'
FROM generate_series(1, 120) g;

-- Lalu lintas normal: kebiasaan query yang tercatat di statistik.
SELECT pg_stat_reset() \g /dev/null
DO $$
BEGIN
  FOR i IN 1..20 LOOP
    PERFORM count(*) FROM transactions WHERE user_id = 1000 + i * 37;
  END LOOP;
  FOR i IN 1..10 LOOP
    PERFORM count(*) FROM transactions WHERE created_at >= now() - interval '1 hour' * i AND created_at < now();
  END LOOP;
END $$;
