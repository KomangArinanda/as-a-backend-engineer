-- Kerangka tugas mandiri. Ganti setiap ___ lalu jalankan SATU nomor dalam satu waktu
-- dengan menyalinnya ke psql.

-- 1. Produk kategori 'Alat Tulis' dengan harga di bawah 10000, termurah dulu.
SELECT nama, harga FROM produk WHERE kategori = ___ AND harga ___ ORDER BY ___;

-- 2. Tiga produk termahal.
SELECT nama, harga FROM produk ORDER BY ___ LIMIT ___;

-- 3. Daftarkan mahasiswa baru: Fajar Nugroho, Informatika, angkatan 2026.
INSERT INTO mahasiswa (nama, jurusan, angkatan) VALUES (___);

-- 4. Barang datang: stok 'Buku Catatan' bertambah 20.
BEGIN;
UPDATE produk SET stok = ___ WHERE ___;
SELECT id, nama, stok FROM produk ORDER BY id;
-- periksa dulu, baru ketik COMMIT; (atau ROLLBACK; bila salah)

-- 5. 'Stiker Kampus' tidak dijual lagi. Hapus hanya produk itu.
BEGIN;
DELETE FROM produk WHERE ___;
SELECT id, nama FROM produk ORDER BY id;
-- periksa dulu, baru ketik COMMIT; (atau ROLLBACK; bila salah)

-- 6. Semua barang yang pernah dipesan Ayu Lestari: tanggal, nama produk, jumlah.
SELECT p.tanggal, pr.nama, i.jumlah
FROM mahasiswa m
JOIN pesanan p       ON ___
JOIN item_pesanan i  ON ___
JOIN produk pr       ON ___
WHERE m.nama = 'Ayu Lestari'
ORDER BY p.tanggal, i.id;

-- 7. Total belanja tiap mahasiswa dari pesanan lunas, terbesar dulu.
SELECT m.nama, sum(___) AS total
FROM mahasiswa m
JOIN pesanan p      ON p.mahasiswa_id = m.id
JOIN item_pesanan i ON i.pesanan_id = p.id
WHERE p.status = 'lunas'
GROUP BY ___
ORDER BY total DESC;
