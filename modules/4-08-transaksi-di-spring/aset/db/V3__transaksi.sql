-- Tambahan untuk modul transaksi.
CREATE TABLE audit_log (
    id         BIGSERIAL PRIMARY KEY,
    aksi       VARCHAR(50) NOT NULL,
    detail     VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE stok (
    produk VARCHAR(100) PRIMARY KEY,
    sisa   INTEGER NOT NULL CHECK (sisa >= 0)
);
INSERT INTO stok VALUES ('Kopi Susu', 100), ('Teh Tarik', 100), ('Roti Bakar', 100),
                        ('Nasi Goreng', 100), ('Mie Ayam', 100);

CREATE TABLE poin (
    customer_id BIGINT PRIMARY KEY REFERENCES customers (id),
    total       INTEGER NOT NULL
);

-- Tiket VIP untuk latihan locking (bandingkan 3-07).
CREATE TABLE tiket (
    id      BIGINT PRIMARY KEY,
    nama    VARCHAR(100) NOT NULL,
    sisa    INTEGER NOT NULL,
    version INTEGER NOT NULL DEFAULT 0
);
INSERT INTO tiket (id, nama, sisa) VALUES (1, 'VIP', 1);

CREATE TABLE tiket_order (
    id       BIGSERIAL PRIMARY KEY,
    tiket_id BIGINT NOT NULL REFERENCES tiket (id),
    pembeli  VARCHAR(100) NOT NULL
);
