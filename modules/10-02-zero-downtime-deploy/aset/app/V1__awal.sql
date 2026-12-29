CREATE TABLE produk (
    id    BIGSERIAL PRIMARY KEY,
    nama  TEXT   NOT NULL,
    harga BIGINT NOT NULL
);
CREATE TABLE pesanan (
    id        BIGSERIAL PRIMARY KEY,
    produk_id BIGINT NOT NULL REFERENCES produk (id)
);
CREATE TABLE fitur (
    nama  TEXT PRIMARY KEY,
    aktif BOOLEAN NOT NULL
);
INSERT INTO produk (nama, harga) VALUES ('Buku tulis', 5000), ('Pulpen', 3000);
INSERT INTO fitur VALUES ('diskon', false);
