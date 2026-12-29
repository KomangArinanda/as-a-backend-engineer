DROP TABLE IF EXISTS pesanan, produk;

CREATE TABLE produk (
  id INT PRIMARY KEY,
  nama TEXT NOT NULL,
  harga INT NOT NULL,
  deskripsi TEXT NOT NULL
);
INSERT INTO produk
SELECT i, 'Produk ' || i, 1000 + i * 10, repeat('Barang kebutuhan kuliah. ', 8)
FROM generate_series(1, 1000) AS i;

CREATE TABLE pesanan (
  id BIGSERIAL PRIMARY KEY,
  pelanggan_id INT NOT NULL,
  produk_id INT NOT NULL REFERENCES produk(id),
  jumlah INT NOT NULL,
  total INT NOT NULL,
  dibuat TIMESTAMPTZ NOT NULL
);
INSERT INTO pesanan (pelanggan_id, produk_id, jumlah, total, dibuat)
SELECT 1 + i % 5000, 1 + i % 1000, 1 + i % 3, 5000 + i % 900,
       TIMESTAMPTZ '2026-01-01' + i * INTERVAL '1 minute'
FROM generate_series(1, 100000) AS i;
CREATE INDEX pesanan_pelanggan ON pesanan (pelanggan_id);
ANALYZE;
