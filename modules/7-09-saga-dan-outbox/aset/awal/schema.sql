CREATE TABLE IF NOT EXISTS orders (
    order_id     text PRIMARY KEY,
    customer_id  text   NOT NULL,
    total_amount bigint NOT NULL,
    status       text   NOT NULL
);

CREATE TABLE IF NOT EXISTS outbox (
    id           bigserial PRIMARY KEY,
    aggregate_id text        NOT NULL,
    topic        text        NOT NULL,
    event_type   text        NOT NULL,
    payload      text        NOT NULL,
    created_at   timestamptz NOT NULL DEFAULT now(),
    sent_at      timestamptz
);
CREATE INDEX IF NOT EXISTS idx_outbox_belum_terkirim ON outbox (id) WHERE sent_at IS NULL;

-- versi minimal dari 7-05
CREATE TABLE IF NOT EXISTS processed_event (
    event_id       text        NOT NULL,
    consumer_group text        NOT NULL,
    processed_at   timestamptz NOT NULL DEFAULT now(),
    UNIQUE (consumer_group, event_id)
);

-- sengaja tanpa PRIMARY KEY pada order_id: efek ganda harus terlihat sebagai baris ganda
CREATE TABLE IF NOT EXISTS pembayaran (id bigserial PRIMARY KEY, order_id text NOT NULL, status text NOT NULL);
CREATE TABLE IF NOT EXISTS reservasi  (id bigserial PRIMARY KEY, order_id text NOT NULL);
