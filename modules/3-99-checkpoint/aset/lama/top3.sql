-- Merchant of the Month: tiga merchant teratas per wilayah (penjualan November).
SELECT region, merchant_id, total_sales, rn
FROM (
  SELECT m.region, mm.merchant_id, mm.total_sales,
         ROW_NUMBER() OVER (PARTITION BY m.region ORDER BY mm.total_sales DESC) AS rn
  FROM merchant_monthly mm
  JOIN merchants m ON m.id = mm.merchant_id
  WHERE mm.period = DATE '2026-11-01'
) x
WHERE rn <= 3
ORDER BY region, rn;
