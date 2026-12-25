# Break-it

Hanya di lab (`~/labs/spring/4-07`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `A` terisi, dan fungsi dari
Persiapan terdefinisi. Jangan beri tahu mentee isi berkas sabotase sebelum dia mendiagnosis.
`C=src/main/java/lab/idp/toko/controller`.

## Skenario 1: "Endpoint impor" dari rekan
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-07 && C=src/main/java/lab/idp/toko/controller
  cp $A/breakit/ImporController.java $C/
  nyala
  api /api/v1/impor/orders -H "$J" -d '{"customerId":1,"items":[{"productName":" ","quantity":1,"unitPrice":-5000}]}'
  api /api/v1/orders -H "$J" -d '{"customerId":1,"items":[{"productName":" ","quantity":1,"unitPrice":-5000}]}' | tail -1
  pm -tAc "SELECT count(*) FROM orders WHERE total_amount <= 0"
  ```
  Beri tahu mentee: "Finance menemukan order bertotal negatif. `POST /api/v1/orders` menolaknya.
  Cari pintunya, tutup, dan pastikan data seperti itu mustahil tersimpan."
- **Gejala:** endpoint impor menjawab `200` dan menyimpan; `POST` biasa `400`; hitungan `1`.
- **Petunjuk 1 (penuntun):** Endpoint apa saja yang memanggil `service.buat`?
  (`grep -rn 'service.buat' src/main/java`)
- **Petunjuk 2 (arah):** Anotasi di DTO dibaca oleh siapa? Dan kalau pintu ketiga lupa lagi,
  lapisan mana yang masih menahan?
- **Akar masalah:** validasi menempel pada satu endpoint (`@Valid` tidak ada di impor), dan
  database tidak punya constraint untuk harga dan nama.
- **Perbaikan benar:** (1) `@Valid` di endpoint impor (semua pintu masuk divalidasi sama);
  (2) bersihkan data buruk, lalu constraint lewat migrasi baru:
  ```
  pm -c "DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE total_amount <= 0)" -c "DELETE FROM orders WHERE total_amount <= 0"
  cat > src/main/resources/db/migration/V3__constraint_item.sql <<'EOF'
  ALTER TABLE order_items
      ADD CONSTRAINT chk_item_harga CHECK (unit_price > 0),
      ADD CONSTRAINT chk_item_produk CHECK (btrim(product_name) <> '');
  EOF
  ```
  Bukti: impor buruk `400`; `INSERT` langsung lewat `pm` dengan harga negatif ditolak database.
  **Bukan perbaikan:** `if` di controller impor, atau constraint saja tanpa validasi (klien hanya
  mendapat `500`). Kalau data buruk belum dibersihkan, migrasi gagal dan aplikasi tidak start:
  biarkan mentee membaca `check constraint "chk_item_harga" ... is violated by some row` di `app.log`.
- **Pemulihan lab:** endpoint impor dibuang; migrasi V3 dan constraint boleh tetap.
  ```
  mati; rm -f $C/ImporController.java
  pm -c "DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE total_amount <= 0)" -c "DELETE FROM orders WHERE total_amount <= 0"
  ```
- **Pertanyaan pencegahan:** "Bagaimana reviewer atau CI tahu ada `@RequestBody` tanpa `@Valid`?"

## Skenario 2: Monitoring hijau, semua pelanggan mengeluh
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** jalankan aplikasi **dulu**, baru ubah skemanya (meniru migrasi yang
  mendahului deploy).
  ```
  cp $A/breakit/DaruratAdvice.java $C/
  nyala
  pm -c "ALTER TABLE orders RENAME COLUMN status TO order_status"
  api /api/v1/orders/1
  sh $A/uji.sh
  ```
  Beri tahu mentee: "Dashboard bilang nol error. Customer service bilang tidak ada yang bisa
  membuka order. Keduanya benar."
- **Gejala:** `200` dengan `success:false` dan `message` berisi potongan SQL serta nama kolom;
  semua baris `uji.sh` berstatus `200`.
- **Petunjuk 1 (penuntun):** Monitoring membaca apa dari respons? Body itu dibuat oleh siapa?
  (`grep -rn 'ExceptionHandler' src/main/java`)
- **Petunjuk 2 (arah):** Dua advice menangani `Exception`. Yang mana menang, dan kenapa?
- **Akar masalah:** dua masalah bertumpuk. Kolom diganti namanya sehingga query gagal, dan advice
  berprioritas tertinggi mengubah semua kegagalan menjadi `200` berisi pesan internal.
- **Perbaikan benar:** hapus advice itu (satu pintu penanganan error: milikmu), pastikan `500`
  generik dengan `errorId` muncul dan log memuat penyebabnya, **lalu** perbaiki skema
  berdasarkan log. Ringkasnya:
  ```
  mati; rm -f $C/DaruratAdvice.java; nyala
  ```
  `nyala` gagal karena `ddl-auto=validate` menemukan kolom hilang: itu informasi, bukan bencana.
  Kembalikan kolom lalu jalankan lagi (perintah di Pemulihan). **Bukan perbaikan:** menyaring
  kata `SELECT` dari pesan, atau tetap `200` dengan pesan yang lebih sopan.
- **Pemulihan lab:**
  ```
  mati; rm -f $C/DaruratAdvice.java
  pm -c "ALTER TABLE orders RENAME COLUMN order_status TO status"
  nyala && sh $A/uji.sh; mati
  ```
- **Pertanyaan pencegahan:** "Alarm apa yang tetap berbunyi walau ada yang membungkus error
  menjadi `200`? Dan bagaimana mengubah nama kolom tanpa mematahkan versi aplikasi yang sedang
  jalan (4-05)?"
