# K1. Normalisasi: 1NF, 2NF, 3NF lewat anomali nyata [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Normalisasi bukan hafalan bentuk normal. Ia menjawab satu
  pertanyaan: **satu fakta disimpan di berapa tempat?** Di `orders_legacy`,
  fakta "email `user1@mail.test` milik Sari Santoso" tertulis ulang di tiap
  order Sari. Fakta yang tersimpan di banyak tempat bisa menjadi tidak
  sepakat dan menimbulkan tiga **anomali**: update, insert, delete.
- **Mekanisme:** Tiga aturan, masing-masing dalam satu kalimat.
  **1NF:** tiap sel berisi satu nilai atomik. `item_names` berisi daftar
  dipisah koma, jadi melanggar. **2NF:** tiap kolom non-kunci bergantung pada
  **seluruh** kunci, bukan sebagian. Pada tabel baris item dengan kunci
  `(order_id, produk)`, harga katalog hanya bergantung pada produk, jadi ia
  milik tabel produk. **3NF:** kolom non-kunci tidak bergantung pada kolom
  non-kunci lain. Di sini `order_id` menentukan `customer_email`, dan
  `customer_email` menentukan `customer_name`. Nama bergantung pada order
  hanya lewat email (dependensi transitif), jadi nama milik tabel
  `customers`. Cara memeriksanya: tanya "kalau nilai ini saya ubah, berapa
  baris yang harus ikut diubah?" Jawaban lebih dari satu adalah tanda bahaya.
  Anomali: **update** (ubah nama di satu baris, sembilan baris lain tetap
  lama), **insert** (pelanggan baru tidak bisa dicatat tanpa membuat order
  palsu), **delete** (menghapus satu-satunya order pelanggan ikut
  menghapus pelanggannya).
- **Analogi:** Buku telepon yang menulis nomor yang sama di tiap halaman
  tempat nama itu muncul. Ganti nomor di satu halaman dan sisanya basi.
  Analogi ini berhenti di satu titik: buku cetak tidak bisa mencegah salah
  ketik, sedangkan database bisa, lewat constraint (K3).
- **Contoh konkret:** Sari Santoso punya 10 order. Kamu mengubah nama di
  order 1 dan sembilan lainnya tetap lama. Mana yang benar? Database tidak
  tahu, karena tidak ada satu tempat yang menjadi sumber kebenaran.
- **Salah kaprah umum:** (1) "Normalisasi membuat query lebih lambat karena
  banyak JOIN." JOIN pada kunci yang ter-index murah, dan data yang
  tidak konsisten jauh lebih mahal. (2) "3NF berarti satu tabel per entitas
  secara kaku." Ia aturan tentang dependensi, bukan jumlah tabel. (3)
  "Anomali hanya terjadi kalau ada bug aplikasi." Tidak: dua pengguna sah
  yang mengetik ejaan berbeda sudah cukup.
- **Pendalaman:** [S] BCNF, 4NF: ada, jarang menjadi masalah sehari-hari.
  [S] Kunci alami vs surrogate (`BIGSERIAL`). [B] Kapan menormalisasi
  sampai 5NF tidak sepadan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tabel `janji_temu(id_janji, id_dokter, nama_dokter, id_poli,
  nama_poli, lantai_poli)`, satu dokter bertugas di satu poli. Tulis rantai
  ketergantungannya. Apa yang terjadi kalau satu-satunya janji di sebuah poli
  dibatalkan lalu barisnya dihapus, dan bagaimana mencatat poli baru yang belum
  punya dokter? Pecah tabelnya.
- **Pertanyaan varian:** Tabel `nilai(nim, kode_matkul, nilai, nama_mahasiswa,
  sks_matkul)` berkunci `(nim, kode_matkul)`. Kolom mana yang berada di tempat
  yang salah, kenapa, apa yang rusak saat SKS satu mata kuliah diubah lewat satu
  baris, dan jadi tabel apa saja?
- **Kriteria tuntas:** `id_janji` menentukan `id_dokter`, `id_dokter` menentukan
  `id_poli` (dan `nama_dokter`), `id_poli` menentukan `nama_poli` dan
  `lantai_poli` (transitif, melanggar 3NF). Menghapus janji itu ikut menghapus
  data poli dan dokternya (delete), dan poli tanpa janji tidak punya tempat
  (insert). Pecah: `poli`, `dokter(id_poli)`, `janji_temu(id_dokter)`. Varian:
  `nama_mahasiswa` hanya bergantung pada `nim`, `sks_matkul` hanya pada
  `kode_matkul`, keduanya bagian dari kunci (melanggar 2NF). Mengubah SKS di satu
  baris membuat satu mata kuliah punya dua SKS. Pecah: `mahasiswa`,
  `mata_kuliah`, `nilai(nim, kode_matkul, nilai)`.
- **Jawaban keliru yang lazim:** "Semua bergantung pada `id_janji`, jadi sudah
  3NF." "Cukup `UPDATE` semua baris yang SKS-nya beda."
- **Catatan halaman:** contoh halaman memakai peminjaman perpustakaan dan kelas
  pelatihan, bukan `orders_legacy`, supaya tugas mandiri tidak terjawab. Halaman
  juga menyebut kunci alami vs pengganti dan bahwa tabel berkunci satu kolom
  tidak bisa melanggar 2NF.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa nama berbeda yang tertulis
  untuk pelanggan `user1@mail.test` sebelum dan sesudah kamu merapikan spasi
  dan huruf besar? Kalau kamu menghapus order 1198, apakah pelanggannya
  masih ada? Kalau kamu menambah pelanggan tanpa order, kolom apa yang
  terpaksa berisi `NULL`?
- **Perintah:** (di `~/labs/db`, `pm` sudah didefinisikan dan data legacy termuat)
  ```
  pm -c '\d orders_legacy'
  pm -c "SELECT count(*) AS baris, count(DISTINCT customer_email) AS email_mentah, count(DISTINCT lower(btrim(customer_email))) AS email_bersih, count(DISTINCT customer_name) AS nama_mentah FROM orders_legacy"
  pm -c "SELECT customer_name, count(*) FROM orders_legacy WHERE lower(btrim(customer_email)) = 'user1@mail.test' GROUP BY 1 ORDER BY 1"
  ```
  Tiga anomali, masing-masing di dalam transaksi yang di-`ROLLBACK`:
  ```
  pm <<'SQL'
  BEGIN;
  UPDATE orders_legacy SET customer_name = 'Sari Santoso-Baru' WHERE order_id = 1;
  SELECT count(DISTINCT customer_name) AS ejaan_nama FROM orders_legacy WHERE lower(btrim(customer_email)) = 'user1@mail.test';
  ROLLBACK;
  BEGIN;
  INSERT INTO orders_legacy (order_id, customer_name, customer_email) VALUES (9001, 'Calon Baru', 'calon@mail.test');
  SELECT order_id, order_no, status, total_amount FROM orders_legacy WHERE order_id = 9001;
  ROLLBACK;
  BEGIN;
  DELETE FROM orders_legacy WHERE order_id = 1198;
  SELECT count(*) AS pelanggan_tersisa FROM orders_legacy WHERE lower(btrim(customer_email)) = 'user121@mail.test';
  ROLLBACK;
  SQL
  ```
  Lalu 1NF dan dependensi:
  ```
  pm -c "SELECT count(DISTINCT x) AS item_mentah, count(DISTINCT btrim(x)) AS item_bersih FROM orders_legacy, string_to_table(item_names, ',') AS t(x)"
  pm -c "SELECT count(*) AS email_dengan_lebih_dari_satu_nama FROM (SELECT 1 FROM orders_legacy GROUP BY lower(btrim(customer_email)) HAVING count(DISTINCT initcap(regexp_replace(btrim(customer_name), '\s+', ' ', 'g'))) > 1) x"
  ```
- **Hasil diharapkan:** `\d orders_legacy` menampilkan sembilan kolom, hanya
  `order_id` yang `not null`, hanya satu index (`orders_legacy_pkey`), dan
  `total_amount` bertipe `double precision`. Hitungan: `1200 | 363 | 123 | 363`
  (123 pelanggan nyata, 363 ejaan email dan 363 ejaan nama). Untuk
  `user1@mail.test`: tiga ejaan nama (`Sari Santoso`, `Sari  Santoso` dengan
  dua spasi, `sari santoso`) dengan jumlah baris 4, 3, 3 (total 10 baris).
  Anomali update: `ejaan_nama` naik dari 3 menjadi 4. Insert: baris 9001 ada
  dengan `order_no`, `status`, `total_amount` kosong (order palsu). Delete:
  `pelanggan_tersisa` = `0`, pelanggan hilang tanpa jejak. `item_mentah` `10`
  vs `item_bersih` `8`: dua ejaan ekstra karena spasi setelah koma. Terakhir,
  `0`: setelah dirapikan, satu email tepat satu nama, jadi nama memang
  milik email (dependensi transitif), dan `customers` adalah tempatnya.
- **Gerbang 2:** Kalau mentee menjawab "masih tiga nama": minta ia menjalankan
  ulang dengan `initcap(regexp_replace(btrim(customer_name), '\s+', ' ', 'g'))`
  dan menjelaskan kenapa tiga ejaan itu sebenarnya satu fakta.
