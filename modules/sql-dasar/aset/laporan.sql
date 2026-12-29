-- Laporan bulanan: total penjualan dari pesanan yang lunas,
-- hanya yang benar-benar ada pembayarannya.
SELECT sum(i.jumlah * i.harga_satuan) AS total_penjualan
FROM pesanan p
JOIN item_pesanan i ON i.pesanan_id = p.id
JOIN pembayaran b   ON b.pesanan_id = p.id
WHERE p.status = 'lunas';
