CREATE TABLE pesanan (
  id BIGSERIAL PRIMARY KEY,
  pemilik TEXT NOT NULL,
  alamat TEXT NOT NULL,
  status TEXT NOT NULL
);
CREATE TABLE item (
  id BIGSERIAL PRIMARY KEY,
  pesanan_id BIGINT NOT NULL REFERENCES pesanan(id),
  nama TEXT NOT NULL,
  qty INT NOT NULL
);
CREATE INDEX ON item (pesanan_id);

-- rina adalah pelanggan langganan: 30 pesanan. budi: 5 pesanan.
INSERT INTO pesanan (pemilik, alamat, status)
SELECT 'rina', 'Jalan Melati 7, kamar 12', 'DIKEMAS' FROM generate_series(1, 30);
INSERT INTO pesanan (pemilik, alamat, status)
SELECT 'budi', 'Jalan Kenanga 3', 'DIKEMAS' FROM generate_series(1, 5);
INSERT INTO item (pesanan_id, nama, qty)
SELECT p.id, b.nama, b.qty FROM pesanan p
CROSS JOIN (VALUES ('Kopi Arabika', 1), ('Roti Gandum', 2)) AS b(nama, qty)
ORDER BY p.id;
