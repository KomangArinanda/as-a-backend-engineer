INSERT INTO pelanggan VALUES
 (1, 'Sari Utami', 'sari@contoh.id', '0800-000-001', 'Jalan Melati 1', 'Bandung', 'pelanggan prioritas, tawarkan cicilan', '2025-03-01'),
 (2, 'Budi Santoso', 'budi@contoh.id', NULL, 'Jalan Kenanga 2', 'Surabaya', '-', '2025-04-12');

INSERT INTO produk VALUES
 (1, 'Kopi Arabika', 30000, 'Biji kopi arabika sangrai sedang, kemasan 250 gram, cocok untuk manual brew.', 120),
 (2, 'Teh Melati', 30000, 'Teh hijau dengan bunga melati, isi 25 kantong, diseduh dengan air panas.', 80),
 (3, 'Gula Aren', 30000, 'Gula aren bubuk dari perajin lokal, kemasan 500 gram.', 60),
 (4, 'Madu Hutan', 30000, 'Madu hutan murni, botol kaca 350 mililiter.', 40),
 (5, 'Cokelat Bubuk', 30000, 'Cokelat bubuk tanpa gula, kemasan 200 gram.', 75),
 (6, 'Susu Oat', 30000, 'Minuman oat tanpa susu sapi, kemasan 1 liter.', 90),
 (7, 'Granola', 30000, 'Campuran oat, kacang, dan buah kering, kemasan 400 gram.', 55),
 (8, 'Sirup Jahe', 30000, 'Sirup jahe merah, botol 500 mililiter.', 35);

INSERT INTO pesanan VALUES
 (101, 1, 'DIBAYAR', 90000, '2026-01-05', 'Jalan Melati 1', 'titip di satpam'),
 (102, 1, 'DIKIRIM', 90000, '2026-01-09', 'Jalan Melati 1', ''),
 (103, 1, 'SELESAI', 90000, '2026-01-12', 'Jalan Melati 1', ''),
 (104, 1, 'DIBAYAR', 90000, '2026-01-20', 'Jalan Melati 1', 'hubungi sebelum datang'),
 (105, 1, 'BARU', 90000, '2026-01-28', 'Jalan Melati 1', ''),
 (106, 2, 'BARU', 30000, '2026-01-30', 'Jalan Kenanga 2', '');

INSERT INTO item (pesanan_id, produk_id, qty, harga) VALUES
 (101, 1, 1, 30000), (101, 2, 1, 30000), (101, 3, 1, 30000),
 (102, 4, 1, 30000), (102, 5, 1, 30000), (102, 6, 1, 30000),
 (103, 7, 1, 30000), (103, 8, 1, 30000), (103, 1, 1, 30000),
 (104, 2, 1, 30000), (104, 3, 1, 30000), (104, 4, 1, 30000),
 (105, 5, 1, 30000), (105, 6, 1, 30000), (105, 7, 1, 30000),
 (106, 8, 1, 30000);
