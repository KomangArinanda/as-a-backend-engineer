DROP TABLE IF EXISTS orders;
CREATE TABLE orders (
  id           BIGSERIAL PRIMARY KEY,
  pelanggan    VARCHAR(64)   NOT NULL,
  status       VARCHAR(16)   NOT NULL CHECK (status IN ('BARU','DIBAYAR','DIKIRIM','DIBATALKAN','GAGAL_BAYAR')),
  total_amount NUMERIC(15,2) NOT NULL,
  created_at   TIMESTAMPTZ   NOT NULL
);
INSERT INTO orders (pelanggan, status, total_amount, created_at) VALUES
  ('lama-baru',    'BARU',    100000, now() - interval '3 days'),
  ('segar-baru',   'BARU',    200000, now() - interval '5 minutes'),
  ('lama-dibayar', 'DIBAYAR', 300000, now() - interval '3 days');
