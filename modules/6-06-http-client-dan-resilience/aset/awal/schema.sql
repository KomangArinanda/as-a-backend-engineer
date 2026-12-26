create table if not exists payments (
    order_id        text primary key,
    amount          bigint not null,
    status          text not null check (status in ('PENDING', 'PAID', 'DECLINED')),
    idempotency_key text,
    charge_id       text
);
