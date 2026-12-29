# Dijalankan sekali oleh image PostgreSQL saat primary pertama kali dibuat.
# Isinya: akun khusus untuk replica, tabel latihan, dan izin sambungan replikasi.
psql -v ON_ERROR_STOP=1 -U idp -d idplab -v pw="$POSTGRES_PASSWORD" <<'SQL'
CREATE ROLE replikator WITH REPLICATION LOGIN PASSWORD :'pw';
CREATE TABLE menu (id serial PRIMARY KEY, nama text NOT NULL, harga int NOT NULL);
INSERT INTO menu (nama, harga) VALUES ('Nasi goreng', 15000), ('Mi ayam', 12000), ('Es teh', 4000);
CREATE TABLE pesanan (id serial PRIMARY KEY, pemesan text NOT NULL, menu_id int NOT NULL REFERENCES menu(id), dibuat timestamptz NOT NULL DEFAULT now());
SQL
echo "host replication replikator all scram-sha-256" >> "$PGDATA/pg_hba.conf"
