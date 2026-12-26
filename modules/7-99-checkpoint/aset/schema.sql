-- Skema lab 7-99, database idpcheckpoint.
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

CREATE TABLE IF NOT EXISTS processed_event (
    consumer_group text        NOT NULL,
    event_id       uuid        NOT NULL,
    processed_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (consumer_group, event_id)
);

-- sengaja tanpa UNIQUE pada order_id: efek ganda harus terlihat sebagai baris ganda (uang ganda)
CREATE TABLE IF NOT EXISTS fulfillment (
    id          bigserial   PRIMARY KEY,
    order_id    text        NOT NULL,
    customer_id text        NOT NULL,
    amount      bigint      NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now()
);
