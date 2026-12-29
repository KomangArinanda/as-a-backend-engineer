CREATE TABLE pengumuman (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    judul       VARCHAR(150) NOT NULL,
    isi         VARCHAR(2000) NOT NULL,
    kategori    VARCHAR(20)  NOT NULL CHECK (kategori IN ('AKADEMIK', 'BEASISWA', 'KEGIATAN')),
    dibuat_pada TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_pengumuman_terbaru ON pengumuman (dibuat_pada DESC, id DESC);
