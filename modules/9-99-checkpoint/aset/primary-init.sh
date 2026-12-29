# Dijalankan sekali oleh image PostgreSQL saat primary pertama kali dibuat.
psql -v ON_ERROR_STOP=1 -U idp -d idplab -v pw="$POSTGRES_PASSWORD" <<'SQL'
CREATE ROLE replikator WITH REPLICATION LOGIN PASSWORD :'pw';
CREATE TABLE produk (id int PRIMARY KEY, nama text NOT NULL, harga int NOT NULL, stok int NOT NULL CHECK (stok >= 0));
INSERT INTO produk SELECT i, 'Produk ' || i, 10000 + i * 500, 100000 FROM generate_series(1, 20) i;
CREATE TABLE pesanan (id serial PRIMARY KEY, pembeli text NOT NULL, produk_id int NOT NULL REFERENCES produk(id), harga int NOT NULL, dibuat timestamptz NOT NULL DEFAULT now());
INSERT INTO pesanan (pembeli, produk_id, harga) SELECT 'lama' || (i % 50), 1 + i % 20, 10000 FROM generate_series(1, 2000) i;
CREATE INDEX ON pesanan (pembeli);
CREATE INDEX ON pesanan (produk_id);
CREATE TABLE voucher (kode text PRIMARY KEY, aktif boolean NOT NULL);
INSERT INTO voucher VALUES ('HEMAT', true);
CREATE TABLE klaim (id serial PRIMARY KEY, pembeli text NOT NULL, dibuat timestamptz NOT NULL DEFAULT now());
CREATE TABLE rekap (id serial PRIMARY KEY, tanggal date NOT NULL, total bigint NOT NULL);
SQL
echo "host replication replikator all scram-sha-256" >> "$PGDATA/pg_hba.conf"
