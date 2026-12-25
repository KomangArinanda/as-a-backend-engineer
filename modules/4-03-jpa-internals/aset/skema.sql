-- Skema lab 4-03 (disederhanakan dari target 3-02: tanpa tabel products).
DROP TABLE IF EXISTS order_items, orders, customers CASCADE;

CREATE TABLE customers (
  id        BIGSERIAL PRIMARY KEY,
  email     VARCHAR(128) NOT NULL UNIQUE,
  full_name VARCHAR(128) NOT NULL
);

CREATE TABLE orders (
  id           BIGSERIAL PRIMARY KEY,
  order_no     VARCHAR(20)   NOT NULL UNIQUE,
  customer_id  BIGINT        NOT NULL REFERENCES customers(id),
  status       VARCHAR(16)   NOT NULL CHECK (status IN ('PENDING', 'PAID')),
  total_amount NUMERIC(15,2) NOT NULL,
  created_at   TIMESTAMPTZ   NOT NULL
);

CREATE TABLE order_items (
  id           BIGSERIAL PRIMARY KEY,
  order_id     BIGINT        NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
  product_name VARCHAR(64)   NOT NULL,
  quantity     INTEGER       NOT NULL CHECK (quantity > 0),
  unit_price   NUMERIC(12,2) NOT NULL
);

CREATE INDEX idx_orders_customer ON orders(customer_id);
CREATE INDEX idx_items_order ON order_items(order_id);
