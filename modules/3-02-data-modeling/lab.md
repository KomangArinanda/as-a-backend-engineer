# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/db` (dari 3-01), database `idpmodel`, data legacy sudah termuat
lewat "Persiapan data" di `index.md`. Latihan `lat_*` dari K1 sampai K5 sudah
dibersihkan (`DROP TABLE`). Tabel `transactions` di database `idplab` tidak
disentuh sama sekali. Ini Lab 3.11 di draf: review skema legacy dan pindahkan
ke 3NF.

## Hasil akhir
Di `idpmodel`: skema 3NF (`customers`, `products`, `orders`, `order_items`)
berisi semua data `orders_legacy`, dipindahkan lewat satu `migrasi.sql` dalam
satu transaksi. Plus `TEMUAN.md` (masalah skema lama) dan `HASIL.md`
(verifikasi). `orders_legacy` tetap ada sebagai sumber, jangan dihapus.

## Langkah
1. **Review (`TEMUAN.md`).** Baca `\d orders_legacy` dan jalankan query untuk
   membuktikan masalahnya. Catat **minimal enam** masalah. Tiap temuan satu bagian
   `## n. <masalah>` berisi tiga baris: `Bukti:` (perintah dan hasil singkat),
   `Risiko:` (anomali atau dampaknya), `Perbaikan:` (di skema baru). Masalah yang diperiksa harus mencakup normalisasi,
   tipe data, dan constraint.
2. **Rancang (`sql/skema.sql`).** Tulis `CREATE TABLE` 3NF dengan nama dan
   kolom yang dikunci ini (kolom lain boleh kamu tambah):

   | Tabel | Kolom wajib |
   |---|---|
   | `customers` | `id`, `email`, `full_name` |
   | `products` | `id`, `name`, `price` |
   | `orders` | `id`, `order_no`, `customer_id`, `status`, `is_express`, `total_amount`, `created_at` |
   | `order_items` | `id`, `order_id`, `product_id`, `quantity`, `unit_price` |

   Aturan: `id` semua tabel `BIGSERIAL` primary key. `email` dan `order_no`
   `UNIQUE`. Uang `NUMERIC(15,2)` (harga produk `NUMERIC(12,2)`). `status`
   dibatasi `CHECK` hanya `'PENDING'` dan `'PAID'`. `is_express` boolean.
   `created_at` `TIMESTAMPTZ`. `quantity` harus lebih dari nol. Satu produk
   hanya sekali per order (`UNIQUE (order_id, product_id)`). Semua FK ada,
   item ikut terhapus bila order dihapus. Semua kolom `NOT NULL`. Tulis juga
   index di sisi FK yang butuh (K5). Jalankan `pm -f /sql/skema.sql`.
3. **Pindahkan (`sql/migrasi.sql`).** Satu berkas, satu transaksi
   (`BEGIN; ... COMMIT;`), hanya `INSERT ... SELECT` dari `orders_legacy` dan
   `price_list_legacy`. Urutannya mengikuti FK. Aturan pembersihan: email
   `lower(btrim(...))` menentukan pelanggan, nama diambil dari order **terbaru**
   pelanggan itu dengan spasi dirapikan dan huruf awal kapital; `status` dibersihkan
   ke dua nilai sah; `'Y'/'N'` menjadi boolean; `created_at` legacy adalah jam
   WIB dan harus menjadi `TIMESTAMPTZ`; `total_amount` dibulatkan dua desimal;
   `item_names` dipecah menjadi baris item, nama yang sama berulang dalam satu
   order menjadi `quantity`; `unit_price` diambil dari `price_list_legacy` saat migrasi (snapshot).
4. **Verifikasi (`HASIL.md`).** Buktikan dengan query, lalu tulis hasilnya:
   jumlah order sama dengan legacy; jumlah pelanggan, produk, dan item; jumlah
   per `status`; total per pelanggan sama dengan legacy (selisih di bawah
   `0.01`); `total_amount` tiap order sama dengan jumlah `quantity * unit_price`
   itemnya; tidak ada baris yatim. Jalankan `migrasi.sql` sekali lagi: harus
   gagal (UNIQUE) dan jumlah baris tidak berubah.
5. **Uji penjaga.** Jalankan satu `INSERT` yang harus ditolak untuk masing-
   masing: `status 'paid'`, `quantity 0`, email kembar, `customer_id`
   yang tidak ada. Catat nama constraint di pesan error ke `HASIL.md`.
6. **Konsistensi total (opsional, K4).** Tulis query uji "order yang
   `total_amount`-nya tidak sama dengan jumlah itemnya" (harus nol baris).
   Bonus: satu trigger yang menjadi satu-satunya penulis `total_amount`.
7. **HASIL.md (tambahan, kata sendiri, 4 sampai 6 baris):** apa yang tadinya
   salah di legacy dan sekarang ditolak database; di mana kamu memutuskan
   `total_amount` boleh denormal dan siapa sumber kebenarannya; satu hal yang
   masih bisa lolos walau semua constraint ada.

## Petunjuk khusus modul
- Langkah 1 macet: "Ambil satu baris dan baca dengan teliti. Kolom mana yang
  berisi lebih dari satu fakta? Kolom mana yang tipenya tidak cocok dengan
  isinya? Apa yang bisa kamu `INSERT` ke tabel ini yang seharusnya ditolak?"
- Langkah 1, kurang dari enam: "Periksa tiap kolom: tipe, nullable, apa yang
  terjadi bila dua order punya `order_no` sama, dan siapa yang menjaga
  ejaan `status`."
- Langkah 2 macet: "Mulai dari pertanyaan 'satu fakta ini milik siapa?'
  Alamat email milik siapa? Harga produk milik siapa? Harga yang tertera di
  order milik siapa?"
- Langkah 3, pelanggan terlalu banyak: "Berapa nilai berbeda yang kamu dapat
  dari `count(DISTINCT customer_email)` mentah? Apa yang harus kamu lakukan
  pada email sebelum dihitung?"
- Langkah 3, nama pelanggan: "`SELECT DISTINCT ON (...)` mengambil satu baris
  pertama per kelompok. Urutan `ORDER BY` menentukan baris mana yang menang."
- Langkah 3, memecah item: "`string_to_table(teks, ',')` mengubah satu teks
  jadi banyak baris. Pakai di `CROSS JOIN LATERAL`. Spasi setelah koma
  jadi masalah apa?"
- Langkah 3, `order_id` item tidak ketemu: "Tabel `orders` baru punya `id`
  sendiri. Apa yang tersisa dari legacy yang bisa kamu pakai untuk
  menghubungkan item ke order baru?"
- Langkah 3, `UNIQUE` gagal di `order_items`: "Dua `Es Jeruk` dalam satu
  order: berapa baris yang seharusnya masuk? Apa yang kamu hitung?"
- Langkah 4, total pelanggan beda sedikit: "Bandingkan dengan toleransi, bukan
  `=`. Kenapa angka legacy tidak persis sama?"
