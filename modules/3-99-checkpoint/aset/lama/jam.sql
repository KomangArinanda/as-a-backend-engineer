-- Dashboard pendapatan per jam: jam penuh terakhir. Zona waktu server: UTC.
SELECT date_trunc('hour', max(created_at)) - interval '1 hour' AS jam FROM transactions \gset
SELECT count(*) AS trx, sum(amount) AS pendapatan
FROM transactions
WHERE date_trunc('hour', created_at) = :'jam' AND status = 'COMPLETED';
