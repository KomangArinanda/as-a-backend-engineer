-- Database monolit: tabel milik modul katalog dan modul pesanan berada di satu tempat.
DROP TABLE IF EXISTS pesanan, produk, produk_lama;

CREATE TABLE produk (
  id    BIGSERIAL PRIMARY KEY,
  nama  TEXT    NOT NULL,
  harga INTEGER NOT NULL,
  stok  INTEGER NOT NULL CHECK (stok >= 0)
);

CREATE TABLE pesanan (
  id        BIGSERIAL PRIMARY KEY,
  produk_id BIGINT      NOT NULL REFERENCES produk (id),
  jumlah    INTEGER     NOT NULL CHECK (jumlah > 0),
  total     INTEGER     NOT NULL,
  dibuat    TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO produk (nama, harga, stok) VALUES
  ('Buku tulis', 5000, 100),
  ('Pulpen', 3000, 100),
  ('Kaos kampus', 75000, 20);
