-- Expand: kolom baru ditambahkan, kolom lama TETAP ada.

-- TODO A: tambahkan kolom nama_produk bertipe TEXT ke tabel produk (tanpa NOT NULL).
TODO_A;

-- TODO B: salin isi kolom nama ke kolom nama_produk untuk semua baris lama.
TODO_B;

-- Sudah jadi: selama dua versi berjalan bersama, setiap tulisan disalin ke kolom satunya.
CREATE FUNCTION samakan_nama() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        NEW.nama := COALESCE(NEW.nama, NEW.nama_produk);
        NEW.nama_produk := COALESCE(NEW.nama_produk, NEW.nama);
    ELSIF NEW.nama_produk IS DISTINCT FROM OLD.nama_produk THEN
        NEW.nama := NEW.nama_produk;
    ELSIF NEW.nama IS DISTINCT FROM OLD.nama THEN
        NEW.nama_produk := NEW.nama;
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER samakan_nama BEFORE INSERT OR UPDATE ON produk
    FOR EACH ROW EXECUTE FUNCTION samakan_nama();
