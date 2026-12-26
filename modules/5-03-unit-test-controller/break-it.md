# Break-it

Hanya di lab (`~/labs/spring/5-03`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil dan `REPO`
terisi. Dua skenario ini tidak memakai Docker dan tidak menjalankan server. Jangan beri tahu
mentee isi sabotase sebelum dia mencoba mendiagnosis. Pesan gagal dan waktu di bawah ini
bisa sedikit berbeda di mesinmu.

## Skenario 1: service hijau, kontrak HTTP rusak
- **Prasyarat:** tugas mandiri lolos review hasil (`OrderControllerTest` hijau).
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-03
  mkdir -p asli && cp src/main/java/lab/idp/toko/*.java asli/
  cp $REPO/modules/5-03-unit-test-controller/aset/breakit/OrderServiceTest.java src/test/java/lab/idp/toko/
  sed -i.bak 's/BigDecimal total,/BigDecimal totalHarga,/' src/main/java/lab/idp/toko/OrderResponse.java
  sed -i.bak 's/HttpStatus.NOT_FOUND/HttpStatus.OK/' src/main/java/lab/idp/toko/GlobalExceptionHandler.java
  rm src/main/java/lab/idp/toko/*.bak
  ./mvnw test -Dtest=OrderServiceTest 2>&1 | grep -E "Tests run:|BUILD"
  ./mvnw test -Dtest='OrderControllerTest*' 2>&1 | grep -E "Tests run:|^\[ERROR\]   "
  ```
  Beri tahu mentee: "Rekanmu merapikan DTO dan error handler, lalu melapor: unit test
  service hijau, aman rilis. Tim mobile melapor total pesanan hilang dan pesanan yang tidak
  ada kini mengembalikan 200. Jalankan `OrderControllerTest` dan jelaskan apa yang rusak
  dan kenapa `OrderServiceTest` tidak menangkapnya. Perbaiki **kode produksinya**."
- **Gejala:** `OrderServiceTest`: `Tests run: 3, Failures: 0`, `BUILD SUCCESS`. Suite
  controller: tiga kegagalan: `No value at JSON path "$.total"` (dua tes) dan `Status
  expected:<404> but was:<200>`. Jumlah dan nama tes yang gagal bisa berbeda sesuai
  tes yang kamu tulis.
- **Petunjuk 1 (penuntun):** Apa yang dilihat `OrderServiceTest`, dan apa yang tidak dilihatnya?
  (K1, 5-01 K1.)
- **Petunjuk 2 (arah):** Bandingkan `OrderResponse` dan `GlobalExceptionHandler` dengan
  `asli/`. Cari nama field dan status yang berubah.
- **Akar masalah:** Dua perubahan ada di lapisan HTTP: nama field di DTO respons dan
  status di handler. Service tidak berubah, jadi unit test service tidak punya alasan
  gagal. Ia tidak pernah membuat JSON atau status. Hanya tes yang menjalankan
  serialisasi dan error handler sungguhan (slice web) yang melihatnya.
- **Perbaikan benar:** Kembalikan nama field `total` dan status `NOT_FOUND`. Bukti:
  `OrderControllerTest` hijau lagi. **Bukan perbaikan:** mengubah tes menjadi
  `totalHarga` dan `isOk()` supaya hijau, atau menghapus tes yang merah.
- **Pemulihan lab:**
  ```
  cp asli/*.java src/main/java/lab/idp/toko/
  rm -f src/test/java/lab/idp/toko/OrderServiceTest.java
  ./mvnw -q test -Dtest='OrderControllerTest*' >/dev/null 2>&1; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Bug macam apa yang tidak bisa ditangkap tes service, dan
  kenapa kita tetap butuh keduanya?" (Tes service menjawab aturan bisnis. Kontrak HTTP
  hanya terlihat di level yang menjalankan JSON, status, dan error handler.)

## Skenario 2: tes controller yang memuat semuanya
- **Prasyarat:** tugas mandiri lolos review hasil, kode produksi sama dengan aslinya.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-03
  unset PAYMENT_URL
  cp $REPO/modules/5-03-unit-test-controller/aset/breakit/OrderControllerPenuhTest.java src/test/java/lab/idp/toko/
  ./mvnw test -Dtest=OrderControllerPenuhTest 2>&1 | grep -E "Tests run:.*in|Could not resolve placeholder" | cut -c1-160
  PAYMENT_URL=http://localhost:9 ./mvnw test -Dtest=OrderControllerPenuhTest 2>&1 | grep -E "Tests run:.*in"
  ./mvnw test -Dtest='OrderControllerTest*' 2>&1 | grep -E "Tests run:.*in"
  ```
  Beri tahu mentee: "Rekan di CI melaporkan `OrderControllerPenuhTest` merah di mesin
  CI tetapi hijau di laptopnya, dan suite-nya terasa lambat. Cari kenapa, ukur bedanya
  dengan `OrderControllerTest`, dan perbaiki dengan level yang benar."
- **Gejala:** Tanpa `PAYMENT_URL`: `Errors: 1` dengan `Could not resolve placeholder
  'PAYMENT_URL'`. Dengan variabel itu: hijau, `Time elapsed` kurang lebih 3 detik untuk
  **satu** tes. Slice (`OrderControllerTest*`, 10 tes lebih): kurang lebih 1 sampai
  2 detik untuk semuanya. Angkamu bisa berbeda. Bedanya muncul karena aplikasi contoh
  mensimulasikan koneksi payment yang lambat saat start. Di aplikasi nyata, tiap
  dependency (database, Kafka) menambah beda itu.
- **Petunjuk 1 (penuntun):** Pertanyaan apa yang dijawab tes ini? Berapa banyak bean
  yang dibutuhkannya untuk menjawabnya? (K1.)
- **Petunjuk 2 (arah):** Bandingkan anotasi kelas ini dengan `OrderControllerTest`. Bean
  mana yang dibuat di sini tetapi tidak dibutuhkan tes `404`?
- **Akar masalah:** `@SpringBootTest` memuat seluruh aplikasi, termasuk `PaymentClient`
  yang butuh `PAYMENT_URL` dan membuka koneksi saat start. Tes `404` tidak butuh itu. Ia
  jadi lambat dan gagal karena sebab di luar kontrak yang diuji (mesin CI tanpa variabel).
- **Perbaikan benar:** Ganti dengan slice: `@WebMvcTest(OrderController.class)` plus
  `@MockitoBean OrderService`, tanpa `@SpringBootTest` dan tanpa `@AutoConfigureMockMvc`.
  Bukti: tes hijau **tanpa** `PAYMENT_URL`, dan waktunya turun. **Bukan perbaikan:**
  mengisi `PAYMENT_URL` di CI saja, atau me-mock `PaymentClient` di tes penuh. Kamu
  tetap memuat semuanya dan tetap lambat.
- **Pemulihan lab:**
  ```
  rm -f src/test/java/lab/idp/toko/OrderControllerPenuhTest.java
  ./mvnw -q test -Dtest='OrderControllerTest*' >/dev/null 2>&1; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Kapan memang tepat memakai `@SpringBootTest`?" (Saat
  pertanyaannya tentang sambungan antar layer atau konfigurasi: itu integration test,
  5-05. Untuk kontrak HTTP, slice.)
