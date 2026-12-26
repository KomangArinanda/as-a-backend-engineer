create table if not exists pesanan (
    id bigserial primary key,
    metode text not null,
    total bigint not null
);
