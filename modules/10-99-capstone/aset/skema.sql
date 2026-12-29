-- Skema awal. Aman dijalankan berulang. Jaminan tambahan Anda tulis di tambahan.sql.
SET client_min_messages = warning;
CREATE TABLE IF NOT EXISTS kelas (
  id     integer PRIMARY KEY,
  nama   text    NOT NULL,
  kuota  integer NOT NULL,
  terisi integer NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS pendaftaran (
  id        bigserial PRIMARY KEY,
  mahasiswa text    NOT NULL,
  kelas_id  integer NOT NULL REFERENCES kelas (id),
  dibuat    timestamptz NOT NULL DEFAULT now()
);
INSERT INTO kelas (id, nama, kuota)
SELECT g, 'Kelas ' || g, 40 FROM generate_series(1, 300) g
ON CONFLICT (id) DO NOTHING;
