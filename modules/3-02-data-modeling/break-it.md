# Break-it

Hanya di lab (`~/labs/db`, database `idpmodel`). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil
(tabel `orders` berisi 1.200 baris dan constraint terpasang). `pm` harus
terdefinisi. Jangan beri tahu mentee isi sabotase sebelum ia mencoba
mendiagnosis. Keduanya memakai nama tabel dan kolom yang dikunci di `lab.md`.

## Skenario 1: Laporan "order PAID" kurang dari kenyataan
- **Prasyarat:** tugas mandiri lolos review hasil. Baseline: `PAID` 840 baris,
  `PENDING` 360 baris.
- **Sabotase (perintah):** menghapus `CHECK` status lalu mengisi ulang sebagian
  status dengan huruf kecil, meniru skrip import yang melewati aplikasi:
  ```
  pm <<'SQL'
  DO $$
  DECLARE c text;
  BEGIN
    SELECT conname INTO STRICT c FROM pg_constraint
     WHERE conrelid = 'orders'::regclass AND contype = 'c' AND pg_get_constraintdef(oid) ILIKE '%PAID%';
    EXECUTE format('ALTER TABLE orders DROP CONSTRAINT %I', c);
  END $$;
  UPDATE orders SET status = 'paid' WHERE status = 'PAID' AND substr(order_no, 5)::int % 7 = 0;
  SQL
  ```
  Beri tahu mentee: "Finance bilang jumlah order PAID di laporan kurang dari
  yang masuk ke rekening. Query laporannya tidak berubah sejak bulan lalu.
  Cari penyebabnya dan perbaiki."
- **Gejala:** Tidak ada error. `SELECT count(*) FROM orders WHERE status =
  'PAID'` mengembalikan `721`, bukan `840`. `SELECT status, count(*) FROM
  orders GROUP BY 1` menampilkan tiga baris: `PAID` 721, `PENDING` 360,
  `paid` 119. `\d orders` tidak lagi menampilkan check pada `status`.
- **Petunjuk 1 (penuntun):** Kelompokkan order menurut `status`. Berapa nilai
  berbeda yang kamu lihat, dan berapa yang seharusnya sah?
- **Petunjuk 2 (arah):** Skema apa yang dulu menolak nilai itu? Cek `\d orders`
  dan bandingkan dengan `skema.sql` kamu.
- **Akar masalah:** Penjaga di pintu masuk hilang, jadi nilai di luar daftar
  masuk diam-diam. Query laporan tetap benar secara logika, datanya yang
  sudah tidak bersih.
- **Perbaikan benar:** Bersihkan data, lalu pasang kembali constraint:
  ```
  pm -c "UPDATE orders SET status = upper(btrim(status))" -c "ALTER TABLE orders ADD CONSTRAINT orders_status_check CHECK (status IN ('PENDING','PAID'))"
  pm -c "SELECT status, count(*) FROM orders GROUP BY 1 ORDER BY 1"
  pm -c "INSERT INTO orders(order_no, customer_id, status, total_amount, is_express, created_at) VALUES ('X-1', 1, 'paid', 1, false, now())"
  ```
  Hasil: `PAID 840`, `PENDING 360`, dan `INSERT` terakhir gagal di
  `orders_status_check`. Jangan memperbaikinya dengan `WHERE lower(status) =
  'paid'` atau `upper(status)` di semua query: itu menambal satu laporan,
  mengabaikan laporan lain (dan index di `status`), dan data kotor terus
  masuk. Di tabel besar, pakai `ADD CONSTRAINT ... NOT VALID` lalu
  `VALIDATE CONSTRAINT` supaya tidak mengunci lama.
- **Pemulihan lab:** Setelah perbaikan benar, lab sudah bersih. Kalau mentee
  menambal dengan `lower()` saja, jalankan dua `-c` di atas supaya tabel
  kembali ke keadaan semula.
- **Pertanyaan pencegahan:** "Bagaimana kamu mendeteksi ini lebih awal?" (Query
  `GROUP BY status` terjadwal, constraint di migrasi, dan menolak skrip
  import yang tidak melewati jalur yang sama.)

## Skenario 2: Total pendapatan meleset sekian sen
- **Prasyarat:** skenario 1 sudah dipulihkan. Baseline: jumlah `total_amount`
  `50550772.50`.
- **Sabotase (perintah):** meniru rekan yang "menghemat ruang" dengan tipe
  float:
  ```
  pm -c "ALTER TABLE orders ALTER COLUMN total_amount TYPE real USING total_amount::real"
  ```
  Beri tahu mentee: "Rekonsiliasi harian gagal: total order tidak sama dengan
  total item, selisihnya beberapa sen per order. Kemarin cocok."
- **Gejala:** Tidak ada error. Query ini menunjukkan masalahnya:
  ```
  pm -c "SELECT (SELECT sum(total_amount::numeric) FROM orders) AS total_orders, (SELECT sum(quantity * unit_price) FROM order_items) AS total_item"
  pm -c "SELECT count(*) AS order_tidak_cocok FROM orders o JOIN (SELECT order_id, sum(quantity * unit_price) AS t FROM order_items GROUP BY 1) s ON s.order_id = o.id WHERE o.total_amount::numeric <> s.t"
  ```
  `total_orders` `50550802.50` vs `total_item` `50550772.50` (selisih
  `30.00`), dan `order_tidak_cocok` `600`. `\d orders` menunjukkan
  `total_amount` bertipe `real`. `sum(total_amount)` langsung tercetak
  dalam notasi ilmiah (bentuk `5.05...e+07`, digitnya bisa berbeda).
- **Petunjuk 1 (penuntun):** Apa tipe `total_amount` sekarang? Bandingkan
  dengan `skema.sql` kamu.
- **Petunjuk 2 (arah):** Kalau kamu mengubah tipe kembali ke `NUMERIC`, apakah
  nilai yang sudah rusak otomatis pulih? Mana sumber kebenaran total (K4)?
- **Akar masalah:** `real` hanya menyimpan sekitar tujuh digit signifikan,
  jadi nilai seperti `53001.05` disimpan sebagai pendekatan. Mengubah tipe
  kembali memakai nilai yang sudah terpotong.
- **Perbaikan benar:** Dua langkah, urutannya penting:
  ```
  pm -c "ALTER TABLE orders ALTER COLUMN total_amount TYPE numeric(15,2) USING round(total_amount::numeric, 2)"
  pm -c "UPDATE orders o SET total_amount = s.t FROM (SELECT order_id, sum(quantity * unit_price) AS t FROM order_items GROUP BY 1) s WHERE s.order_id = o.id AND o.total_amount <> s.t"
  pm -c "SELECT sum(total_amount) FROM orders"
  ```
  Langkah pertama mengembalikan **tipe**. Hasilnya masih `50550802.50`
  karena nilainya sudah rusak. Langkah kedua menghitung ulang dari
  `order_items` (sumber kebenaran), 600 baris diperbarui, dan jumlahnya
  kembali `50550772.50`. Catatan: `ALTER TYPE` menulis ulang `CHECK
  (total_amount >= 0)` dengan cast ke `double precision`. Ia tetap bekerja,
  tetapi rapikan dengan `DROP` dan `ADD CONSTRAINT` bila perlu. Jangan "memperbaikinya" dengan `ROUND` di query
  laporan atau dengan mengubah tipe tanpa menghitung ulang.
- **Pemulihan lab:** Setelah perbaikan benar, lab bersih. Verifikasi:
  `pm -c "SELECT count(*) FROM orders o WHERE total_amount <> (SELECT sum(quantity * unit_price) FROM order_items i WHERE i.order_id = o.id)"` harus `0`.
- **Pertanyaan pencegahan:** "Bagaimana kamu mencegah perubahan tipe uang
  masuk ke produksi?" (Review migrasi, uji rekonsiliasi `total_amount` vs
  item di CI, dan larangan float untuk uang di konvensi tim.)
