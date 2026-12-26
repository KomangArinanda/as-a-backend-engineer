CREATE TABLE IF NOT EXISTS orders (
    id              BIGSERIAL PRIMARY KEY,
    pemilik         TEXT    NOT NULL,
    total           BIGINT  NOT NULL,
    status          TEXT    NOT NULL DEFAULT 'BARU',
    perlu_pengingat BOOLEAN NOT NULL DEFAULT false,
    diingatkan      BOOLEAN NOT NULL DEFAULT false
);

CREATE TABLE IF NOT EXISTS pengingat (
    id       BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders (id)
);
