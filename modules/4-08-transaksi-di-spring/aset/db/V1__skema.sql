CREATE TABLE customers (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    full_name     VARCHAR(255) NOT NULL,
    internal_note VARCHAR(255)
);

CREATE TABLE orders (
    id           BIGSERIAL PRIMARY KEY,
    order_no     VARCHAR(255) NOT NULL UNIQUE,
    customer_id  BIGINT NOT NULL REFERENCES customers (id),
    status       VARCHAR(255) NOT NULL CHECK (status IN ('PENDING', 'PAID')),
    total_amount NUMERIC(15, 2) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL
);

CREATE TABLE order_items (
    id           BIGSERIAL PRIMARY KEY,
    order_id     BIGINT NOT NULL REFERENCES orders (id),
    product_name VARCHAR(255) NOT NULL,
    quantity     INTEGER NOT NULL CHECK (quantity > 0),
    unit_price   NUMERIC(15, 2) NOT NULL
);

CREATE INDEX idx_orders_customer_id ON orders (customer_id);
CREATE INDEX idx_order_items_order_id ON order_items (order_id);
