CREATE TABLE buku (
    id      BIGSERIAL PRIMARY KEY,
    judul   VARCHAR(150) NOT NULL,
    penulis VARCHAR(100) NOT NULL,
    stok    INTEGER NOT NULL
);

INSERT INTO buku (judul, penulis, stok) VALUES
    ('Laskar Pelangi', 'Andrea Hirata', 3),
    ('Bumi Manusia', 'Pramoedya Ananta Toer', 1),
    ('Negeri 5 Menara', 'Ahmad Fuadi', 0);
