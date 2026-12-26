-- Skema lab 7-05. Diterapkan ke database idpevent (bukan idplab, bukan idpspring).
-- Tabel dedup: satu baris per (consumer group, eventId). PRIMARY KEY = UNIQUE yang dipakai ON CONFLICT.
CREATE TABLE IF NOT EXISTS processed_event (
    consumer_group text        NOT NULL,
    event_id       uuid        NOT NULL,
    processed_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (consumer_group, event_id)
);
CREATE INDEX IF NOT EXISTS ix_processed_event_processed_at ON processed_event (processed_at);

-- Efek bisnis checkout: satu baris fulfillment per order. Sengaja TANPA UNIQUE pada order_id,
-- supaya efek ganda tampak sebagai baris ganda dan uang ganda.
CREATE TABLE IF NOT EXISTS fulfillment (
    id          bigserial   PRIMARY KEY,
    order_id    text        NOT NULL,
    customer_id text        NOT NULL,
    amount      bigint      NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now()
);

-- Efek yang idempotent secara alami (K6): status per order, ditimpa dengan nilai yang sama.
CREATE TABLE IF NOT EXISTS status_pesanan (
    order_id text PRIMARY KEY,
    status   text NOT NULL,
    diubah   timestamptz NOT NULL DEFAULT now()
);
