-- Data deterministik. Aman dijalankan ulang.
BEGIN;
DROP TABLE IF EXISTS penjualan, rekap;
-- 100 penjualan, masing-masing 1 porsi.
CREATE TABLE penjualan (
  id bigserial PRIMARY KEY,
  jumlah int NOT NULL
);
INSERT INTO penjualan (jumlah) SELECT 1 FROM generate_series(1, 100);
-- Satu baris hasil rekap. Kolom fence dipakai pada Break-it.
CREATE TABLE rekap (
  id int PRIMARY KEY,
  total bigint NOT NULL,
  oleh text NOT NULL,
  fence bigint NOT NULL DEFAULT 0
);
INSERT INTO rekap (id, total, oleh) VALUES (1, 0, '-');
COMMIT;
