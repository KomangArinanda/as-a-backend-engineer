# K4. Denormalisasi terkendali: snapshot dan total [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Denormalisasi berarti menyimpan fakta yang sama di lebih dari
  satu tempat, dengan sengaja. Normalisasi (K1) jadi titik awal, denormalisasi
  keputusan sesudahnya, dengan alasan yang bisa kamu ukur. Ada dua jenis yang
  berbeda sifatnya. **Snapshot**: `order_items.unit_price` menyalin harga
  produk saat order dibuat. Itu bukan duplikasi yang basi, itu **fakta lain**:
  "harga yang disepakati hari itu". Kalau harga produk naik, order lama tidak
  boleh ikut berubah. **Turunan**: `orders.total_amount` adalah jumlah dari
  `order_items`, disimpan supaya laporan tidak menjumlah ulang jutaan baris.
- **Mekanisme:** Tiga syarat sebelum kamu boleh menyalin. **(1) Kebutuhan baca
  terukur:** kamu punya query nyata yang lambat dan sudah dicoba cara yang
  lebih murah (index, query lebih baik). "Mungkin nanti lambat" bukan alasan.
  **(2) Sumber kebenaran jelas:** satu tempat yang menang saat dua tempat
  berbeda. Untuk `total_amount`, sumbernya `order_items`. **(3) Dijaga
  konsisten:** **satu** tempat yang menulis salinan (trigger, atau satu method
  service, bukan lima `UPDATE` tersebar), plus **uji** yang membandingkan
  salinan dengan sumbernya (query yang harus mengembalikan nol baris).
  Denormalisasi liar melanggar ketiganya: `orders.customer_name` disalin
  "supaya laporan cepat", tanpa pengukuran, tanpa tahu siapa yang menang,
  dan tidak ada yang memperbaruinya saat nama pelanggan berubah.
- **Analogi:** Struk belanja. Harga di struk adalah snapshot: toko menaikkan
  harga besok dan struk kamu tidak berubah. Total di struk adalah turunan:
  kasir yang menjumlah, bukan kamu. Analogi ini berhenti di satu titik:
  struk kertas tidak bisa salah jumlah, tabel `orders` bisa kalau ada yang
  mengubahnya langsung.
- **Contoh konkret:** `lat_order_liar.cust_nama` menyimpan nama saat order.
  Pelanggan ganti nama, tiga order masih menampilkan nama lama, dan tidak ada
  yang tahu mana yang benar. Bandingkan dengan `unit_price`: ia memang boleh
  berbeda dari harga produk sekarang.
- **Salah kaprah umum:** (1) "Denormalisasi = lebih cepat." Hanya untuk
  baca yang sudah kamu ukur, dan menambah biaya serta risiko di tiap tulis.
  (2) "Snapshot harga itu duplikasi, hilangkan." Itu menghapus riwayat:
  laporan bulan lalu berubah saat harga naik. (3) "Trigger itu jahat."
  Trigger yang kecil, satu tujuan, dan diuji adalah tempat menulis yang bagus.
  Trigger berantai yang menyembunyikan logika bisnis adalah masalahnya.
- **Pendalaman:** [S] Materialized view sebagai salinan yang dibuat ulang,
  bukan dijaga baris per baris. [B] Kolom `GENERATED ... STORED` untuk turunan
  dalam satu baris (tidak untuk agregat lintas baris).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi katering ingin menyimpan (a) `alamat_antar` di baris
  pesanan, disalin dari profil, (b) `nama_menu` di baris pesanan, (c)
  `sisa_kuota` di jadwal masak. Untuk tiap kolom: snapshot, turunan, atau salinan
  liar? Pertanyaan apa yang harus kamu ajukan dulu, dan apa yang menjaganya?
- **Pertanyaan varian:** `proyek.total_jam` dijaga trigger
  `AFTER INSERT OR DELETE` pada tabel `entri_jam`. Seorang anggota mengoreksi
  jumlah jam di entri lama. Apa yang terjadi, bagaimana ketahuan, dan apa
  perbaikannya termasuk untuk data yang sudah meleset?
- **Kriteria tuntas:** (a) snapshot: pesanan yang sudah dikirim tidak boleh
  berubah saat profil diganti. (b) tergantung jawaban product owner: kalau struk
  harus menampilkan nama saat dipesan, snapshot. Kalau selalu nama terbaru,
  salinannya liar, pakai `JOIN`. (c) turunan: sumbernya baris pesanan, perlu
  alasan terukur, satu penulis, dan query uji. Varian: `UPDATE` tidak memicu
  trigger, total basi tanpa error, ketahuan lewat query uji (total vs
  `sum(jam)`). Tambah kejadian `UPDATE` (kurangi `OLD`, tambah `NEW`), lalu
  hitung ulang dari `entri_jam`.
- **Jawaban keliru yang lazim:** "Semua salinan harus dihapus." "Sudah ada
  trigger, pasti benar."
- **Batas penting trigger hands-on:** trigger yang menghitung ulang dengan
  `sum()` bisa meleset kalau dua transaksi menambah item ke order yang sama
  berbarengan (percobaan: total 10, jumlah item 20). Perbaikannya kunci induk
  dulu di dalam fungsi: `PERFORM 1 FROM lat_order WHERE id = v_id FOR NO KEY
  UPDATE;` (percobaan: 20 dan 20). Penambahan `total = total + x` tidak kena
  masalah ini. Sampaikan bila mentee memakai trigger di tugas mandiri.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Setelah nama pelanggan diubah, apa
  yang tertera di `cust_nama` tiga order? Setelah item ditambah tanpa trigger,
  berapa `total_amount` order dan berapa jumlah itemnya? Setelah trigger
  ada, apakah query uji tetap mengembalikan baris? Apa yang terjadi pada
  `unit_price` saat harga produk naik?
- **Perintah:**
  ```
  pm <<'SQL'
  CREATE TABLE lat_cust (id BIGSERIAL PRIMARY KEY, nama VARCHAR(128) NOT NULL);
  CREATE TABLE lat_order_liar (id BIGSERIAL PRIMARY KEY, cust_id BIGINT NOT NULL REFERENCES lat_cust(id), cust_nama VARCHAR(128) NOT NULL);
  INSERT INTO lat_cust(nama) VALUES ('Sari Santoso'), ('Budi Pratama');
  INSERT INTO lat_order_liar(cust_id, cust_nama) SELECT 1, 'Sari Santoso' FROM generate_series(1, 3);
  UPDATE lat_cust SET nama = 'Sari Wijaya' WHERE id = 1;
  SELECT o.id, o.cust_nama AS nama_di_order, c.nama AS nama_di_customers FROM lat_order_liar o JOIN lat_cust c ON c.id = o.cust_id;
  SQL
  pm <<'SQL'
  CREATE TABLE lat_produk (id BIGSERIAL PRIMARY KEY, harga NUMERIC(12,2) NOT NULL);
  CREATE TABLE lat_order (id BIGSERIAL PRIMARY KEY, total_amount NUMERIC(15,2) NOT NULL DEFAULT 0);
  CREATE TABLE lat_item (
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT NOT NULL REFERENCES lat_order(id) ON DELETE CASCADE,
    produk_id  BIGINT NOT NULL REFERENCES lat_produk(id),
    quantity   INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(12,2) NOT NULL
  );
  INSERT INTO lat_produk(harga) VALUES (10000.00);
  INSERT INTO lat_order DEFAULT VALUES;
  INSERT INTO lat_item(order_id, produk_id, quantity, unit_price) VALUES (1, 1, 2, 10000.00);
  CREATE VIEW lat_cek_total AS
    SELECT o.id, o.total_amount, COALESCE(sum(i.quantity * i.unit_price), 0) AS jumlah_item
    FROM lat_order o LEFT JOIN lat_item i ON i.order_id = o.id
    GROUP BY o.id, o.total_amount
    HAVING o.total_amount <> COALESCE(sum(i.quantity * i.unit_price), 0);
  SELECT * FROM lat_cek_total;
  SQL
  ```
  Sekarang pasang satu penulis, lalu uji:
  ```
  pm <<'SQL'
  CREATE FUNCTION lat_sync_total() RETURNS trigger LANGUAGE plpgsql AS $$
  DECLARE v_id BIGINT := COALESCE(NEW.order_id, OLD.order_id);
  BEGIN
    UPDATE lat_order
       SET total_amount = COALESCE((SELECT sum(quantity * unit_price) FROM lat_item WHERE order_id = v_id), 0)
     WHERE id = v_id;
    RETURN NULL;
  END $$;
  CREATE TRIGGER lat_item_sync AFTER INSERT OR UPDATE OR DELETE ON lat_item
    FOR EACH ROW EXECUTE FUNCTION lat_sync_total();
  UPDATE lat_item SET quantity = quantity WHERE id = 1;
  INSERT INTO lat_item(order_id, produk_id, quantity, unit_price) VALUES (1, 1, 1, 10000.00);
  UPDATE lat_item SET quantity = 5 WHERE id = 1;
  DELETE FROM lat_item WHERE id = 2;
  SELECT count(*) AS baris_tidak_cocok FROM lat_cek_total;
  UPDATE lat_produk SET harga = 12000.00 WHERE id = 1;
  SELECT i.unit_price AS harga_snapshot, p.harga AS harga_sekarang, o.total_amount FROM lat_item i JOIN lat_produk p ON p.id = i.produk_id JOIN lat_order o ON o.id = i.order_id;
  SQL
  pm -c "UPDATE lat_order SET total_amount = 1 WHERE id = 1" -c "SELECT * FROM lat_cek_total"
  pm -c "DROP TABLE lat_item, lat_order, lat_produk, lat_order_liar, lat_cust CASCADE" -c "DROP FUNCTION lat_sync_total()"
  ```
- **Hasil diharapkan:** Tabel liar: tiga baris `Sari Santoso` vs `Sari Wijaya`
  (salinan basi). `lat_cek_total` pertama: satu baris `1 | 0.00 | 20000.00`:
  total salah karena tidak ada penulis. Setelah trigger dan keempat langkah
  tulis: `baris_tidak_cocok` = `0`. Setelah harga produk naik: `harga_snapshot`
  `10000.00`, `harga_sekarang` `12000.00`, `total_amount` `50000.00` (tidak
  berubah). Di akhir, `UPDATE` langsung ke `total_amount` membuat
  `lat_cek_total` mengembalikan `1 | 1.00 | 50000.00`: trigger tidak mencegah
  orang menulis langsung, uji yang menangkapnya. Ada pesan `NOTICE: drop
  cascades to view lat_cek_total`. Batas trigger ini: ia tidak menangani
  pemindahan item ke order lain (`UPDATE order_id`).
- **Gerbang 2:** Kalau mentee bilang trigger "menjamin" konsistensi: minta ia
  menjalankan `UPDATE lat_order SET total_amount = 1` dan menjelaskan siapa
  yang menangkap kesalahan itu.
