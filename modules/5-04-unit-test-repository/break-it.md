# Break-it

Hanya di lab (`~/labs/spring/5-04`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `PG_TAG` dan `REPO` terisi,
dan Docker hidup. Kedua skenario memakai container Testcontainers (tidak perlu Compose).
Jangan beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis. Pesan gagal dan waktu
di bawah ini bisa sedikit berbeda di mesinmu.

## Skenario 1: query terbalik lolos di tes service, tertangkap di tes repository
- **Prasyarat:** tugas mandiri lolos review hasil, `OrderRepository.java` sama dengan aslinya.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-04
  cp src/main/java/lab/idp/toko/OrderRepository.java OrderRepository.asli
  cp $REPO/modules/5-04-unit-test-repository/aset/breakit/PembatalanService.java src/main/java/lab/idp/toko/
  cp $REPO/modules/5-04-unit-test-repository/aset/breakit/PembatalanServiceTest.java src/test/java/lab/idp/toko/
  sed -i.bak 's/o.createdAt < :batas/o.createdAt > :batas/' src/main/java/lab/idp/toko/OrderRepository.java
  rm src/main/java/lab/idp/toko/OrderRepository.java.bak
  ./mvnw test -Dtest=PembatalanServiceTest 2>&1 | grep -E "Tests run:|BUILD"
  ```
  Beri tahu mentee: "Setelah rilis, pesanan yang baru dibuat lima menit lalu dibatalkan
  scheduler, sedangkan pesanan tiga hari lalu tidak pernah. Tes service `PembatalanServiceTest`
  hijau. Tunjukkan kenapa ia tidak mungkin menangkapnya, dan di level mana bug ini tertangkap."
- **Gejala:** `Tests run: 1, Failures: 0`, `BUILD SUCCESS`. Sebagai pembanding, tesmu sendiri
  gagal pada kode yang sama: `./mvnw test -Dtest='OrderRepositoryTest*' 2>&1 | grep -E "Tests run:|BUILD"`
  menunjukkan kegagalan (minimal tes `cariBaruSebelum`), dengan pesan `Expecting actual:` yang
  berisi pesanan yang salah.
- **Petunjuk 1 (penuntun):** Di `PembatalanServiceTest`, siapa yang menjalankan query?
  (5-02 K5, modul ini K1.)
- **Petunjuk 2 (arah):** Baca `@Query` di `OrderRepository`. Tes service memprogram mock
  untuk mengembalikan pesanan lama **apa pun** query-nya. Jalankan tes repositorymu dan baca
  pesan kegagalannya: pesanan mana yang dikembalikan, dan mana yang seharusnya?
- **Akar masalah:** Mock repository tidak menjalankan SQL, jadi `<` yang menjadi `>` tidak
  terlihat. Logika service benar: ia meminta pesanan sebelum batas dan membatalkan hasilnya.
  Bug ada di query, jadi levelnya **unit test repository dengan database nyata**. Tes data
  jebakan (baris segar dan baris tepat di batas) membuatnya merah.
- **Perbaikan benar:** Kembalikan `<` di query. Tes repository menjadi hijau, tes service tetap
  hijau sebelum dan sesudah. Bukti: `OrderRepositoryTest` merah pada sabotase dan hijau
  sesudah dikembalikan. **Bukan perbaikan:** mengubah tes service supaya merah, menambah
  `verify`, atau menghapus tes repository yang merah.
- **Pemulihan lab:**
  ```
  cp OrderRepository.asli src/main/java/lab/idp/toko/OrderRepository.java
  rm -f OrderRepository.asli src/main/java/lab/idp/toko/PembatalanService.java src/test/java/lab/idp/toko/PembatalanServiceTest.java
  ./mvnw -q test -Dtest='OrderRepositoryTest*' > /dev/null 2>&1; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Bug mana yang kamu tangkap di tes service, mana di tes repository,
  dan bagaimana kamu memutuskannya?" (Logika di service, tes service. Query, tes repository
  dengan database nyata. 5-02 K5.)

## Skenario 2: tes yang bergantung data sisa
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-04
  cp $REPO/modules/5-04-unit-test-repository/aset/breakit/BocorTest.java src/test/java/lab/idp/toko/
  ./mvnw test -Dtest='BocorTest#b_pelangganBaruBisaDidaftar' 2>&1 | grep -E "Tests run:|BUILD"
  ./mvnw test -Dtest=BocorTest > bocor.log 2>&1
  grep -m1 -oE 'duplicate key value violates unique constraint "[a-z_]+"' bocor.log
  grep -E "Tests run:|BUILD" bocor.log | tail -2
  ```
  Beri tahu mentee: "Rekanmu menulis tes pendaftaran pelanggan. Di laptopnya hijau, di CI
  merah dengan `duplicate key`. Kalau ia menjalankan tes itu sendirian: hijau. Cari kenapa
  hasilnya bergantung pada tes lain, dan perbaiki."
- **Gejala:** Run pertama (tes `b_` sendirian): `Tests run: 1, Failures: 0`, `BUILD SUCCESS`. Run
  kedua (seluruh kelas): pesan `duplicate key value violates unique constraint
  "customers_email_key"`, lalu `Tests run: 2, Failures: 0, Errors: 1` dan `BUILD FAILURE`.
- **Petunjuk 1 (penuntun):** Apa yang dikerjakan tes `a_seedPelanggan` sebelum tes `b_`? Data
  itu hilang atau tertinggal setelahnya? (K3.)
- **Petunjuk 2 (arah):** Cari anotasi di tes `a_`. Tes di slice biasanya di-rollback.
  `@Commit` membatalkan itu. Dan urutan method (`MethodOrderer.MethodName`) membuat
  kegagalan ini selalu muncul, sedangkan tanpa urutan ia bisa hilang-timbul. (K3.)
- **Akar masalah:** `@Commit` meninggalkan baris di database container yang dipakai bersama
  oleh semua tes kelas itu, dan tes `b_` diam-diam bergantung pada baris itu tidak ada. Tes
  seperti ini lulus sendirian dan gagal dalam suite, atau sebaliknya, tergantung urutan.
  Satu lagi varian dari kebiasaan yang sama: tes yang lulus di H2 karena H2 tidak punya constraint
  yang sama (K1). Perbaikan keduanya satu prinsip: **database yang sama dengan produksi dan
  data yang diisolasi**.
- **Perbaikan benar:** Hapus `@Commit` dari `a_seedPelanggan` (dan lebih baik, hapus tes itu:
  setiap tes menanam datanya sendiri). Bukti: `BocorTest` seluruh kelas hijau, dan hijau juga
  kalau tiap tes dijalankan sendirian. **Bukan perbaikan:** mengubah email di tes `b_` supaya
  "tidak bentrok" (data bocor tetap ada), menambah `deleteAll` di tes `b_` (tes `a_` tetap
  bergantung urutan), atau menghapus constraint UNIQUE dari skema.
- **Pemulihan lab:**
  ```
  rm -f src/test/java/lab/idp/toko/BocorTest.java bocor.log
  ./mvnw -q test -Dtest='OrderRepositoryTest*' > /dev/null 2>&1; echo "kode keluar: $?"
  sleep 15; docker ps -a --filter label=org.testcontainers=true -q | wc -l | tr -d ' '
  ```
  Harus `kode keluar: 0`, lalu `0` di baris terakhir (tidak ada container Testcontainers
  tersisa).
- **Pertanyaan pencegahan:** "Bagaimana kamu memastikan sebuah tes tidak bergantung pada
  tes lain, dan apa yang kamu lakukan kalau tes harus meninggalkan data?" (Jalankan tiap tes
  sendirian dan dalam urutan acak. Rollback bawaan, atau pembersihan eksplisit di `@AfterEach`.)
