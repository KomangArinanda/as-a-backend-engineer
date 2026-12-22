-- Penjualan November untuk grup 3 (Timur) beserta seluruh turunannya.
WITH RECURSIVE tree AS (
  SELECT id FROM merchant_groups WHERE id = 3
  UNION ALL
  SELECT g.id FROM merchant_groups g JOIN tree t ON g.parent_id = t.id
)
SELECT count(DISTINCT tree.id) AS grup, count(DISTINCT m.id) AS merchant, sum(mm.total_sales) AS penjualan
FROM tree
JOIN merchants m ON m.group_id = tree.id
JOIN merchant_monthly mm ON mm.merchant_id = m.id AND mm.period = DATE '2026-11-01';
