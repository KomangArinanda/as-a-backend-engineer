# K3. Constraint: database sebagai penjaga data [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Constraint adalah aturan yang database tegakkan untuk **setiap**
  penulis: aplikasi, skrip migrasi, rekan yang membuka `psql` jam dua malam.
  Validasi di aplikasi hanya melindungi dari aplikasi itu sendiri. Constraint
  melindungi data dari semua jalan masuk, dan satu-satunya yang tidak bisa
  dilewati lupa.
- **Mekanisme:** Enam alat. `PRIMARY KEY`: identitas baris, unik dan tidak
  kosong. `NOT NULL`: kolom wajib terisi. `UNIQUE`: tidak boleh kembar (email,
  nomor order). `FOREIGN KEY ... REFERENCES`: nilai harus ada di tabel induk,
  dan `ON DELETE` memilih nasib anak saat induk dihapus: bawaan menolak
  penghapusan, `CASCADE` ikut menghapus anak (cocok untuk `order_items`
  milik `orders`), `SET NULL` mengosongkan. `CHECK`: syarat bebas pada baris
  (`quantity > 0`, `status IN ('PENDING','PAID')`). `DEFAULT`: isi bawaan bila
  kolom tidak disebut (`status DEFAULT 'PENDING'`). Pesan kegagalannya menyebut
  nama constraint dan baris yang gagal, jadi **beri nama** yang jelas bila
  perlu. Bukan kebetulan: PostgreSQL membuat `UNIQUE` dan `PRIMARY KEY`
  lewat index, jadi keduanya sekaligus mempercepat pencarian di kolom itu. FK
  tidak membuat index di sisi anak (K5). `CHECK` hanya melihat baris itu sendiri,
  bukan tabel lain. Kalau nilai sah berubah sering, pakai tabel referensi
  dengan FK. Kalau tetap dan sedikit, `CHECK ... IN (...)` atau tipe `ENUM`
  cukup.
- **Analogi:** Satpam di pintu gedung: ia menolak siapa pun yang tidak
  memenuhi syarat, tidak peduli lewat pintu depan atau samping. Analogi ini
  berhenti di satu titik: satpam tidak tahu apakah tamu yang sah itu
  benar. Constraint menjaga bentuk dan hubungan, bukan kebenaran bisnis
  (email boleh `salah@mail.test` dan lolos).
- **Contoh konkret:** Dengan `CHECK (status IN ('PENDING','PAID'))`, statement
  `INSERT ... 'paid'` gagal di pintu, dan laporan "order PAID" tidak pernah
  kurang karena huruf kecil. Tanpa itu, kamu harus ingat `upper()` di setiap
  query selamanya.
- **Salah kaprah umum:** (1) "Validasi di aplikasi sudah cukup." Skrip
  migrasi, import, dan `psql` melewatinya. (2) "`CHECK` bisa membandingkan ke
  tabel lain." Tidak. Itu tugas FK. (3) "Menambah constraint ke tabel yang
  sudah berisi data pasti berhasil." Gagal bila ada baris yang melanggar,
  jadi bersihkan data dulu.
- **Pendalaman:** [S] `ALTER TABLE ... ADD CONSTRAINT ... NOT VALID` lalu
  `VALIDATE CONSTRAINT` untuk tabel besar tanpa mengunci lama. [S] `DEFERRABLE`
  untuk FK melingkar. [B] `EXCLUDE` constraint.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tabel pemesanan hotel punya `kamar_id`, `tgl_masuk`,
  `tgl_keluar`, `jumlah_tamu`. Tiga aturan: (a) keluar sesudah masuk, (b) kamarnya
  harus ada, (c) tamu tidak melebihi `kapasitas` yang tercatat di tabel `kamar`.
  Mana dijaga apa, dan mana yang tidak bisa memakai `CHECK`? Kenapa?
- **Pertanyaan varian:** Akun pengguna dihapus, tetapi ulasan produk yang ia
  tulis harus tetap tampil sebagai "anonim". Isi keranjang belanjanya tidak
  perlu disimpan. Pilih `ON DELETE` untuk masing-masing, dan apa syarat kolom
  `penulis_id`?
- **Kriteria tuntas:** (a) `CHECK (tgl_keluar > tgl_masuk)`, dua kolom satu
  baris. (b) FK ke `kamar`. (c) tidak bisa `CHECK` karena perlu melihat tabel
  lain (subquery ditolak), jaga lewat transaksi atau trigger. Varian: ulasan
  `SET NULL` dan `penulis_id` harus boleh `NULL` (kalau `NOT NULL`, penghapusan
  akun gagal). Keranjang `CASCADE`.
- **Jawaban keliru yang lazim:** "Semua aturan bisa jadi `CHECK`."
  "`CASCADE` untuk dua-duanya."
- **Fakta di halaman:** `CHECK` hanya melihat baris yang ditulis dan meloloskan
  `NULL`. Aturan "tidak kembar" yang dicek aplikasi (`SELECT` lalu `INSERT`)
  bocor saat dua transaksi berbarengan. `UNIQUE` menutup celah itu (studi kasus
  kursi bioskop).

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tabel kecil dibuat dengan semua
  constraint. Dari enam `INSERT`/`DELETE` yang akan kamu jalankan, mana yang
  gagal, dan nama constraint apa yang muncul di pesan? Setelah `DELETE` order
  yang punya dua item `CASCADE`, berapa item tersisa?
- **Perintah:**
  ```
  pm <<'SQL'
  CREATE TABLE lat_cust (id BIGSERIAL PRIMARY KEY, email VARCHAR(128) NOT NULL UNIQUE, nama VARCHAR(128) NOT NULL);
  CREATE TABLE lat_ord (
    id      BIGSERIAL PRIMARY KEY,
    cust_id BIGINT NOT NULL REFERENCES lat_cust(id),
    status  VARCHAR(16) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','PAID')),
    qty     INTEGER NOT NULL CHECK (qty > 0)
  );
  CREATE TABLE lat_item (
    id      BIGSERIAL PRIMARY KEY,
    ord_id  BIGINT NOT NULL REFERENCES lat_ord(id) ON DELETE CASCADE,
    catatan TEXT
  );
  INSERT INTO lat_cust(email, nama) VALUES ('a@mail.test', 'Aku');
  INSERT INTO lat_ord(cust_id, qty) VALUES (1, 2);
  INSERT INTO lat_item(ord_id) VALUES (1), (1);
  SELECT id, cust_id, status, qty FROM lat_ord;
  SQL
  pm -c "INSERT INTO lat_cust(email, nama) VALUES ('a@mail.test', 'Dobel')"
  pm -c "INSERT INTO lat_cust(email) VALUES ('b@mail.test')"
  pm -c "INSERT INTO lat_ord(cust_id, status, qty) VALUES (1, 'paid', 1)"
  pm -c "INSERT INTO lat_ord(cust_id, qty) VALUES (1, 0)"
  pm -c "INSERT INTO lat_ord(cust_id, qty) VALUES (99, 1)"
  pm -c "DELETE FROM lat_cust WHERE id = 1"
  pm -c "DELETE FROM lat_ord WHERE id = 1" -c "SELECT count(*) AS item_tersisa FROM lat_item"
  pm -c "SELECT conname, contype, pg_get_constraintdef(oid) FROM pg_constraint WHERE conrelid = 'lat_ord'::regclass AND contype IN ('p','f','c') ORDER BY conname"
  pm -c "DROP TABLE lat_item, lat_ord, lat_cust"
  ```
- **Hasil diharapkan:** `SELECT` pertama: `1 | 1 | PENDING | 2` (`DEFAULT`
  bekerja). Lima kegagalan, berurutan: `duplicate key value violates unique
  constraint "lat_cust_email_key"`, `null value in column "nama" of relation
  "lat_cust" violates not-null constraint`, `new row for relation "lat_ord"
  violates check constraint "lat_ord_status_check"`, `... "lat_ord_qty_check"`,
  dan `insert or update on table "lat_ord" violates foreign key constraint
  "lat_ord_cust_id_fkey"`. `DELETE` customer ditolak: `update or delete on
  table "lat_cust" violates foreign key constraint ... Key (id)=(1) is still
  referenced from table "lat_ord"`. `DELETE` order berhasil dan `item_tersisa`
  `0` (`CASCADE`). Daftar constraint: `lat_ord_cust_id_fkey` (f),
  `lat_ord_pkey` (p), `lat_ord_qty_check` (c), `lat_ord_status_check` (c).
  Catatan: nomor `id` yang gagal tetap terpakai. Sequence tidak ikut batal,
  jadi lubang di `id` wajar.
- **Gerbang 2:** Kalau mentee memperkirakan `DELETE` customer berhasil: minta
  ia membaca baris `DETAIL`, lalu menjelaskan kenapa database menolak dan apa
  yang harus dihapus lebih dulu.
