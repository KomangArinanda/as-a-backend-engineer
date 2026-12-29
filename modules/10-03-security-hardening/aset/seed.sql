-- Data latihan. Aman dijalankan berulang.
DROP TABLE IF EXISTS pengguna, alamat, pesanan;
CREATE TABLE pengguna (nama TEXT PRIMARY KEY, email TEXT NOT NULL, sandi_hash TEXT NOT NULL, peran TEXT NOT NULL);
CREATE TABLE alamat (id BIGINT PRIMARY KEY, pemilik TEXT NOT NULL, jalan TEXT NOT NULL);
CREATE TABLE pesanan (id BIGINT PRIMARY KEY, pemilik TEXT NOT NULL, barang TEXT NOT NULL, total INT NOT NULL, dibuat DATE NOT NULL);
INSERT INTO pengguna VALUES
  ('budi', 'budi@contoh.test', 'hash-palsu-budi-7f3a', 'USER'),
  ('sari', 'sari@contoh.test', 'hash-palsu-sari-9c1d', 'USER');
INSERT INTO alamat VALUES (1, 'budi', 'Jalan Melati 4'), (2, 'sari', 'Jalan Kenanga 17');
INSERT INTO pesanan VALUES
  (101, 'budi', 'buku tulis', 30000, '2026-03-01'),
  (102, 'budi', 'tas kuliah', 250000, '2026-03-05'),
  (103, 'budi', 'pulpen', 12000, '2026-03-09'),
  (201, 'sari', 'kalkulator', 180000, '2026-03-02');
