-- Data deterministik (tanpa random() dan now()), aman dijalankan ulang.
DROP TABLE IF EXISTS pesanan_doc, pesanan_item, pesanan, produk, pelanggan, toko CASCADE;

CREATE TABLE toko (id bigint PRIMARY KEY, nama text NOT NULL, kota text NOT NULL);
CREATE TABLE pelanggan (id bigint PRIMARY KEY, nama text NOT NULL);
CREATE TABLE produk (
  id      bigint PRIMARY KEY,
  toko_id bigint NOT NULL REFERENCES toko,
  nama    text NOT NULL,
  harga   numeric(12,2) NOT NULL CHECK (harga > 0),
  atribut jsonb NOT NULL DEFAULT '{}'
);
CREATE TABLE pesanan (
  id           bigint PRIMARY KEY,
  kode         text NOT NULL UNIQUE,
  pelanggan_id bigint NOT NULL REFERENCES pelanggan,
  toko_id      bigint NOT NULL REFERENCES toko,
  status       text NOT NULL CHECK (status IN ('PENDING', 'PAID')),
  dibuat_pada  timestamptz NOT NULL,
  total        numeric(15,2) NOT NULL
);
CREATE TABLE pesanan_item (
  pesanan_id   bigint NOT NULL REFERENCES pesanan ON DELETE CASCADE,
  baris        int NOT NULL,
  produk_id    bigint NOT NULL REFERENCES produk,
  jumlah       int NOT NULL CHECK (jumlah > 0),
  harga_satuan numeric(12,2) NOT NULL,
  PRIMARY KEY (pesanan_id, baris)
);

INSERT INTO toko
SELECT i, 'Toko ' || i, (ARRAY['Denpasar','Badung','Gianyar','Tabanan'])[i % 4 + 1]
FROM generate_series(1, 20) g(i);

INSERT INTO pelanggan SELECT i, 'Pelanggan ' || i FROM generate_series(1, 2000) g(i);

INSERT INTO produk
SELECT i, (i - 1) % 20 + 1,
  (ARRAY['Kopi','Teh','Roti','Kaos','Sepatu'])[i % 5 + 1] || ' Nomor ' || i,
  5000 + (i % 37) * 1000,
  CASE i % 5
    WHEN 0 THEN jsonb_build_object('berat_gram', 100 + i)
    WHEN 3 THEN jsonb_build_object('ukuran', 'L', 'warna', 'hitam')
    WHEN 4 THEN jsonb_build_object('nomor', 38 + i % 6)
    ELSE '{}'::jsonb
  END
FROM generate_series(1, 200) g(i);

-- Pesanan ke-i milik satu toko; semua item-nya produk toko tersebut.
INSERT INTO pesanan
SELECT i, 'PSN-' || lpad(i::text, 6, '0'), (i * 7) % 2000 + 1, (i - 1) % 20 + 1,
  CASE WHEN i % 10 = 0 THEN 'PENDING' ELSE 'PAID' END,
  timestamptz '2026-01-01 00:00+08' + i * interval '13 minutes', 0
FROM generate_series(1, 20000) g(i);

INSERT INTO pesanan_item
SELECT p.id, b, pr.id, 1 + (p.id + b) % 3, pr.harga
FROM pesanan p
CROSS JOIN LATERAL generate_series(1, (1 + p.id % 4)::int) b
JOIN produk pr ON pr.id = (p.toko_id - 1) + 20 * ((p.id / 20 + b) % 10) + 1;

UPDATE pesanan p SET total = s.t
FROM (SELECT pesanan_id, sum(jumlah * harga_satuan) AS t FROM pesanan_item GROUP BY 1) s
WHERE s.pesanan_id = p.id;

CREATE INDEX pesanan_pelanggan_waktu ON pesanan (pelanggan_id, dibuat_pada DESC);
CREATE INDEX pesanan_item_produk ON pesanan_item (produk_id);
ANALYZE;
