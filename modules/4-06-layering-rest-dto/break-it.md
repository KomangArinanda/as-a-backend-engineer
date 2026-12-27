# Break-it

Hanya di lab (`~/labs/spring/4-06`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `A` terisi, dan fungsi dari
Persiapan terdefinisi. Sabotase berupa **satu berkas baru** di `controller/`. Jangan beri tahu
mentee isinya sebelum dia mencoba mendiagnosis. `C=src/main/java/lab/idp/toko/controller`.

## Skenario 1: "Endpoint cetak struk" dari rekan
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-06 && C=src/main/java/lab/idp/toko/controller
  cp $A/breakit/CetakController.java $C/
  nyala
  curl -s -o struk.json -w 'status %{http_code} byte %{size_download}\n' localhost:$APP_PORT/api/v1/cetak/orders/1
  ```
  Beri tahu mentee: "Tim mobile bilang endpoint cetak menjawab `200` tetapi aplikasinya crash
  saat membaca. Tim keamanan juga menanyakan sesuatu tentang isinya. Selidiki `struk.json`."
- **Gejala:** `200` dengan puluhan ribu byte, `head -c 300 struk.json` menunjukkan objek yang bersarang berulang (JSON-nya sendiri masih valid), log berisi
  `Document nesting depth (501)`, dan `grep -c internalNote struk.json` bukan `0`.
- **Petunjuk 1 (penuntun):** Baca 300 byte pertama (`head -c 300`). Field apa yang tidak
  seharusnya ada, dan bentuk apa yang berulang?
- **Petunjuk 2 (arah):** Tipe apa yang dikembalikan endpoint itu? Siapa yang memutuskan isi JSON?
- **Akar masalah:** controller mengembalikan entity: relasi dua arah berputar tanpa ujung dan
  semua getter, termasuk `internalNote`, ikut keluar. Status sudah `200` saat serialisasi gagal.
- **Perbaikan benar:** endpoint memanggil service dan mengembalikan response DTO lewat mapper
  (boleh memakai ulang method detailmu); controller tidak lagi menyebut repository atau entity.
  Bukti: JSON valid, `internalNote` tidak ada, `./mvnw clean test` hijau. **Bukan perbaikan:**
  `@JsonIgnore` di relasi atau `internalNote`, `EAGER`, atau menaikkan batas kedalaman Jackson.
- **Pemulihan lab:**
  ```
  mati; rm -f $C/CetakController.java struk.json
  ./mvnw -q -DskipTests clean compile
  ```
- **Pertanyaan pencegahan:** "Apa yang seharusnya menangkap ini sebelum mobile?" (`./mvnw test` di
  CI: aturan controller tidak memakai entity.)

## Skenario 2: Order di atas batas muncul di database
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cp $A/breakit/ImporController.java $C/
  nyala
  api /api/v1/impor/orders -H 'Content-Type: application/json' -d '{"customerId":1,"items":[{"productName":"Kopi Susu","quantity":100,"unitPrice":18000}]}'
  ```
  Beri tahu mentee: "Finance menemukan order di atas satu juta, padahal `POST /api/v1/orders`
  menolaknya. Cari pintu yang lain, perbaiki, dan cegah terulang."
- **Gejala:** `pm -tAc "SELECT count(*) FROM orders WHERE total_amount > 1000000"` bukan `0`.
- **Petunjuk 1 (penuntun):** Siapa saja yang bisa memanggil `save` untuk `Order`?
  (`grep -rn 'save(' src/main/java`)
- **Petunjuk 2 (arah):** Jalankan `./mvnw clean test`. Aturan mana yang merah, dan apa alasannya?
- **Akar masalah:** controller memanggil repository langsung, jadi aturan di service terlewati.
- **Perbaikan benar:** endpoint impor memanggil method service yang sama dengan `POST` biasa;
  `422` untuk permintaan tadi; `./mvnw clean test` hijau. Data yang sudah masuk ditangani
  terpisah (di lab: hapus). **Bukan perbaikan:** menyalin `if` batas ke controller, atau
  menonaktifkan aturan ArchUnit.
- **Pemulihan lab:**
  ```
  mati; rm -f $C/ImporController.java
  pm -c "DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE total_amount > 1000000)" -c "DELETE FROM orders WHERE total_amount > 1000000"
  ./mvnw -q -DskipTests clean compile
  ```
- **Pertanyaan pencegahan:** "Aturan ini juga bisa dijaga di database? Apa untung ruginya?"
  (`CHECK` pada `total_amount` menahan semua jalur, tetapi aturan yang sering berubah jadi migrasi.)
