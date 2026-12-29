-- 30 pengumuman; tiap dua baris sengaja berbagi waktu terbit yang sama
INSERT INTO pengumuman (judul, isi, kategori, dibuat_pada)
SELECT 'Pengumuman ' || lpad(n::text, 2, '0'),
       'Isi pengumuman nomor ' || n,
       (ARRAY['AKADEMIK', 'BEASISWA', 'KEGIATAN'])[1 + n % 3],
       TIMESTAMPTZ '2026-01-01 00:00:00+00' + ((n + 1) / 2) * INTERVAL '1 hour'
FROM generate_series(1, 30) AS n;
