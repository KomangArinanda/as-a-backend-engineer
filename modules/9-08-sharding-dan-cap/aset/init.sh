# Dijalankan sekali oleh image PostgreSQL saat tiap server pertama kali dibuat.
# Nomor pesanan di s0 ganjil, di s1 genap, supaya tidak pernah bentrok.
psql -v ON_ERROR_STOP=1 -U idp -d idplab -v awal="$((NOMOR_SHARD + 1))" <<'SQL'
CREATE SEQUENCE nomor_pesanan START :awal INCREMENT 2;
CREATE TABLE pesanan (id bigint PRIMARY KEY DEFAULT nextval('nomor_pesanan'), pembeli_id int NOT NULL, toko_id int NOT NULL, total int NOT NULL);
CREATE TABLE promo (kode text PRIMARY KEY, diskon int NOT NULL);
SQL
