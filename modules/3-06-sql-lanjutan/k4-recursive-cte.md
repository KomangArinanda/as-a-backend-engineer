# K4. Recursive CTE: hierarki, jalur, dan penghentian [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Data berhierarki disimpan sebagai tabel dengan kolom penunjuk ke
  induk: `categories(id, parent_id, name)`, struktur organisasi, balasan
  komentar. `JOIN` biasa hanya melompat satu tingkat. **Recursive CTE**
  menelusuri pohon sedalam apa pun dalam satu statement: dari satu atau
  beberapa titik awal, ia terus mengambil "anak dari baris yang baru
  kutemukan" sampai tidak ada lagi.
- **Mekanisme:** Bentuknya tiga bagian: `WITH RECURSIVE pohon AS ( <anchor>
  UNION ALL <langkah rekursif> )`. **Anchor** adalah SELECT biasa yang
  menentukan titik awal (misalnya baris dengan `parent_id IS NULL`).
  **Langkah rekursif** meng-JOIN tabel dengan CTE itu sendiri
  (`c.parent_id = pohon.id`) dan membawa kolom turunan: `depth + 1` untuk
  kedalaman, `jalur || c.id` untuk jalur. Cara jalannya: anchor menghasilkan
  baris awal. Lalu langkah rekursif dijalankan **hanya atas baris dari putaran
  sebelumnya** (di plan: `WorkTable Scan`), menghasilkan putaran berikutnya.
  Berhenti saat satu putaran tidak menghasilkan baris. **Rekursi tidak peduli
  data berputar.** Kalau `parent_id` membentuk siklus (A anak B, B anak C, C
  anak A), putaran tidak pernah kosong dan query berjalan sampai kamu
  menghentikannya, sambil menulis baris sementara ke disk. Empat proteksi:
  (1) klausa `CYCLE id SET is_cycle USING jejak`: database mencatat jalur,
  menandai baris yang kembali ke simpul yang sudah dilewati
  (`is_cycle = true`), dan **tidak memperluasnya lagi**. (2) Manual: bawa
  `ARRAY[id]` dan tolak langkah dengan `WHERE c.id <> ALL (jalur)`.
  (3) Batas kedalaman: `WHERE depth < 10`, jaring pengaman terakhir. (4) `UNION`
  (bukan `UNION ALL`) membuang baris ganda dan menghentikan siklus **hanya
  kalau baris tidak membawa kolom yang selalu berubah** seperti `depth`.
  Selain itu pasang `statement_timeout` untuk query yang bisa tersesat.
  Untuk mengurutkan hasil depth-first ada `SEARCH DEPTH FIRST BY id SET urut`.
  Constraint tidak cukup: `CHECK (parent_id <> id)` menolak simpul yang
  menunjuk dirinya, tetapi tidak bisa menolak siklus dua atau lebih simpul.
- **Analogi:** Menyusuri silsilah keluarga: tulis nama leluhur, lalu cari
  anak-anaknya, lalu anak dari anak itu. Berhenti saat tidak ada anak baru.
  Kalau silsilahnya keliru dan seseorang tercatat sebagai anak dari cucunya
  sendiri, kamu akan mengulang nama yang sama selamanya, kecuali kamu mencatat
  siapa saja yang sudah ditulis. Analogi berhenti di sini: database tidak
  punya intuisi bahwa "nama ini sudah pernah kutulis".
- **Salah kaprah umum:** (1) "Recursive CTE pasti berhenti karena datanya
  terbatas." Hanya kalau datanya benar-benar pohon. (2) "Batas kedalaman
  sudah aman." Ia membatasi waktu, tetapi hasilnya tetap berisi baris
  siklus dan tidak memberi tahu kamu ada data rusak. (3) "Anchor `parent_id
  IS NULL` selalu mengambil semua." Kalau sebuah root dirusak menjadi anak
  turunannya, ia tidak punya `NULL` lagi, dan satu subpohon hilang diam-diam.
- **Pendalaman:** [S] menelusuri **ke atas** (breadcrumb) dengan membalik
  join. [B] materialized path dan `ltree` sebagai alternatif untuk pohon
  yang jarang berubah.

## Studi kasus di halaman
Ringkasan untuk mentor: grup bersarang tanpa siklus, tetapi satu subgrup
dipakai dua grup, sehingga `UNION ALL` menghitung 6 anggota padahal 4 orang.
Perbaikan: `UNION` (baris hanya membawa nama) atau `DISTINCT` di luar.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tabel `karyawan` berisi `(id, atasan_id)`: `(10, NULL),
  (11, 10), (12, 10), (13, 12)`. Kamu menelusuri **ke atas** mulai dari 13.
  Apa isi tiap putaran dan kapan berhenti? Lalu seseorang mengubah atasan 10
  menjadi 12. Apa yang terjadi, dan proteksi apa yang kamu pasang?
- **Pertanyaan varian:** Komentar berbalas harus tampil induk sebelum balasan,
  dan sesama balasan urut menurut **waktu dibuat**, bukan `id`. Apa yang kamu
  bawa di tiap putaran atau tulis supaya urutannya benar?
- **Kriteria tuntas:** Putaran: {13}, {12}, {10}, lalu kosong. Setelah diubah:
  {13}, {12}, {10}, {12}, {10}, dan seterusnya (siklus 12 dan 10, 13 di
  luarnya). Proteksi: `CYCLE id SET ... USING ...` atau array jalur, plus
  `statement_timeout`, lalu perbaiki datanya. Varian: jalur yang berisi kunci
  urut dari waktu (misalnya nomor urut per induk berdasarkan waktu, lalu id)
  atau `SEARCH DEPTH FIRST BY dibuat_pada, id SET urut` dan `ORDER BY urut`.
- **Jawaban keliru yang lazim:** "Pakai `LIMIT` di luar." "`ORDER BY waktu`
  saja" (balasan terpisah dari induknya).

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Pohon 85 kategori dengan tiga sampai
  empat tingkat: berapa baris di tiap kedalaman? Berapa turunan root
  `Elektronik`? Tabel kecil `kel` berisi siklus tiga simpul: query tanpa
  proteksi apa yang terjadi, dan dengan `UNION`, `CYCLE`, array jalur?
- **Perintah:** (di `~/labs/db`)
  ```
  cat > sql/categories.sql <<'SQL'
  \set ON_ERROR_STOP on
  BEGIN;
  DROP TABLE IF EXISTS categories;
  CREATE TABLE categories (
      id        INT PRIMARY KEY,
      parent_id INT REFERENCES categories (id),
      name      VARCHAR(40) NOT NULL,
      CHECK (parent_id <> id)
  );
  INSERT INTO categories (id, parent_id, name)
  SELECT n,
         CASE WHEN n <= 5  THEN NULL
              WHEN n <= 25 THEN 1 + (n - 6) / 4
              WHEN n <= 65 THEN 6 + (n - 26) / 2
              ELSE 26 + (n - 66) * 2 END,
         CASE n WHEN 1 THEN 'Elektronik' WHEN 2 THEN 'Fashion' WHEN 3 THEN 'Rumah Tangga'
                WHEN 4 THEN 'Makanan' WHEN 5 THEN 'Olahraga'
                ELSE 'Kategori ' || n END
  FROM generate_series(1, 85) AS n;
  COMMIT;
  ANALYZE categories;
  SQL
  pl -f /sql/categories.sql
  pl -c "SELECT depth, count(*) FROM (WITH RECURSIVE pohon AS (SELECT id, 1 AS depth FROM categories WHERE parent_id IS NULL UNION ALL SELECT c.id, p.depth + 1 FROM categories c JOIN pohon p ON c.parent_id = p.id) SELECT * FROM pohon) x GROUP BY depth ORDER BY depth"
  pl -c "WITH RECURSIVE pohon AS (SELECT id, name, 1 AS depth, ARRAY[id] AS jalur FROM categories WHERE id = 1 UNION ALL SELECT c.id, c.name, p.depth + 1, p.jalur || c.id FROM categories c JOIN pohon p ON c.parent_id = p.id) SELECT repeat('  ', depth - 1) || name AS pohon, jalur FROM pohon ORDER BY jalur LIMIT 7"
  pl -c "WITH RECURSIVE naik AS (SELECT id, parent_id, name, 1 AS langkah FROM categories WHERE id = 66 UNION ALL SELECT c.id, c.parent_id, c.name, n.langkah + 1 FROM categories c JOIN naik n ON c.id = n.parent_id) SELECT string_agg(name, ' < ' ORDER BY langkah) AS jalur FROM naik"
  ex "WITH RECURSIVE pohon AS (SELECT id, 1 AS depth FROM categories WHERE parent_id IS NULL UNION ALL SELECT c.id, p.depth + 1 FROM categories c JOIN pohon p ON c.parent_id = p.id) SELECT count(*) FROM pohon"
  pl -c "CREATE TABLE kel (id int PRIMARY KEY, parent_id int)" -c "INSERT INTO kel VALUES (1,3),(2,1),(3,2)"
  echo "== tanpa proteksi"; pl -c "SET statement_timeout = '2s'" -c "WITH RECURSIVE t AS (SELECT id, 1 AS depth FROM kel WHERE id = 1 UNION ALL SELECT k.id, t.depth + 1 FROM kel k JOIN t ON k.parent_id = t.id) SELECT count(*), max(depth) FROM t" 2>&1 | tail -1
  echo "== UNION tanpa depth"; pl -c "WITH RECURSIVE t AS (SELECT id FROM kel WHERE id = 1 UNION SELECT k.id FROM kel k JOIN t ON k.parent_id = t.id) SELECT id FROM t ORDER BY id"
  echo "== UNION dengan depth"; pl -c "SET statement_timeout = '2s'" -c "WITH RECURSIVE t AS (SELECT id, 1 AS depth FROM kel WHERE id = 1 UNION SELECT k.id, t.depth + 1 FROM kel k JOIN t ON k.parent_id = t.id) SELECT count(*) FROM t" 2>&1 | tail -1
  echo "== CYCLE"; pl -c "WITH RECURSIVE t AS (SELECT id, 1 AS depth FROM kel WHERE id = 1 UNION ALL SELECT k.id, t.depth + 1 FROM kel k JOIN t ON k.parent_id = t.id) CYCLE id SET is_cycle USING jejak SELECT id, depth, is_cycle FROM t"
  echo "== array jalur"; pl -c "WITH RECURSIVE t AS (SELECT id, 1 AS depth, ARRAY[id] AS jejak FROM kel WHERE id = 1 UNION ALL SELECT k.id, t.depth + 1, t.jejak || k.id FROM kel k JOIN t ON k.parent_id = t.id WHERE k.id <> ALL (t.jejak)) SELECT id, depth, jejak FROM t"
  echo "== batas depth"; pl -c "WITH RECURSIVE t AS (SELECT id, 1 AS depth FROM kel WHERE id = 1 UNION ALL SELECT k.id, t.depth + 1 FROM kel k JOIN t ON k.parent_id = t.id WHERE t.depth < 5) SELECT id, depth FROM t"
  pl -c "DROP TABLE kel"
  ```
- **Hasil diharapkan:** `INSERT 0 85`. Per kedalaman: `1|5`, `2|20`, `3|40`, `4|20`.
  Pohon indentasi dimulai `Elektronik`, `  Kategori 6`, `    Kategori 26`, `      Kategori 66`,
  `    Kategori 27`, `  Kategori 7`, `    Kategori 28` (induk sebelum anak, saudara
  menurut `id`). Breadcrumb: `Kategori 66 < Kategori 26 < Kategori 6 < Elektronik`.
  Plan: `CTE pohon` berisi `Recursive Union` dengan `WorkTable Scan`, `Execution
  Time` kurang dari 1 ms. `kel`: tanpa proteksi `ERROR:  canceling statement due
  to statement timeout`. `UNION` tanpa `depth`: tiga baris (1, 2, 3), berhenti.
  `UNION` dengan `depth`: timeout lagi (setiap putaran punya `depth` baru, jadi
  tidak pernah dianggap ganda). `CYCLE`: empat baris, baris keempat id 1 dengan
  `is_cycle` `t`. Array jalur: tiga baris. Batas depth: lima baris (1, 2, 3, 1, 2),
  hasil menyesatkan tetapi berhenti.
- **Gerbang 2:** Kalau mentee menduga `UNION` selalu cukup: minta ia menunjuk
  kenapa `depth` membuat dua baris `id = 1` dianggap berbeda.
