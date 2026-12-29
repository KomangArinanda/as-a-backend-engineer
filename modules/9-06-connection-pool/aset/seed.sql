-- Data latihan modul 9-06. Variabel pw diisi lewat psql -v pw=...
DROP TABLE IF EXISTS produk, pembayaran;
DROP ROLE IF EXISTS kasir;
CREATE ROLE kasir LOGIN PASSWORD :'pw';
CREATE TABLE produk (id serial PRIMARY KEY, nama text NOT NULL);
INSERT INTO produk (nama) VALUES ('Teh botol'), ('Roti bakar'), ('Kopi susu');
CREATE TABLE pembayaran (id serial PRIMARY KEY, jumlah int NOT NULL, dibuat timestamptz NOT NULL DEFAULT now());
GRANT SELECT ON produk TO kasir;
GRANT SELECT, INSERT ON pembayaran TO kasir;
GRANT USAGE ON SEQUENCE pembayaran_id_seq TO kasir;
