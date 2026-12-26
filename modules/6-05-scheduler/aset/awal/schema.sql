CREATE TABLE IF NOT EXISTS products (
    id    int PRIMARY KEY,
    stock int NOT NULL
);
CREATE TABLE IF NOT EXISTS orders (
    id          bigint PRIMARY KEY,
    product_id  int NOT NULL REFERENCES products,
    qty         int NOT NULL,
    status      text NOT NULL CHECK (status IN ('NEW', 'PAID', 'CANCELLED')),
    expires_at  timestamptz NOT NULL,
    reminded_at timestamptz
);
-- sengaja tanpa constraint unik, supaya kerja ganda kelihatan
CREATE TABLE IF NOT EXISTS notifications (
    id       bigserial PRIMARY KEY,
    order_id bigint NOT NULL,
    kind     text NOT NULL,
    instance text NOT NULL
);
CREATE TABLE IF NOT EXISTS shedlock (
    name       varchar(64) PRIMARY KEY,
    lock_until timestamp NOT NULL,
    locked_at  timestamp NOT NULL,
    locked_by  varchar(255) NOT NULL
);
