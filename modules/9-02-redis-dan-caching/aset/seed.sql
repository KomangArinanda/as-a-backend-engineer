-- Data deterministik. Aman dijalankan ulang.
BEGIN;
DROP TABLE IF EXISTS penjualan, produk;
CREATE TABLE produk (
  id bigint PRIMARY KEY,
  nama text NOT NULL,
  harga numeric(12,2) NOT NULL CHECK (harga > 0)
);
-- Sengaja tanpa index pada produk_id: total terjual menjadi bacaan yang mahal.
CREATE TABLE penjualan (
  id bigint PRIMARY KEY,
  produk_id bigint NOT NULL REFERENCES produk,
  jumlah int NOT NULL
);
INSERT INTO produk SELECT g, 'Produk ' || g, 10000 + g * 100 FROM generate_series(1, 200) g;
INSERT INTO penjualan SELECT g, 1 + (g % 200), 1 + (g % 3) FROM generate_series(1, 100000) g;
COMMIT;
ANALYZE produk, penjualan;
