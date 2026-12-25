# Break-it

Hanya di lab (`~/labs/spring/5-05`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `PG_TAG` dan `REPO` terisi,
dan Docker hidup. Kedua skenario memakai container Testcontainers (tidak perlu Compose).
Jangan beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis. Pesan gagal dan waktu
di bawah ini bisa sedikit berbeda di mesinmu, dan pesan tergantung asersi yang ditulis mentee.

## Skenario 1: transaksi tidak aktif, lolos semua unit test, tertangkap di integrasi
- **Prasyarat:** tugas mandiri lolos review hasil, `OrderService.java` sama dengan aslinya.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-05
  cp src/main/java/lab/idp/toko/OrderService.java OrderService.asli
  cp $REPO/modules/5-05-integration-test/aset/breakit/OrderService.java src/main/java/lab/idp/toko/
  cp $REPO/modules/5-05-integration-test/aset/breakit/OrderServiceCheckoutTest.java src/test/java/lab/idp/toko/
  ./mvnw test -Dtest=OrderServiceCheckoutTest 2>&1 | grep -E "Tests run:|BUILD"
  ```
  Beri tahu mentee: "Setelah rilis, order yang gagal dibayar tetap ada di database sebagai
  `BARU`, dan checkout yang sukses menjawab `DIBAYAR` sementara database bilang `BARU`.
  Tes service `OrderServiceCheckoutTest` hijau. Tunjukkan kenapa ia tidak mungkin menangkapnya,
  dan di level mana bug ini tertangkap."
- **Gejala:** `Tests run: 2, Failures: 0`, `BUILD SUCCESS`. Sebagai pembanding, suite integrasimu
  gagal pada kode yang sama: `./mvnw test -Dtest='CheckoutTest,BayarTest' 2>&1 | grep -E "Tests run:|BUILD|expected|but was|Expecting"`
  menunjukkan beberapa kegagalan: tes 500 terus dan tes respons rusak (`expected: 0` dan
  `but was: 1`, order tertinggal), tes sukses (status di database `BARU`, bukan `DIBAYAR`), dan
  tes retry (`payment_ref` kosong).
- **Petunjuk 1 (penuntun):** Di `OrderServiceCheckoutTest`, siapa yang memanggil `checkout`?
  Objek biasa atau bean Spring? (K1.)
- **Petunjuk 2 (arah):** Bandingkan `checkout` di kode sabotase dengan aslinya. Di mana
  `@Transactional` sekarang, dan siapa yang memanggil method itu? Ingat proxy dan self-invocation
  (2-02 K7, lanjutannya di 4-08).
- **Akar masalah:** `checkout` memanggil `prosesCheckout` lewat `this`, jadi proxy transaksi
  dilewati dan `@Transactional` tidak aktif. Tanpa transaksi, `save` commit sendiri, pembayaran
  gagal tidak menggulung apa pun, dan perubahan status sesudah `save` tidak pernah di-flush
  (entity sudah lepas). Tes Mockito memanggil objek langsung dengan mock, jadi anotasi tidak
  punya arti di sana. Level yang tepat: **integration test**, dengan transaksi dan database
  nyata, dengan asersi di database dan bukan hanya di respons.
- **Perbaikan benar:** Pasang `@Transactional` pada `checkout` itu sendiri (kembalikan berkas asli).
  Bukti: suite integrasi merah pada sabotase dan hijau sesudah dikembalikan. Tes service tetap
  hijau sebelum dan sesudah. **Bukan perbaikan:** menambah `verify` atau asersi baru di tes service,
  menghapus tes integrasi yang merah, atau membuat `prosesCheckout` `public` tanpa mengubah cara
  memanggilnya.
- **Pemulihan lab:**
  ```
  cp OrderService.asli src/main/java/lab/idp/toko/OrderService.java
  rm -f OrderService.asli src/test/java/lab/idp/toko/OrderServiceCheckoutTest.java
  ./mvnw -q test > /dev/null 2>&1; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Bug mana yang kamu tangkap di tes service, mana di integrasi, dan
  bagaimana kamu memutuskannya?" (Aturan bisnis di service. Transaksi, rollback, mapping lintas
  layer di integrasi.)

## Skenario 2: `@Transactional` di tes integrasi, pembersihan semu
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-05
  cp $REPO/modules/5-05-integration-test/aset/breakit/TransaksiTesTest.java src/test/java/lab/idp/toko/
  ./mvnw test -Dtest=TransaksiTesTest -Dsurefire.timeout=120 > transaksi.log 2>&1
  grep -E "Tests run:|BUILD|expected|but was" transaksi.log | cut -c1-140
  ```
  Beri tahu mentee: "Rekanmu menambah `@Transactional` ke kelas tes 'supaya data otomatis bersih'.
  Tes `a_` membuat order lewat HTTP dan hijau. Tes `b_` menegaskan tabel kosong, merah. Cari
  kenapa rollback tes tidak membersihkan, dan perbaiki."
- **Gejala:** `Tests run: 2, Failures: 1`, `BUILD FAILURE`, kegagalan di `b_databaseHarusBersih...`
  dengan `expected: 0` dan `but was: 1`.
- **Petunjuk 1 (penuntun):** Siapa yang menyimpan order di tes `a_`: thread tes atau thread
  server? Di koneksi mana? (K4.)
- **Petunjuk 2 (arah):** Dengan `RANDOM_PORT`, server berjalan di thread dan koneksi sendiri.
  Rollback transaksi tes hanya menyentuh koneksi tes. Apa yang tersisa di tabel? (K4.)
- **Akar masalah:** Order dibuat dan di-commit oleh server. Rollback tes tidak menyentuhnya,
  jadi `@Transactional` di tes memberi rasa bersih yang palsu. Bahaya lebih besar: bila tes
  ini diganti ke `MockMvc`, semuanya berjalan dalam satu transaksi dan rollback bekerja,
  tetapi lazy loading dan commit tidak lagi diuji (K4).
  Varian dari kebiasaan yang sama: tes yang memanggil gateway sungguhan, sehingga hasilnya
  bergantung jaringan dan layanan pihak ketiga. Perbaikannya satu prinsip: **transaksi nyata,
  pihak luar di-stub, data dibersihkan eksplisit**.
- **Perbaikan benar:** Hapus `@Transactional` dari kelas, dan biarkan `TRUNCATE` di kelas dasar
  berjalan sebelum tiap tes. Bukti: `TransaksiTesTest` hijau, dua kali berturut-turut, dan hijau
  juga bila tiap tes dijalankan sendirian. **Bukan perbaikan:** menambah `@Commit`, mengubah
  asersi `b_` menjadi `isEqualTo(1)`, atau menghapus `b_`.
  ```
  sed -i.bak '/^@Transactional$/d' src/test/java/lab/idp/toko/TransaksiTesTest.java && rm src/test/java/lab/idp/toko/TransaksiTesTest.java.bak
  ./mvnw test -Dtest=TransaksiTesTest -Dsurefire.timeout=120 2>&1 | grep -E "Tests run:|BUILD"
  ```
  Hasil: `Tests run: 2, Failures: 0` dan `BUILD SUCCESS`.
- **Pemulihan lab:**
  ```
  rm -f src/test/java/lab/idp/toko/TransaksiTesTest.java transaksi.log
  ./mvnw -q test > /dev/null 2>&1; echo "kode keluar: $?"
  sleep 15; docker ps -a --filter label=org.testcontainers=true -q | wc -l | tr -d ' '
  ```
  Harus `kode keluar: 0`, lalu `0` di baris terakhir (tidak ada container Testcontainers tersisa).
- **Pertanyaan pencegahan:** "Bagaimana kamu memastikan tes integrasi tidak bergantung pada
  tes lain, dan kenapa `@Transactional` di tes bukan jawabannya?" (Bersihkan eksplisit sebelum
  tes, jalankan tiap tes sendirian dan urutan acak. Server commit di koneksinya sendiri.)
