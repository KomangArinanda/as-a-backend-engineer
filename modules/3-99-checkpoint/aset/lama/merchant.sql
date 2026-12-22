-- Ringkasan satu merchant dalam 30 hari terakhir (halaman detail merchant).
SELECT max(created_at) - interval '30 days' AS batas FROM transactions \gset
SELECT count(*) AS trx, sum(amount) AS total
FROM transactions
WHERE merchant_id = 77 AND created_at >= :'batas';
