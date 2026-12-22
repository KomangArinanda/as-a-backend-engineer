-- Dashboard kadaluarsa: 10 merchant dengan transaksi EXPIRED terbanyak, plus penjualan bulanannya.
SELECT t.merchant_id, count(*) AS expired, max(mm.total_sales) AS penjualan_bulanan
FROM transactions t
JOIN merchant_monthly mm ON mm.merchant_id = t.merchant_id AND mm.period = DATE '2026-11-01'
WHERE t.status = 'EXPIRED'
GROUP BY t.merchant_id
ORDER BY expired DESC
LIMIT 10;
