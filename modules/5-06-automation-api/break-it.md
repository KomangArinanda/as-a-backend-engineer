# Break-it

Hanya di lab (`~/labs/spring/5-06`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `REPO`, `BASE_URL`, `WM_URL`
terisi, dan Docker hidup. Skenario 2 menembak alamat palsu yang **tidak ada** (`.invalid`), jadi
tidak ada data yang keluar dari laptop. Jangan beri tahu mentee isi sabotase sebelum dia
mencoba mendiagnosis. Pesan gagal dan waktu di bawah bisa sedikit berbeda di mesinmu.

## Skenario 1: salah nama variabel di Compose, lolos semua tes JVM, tertangkap di automation
- **Prasyarat:** tugas mandiri lolos review hasil, lingkungan Compose menyala dan sehat.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-06/toko
  cp compose.yaml compose.asli
  sed -i.bak 's/PAYMENT_TIMEOUT_MS: \${PAYMENT_TIMEOUT_MS}/PAYMENT_TIMEOUT: ${PAYMENT_TIMEOUT_MS}/' compose.yaml
  docker compose -p idp-lab-5-06 up -d --wait > /dev/null 2>&1; echo "naik: $?"
  cd ../tes-api
  cp $REPO/modules/5-06-automation-api/aset/breakit/GatewayLambatTest.java src/test/java/lab/idp/api/
  ./mvnw test > breakit1.log 2>&1; echo "kode keluar: $?"
  grep -E "Tests run:.*[0-9]$|expected|but was|BUILD" breakit1.log | head -5
  ```
  Beri tahu mentee: "Setelah rilis, tim operasi bilang pembayaran yang lambat menggantung dua
  detik, padahal batas kita setengah detik. Semua tes service, controller, repository, dan integrasi
  hijau, dan `up --wait` bilang semua sehat. Suite automation baru menambah tes gateway lambat.
  Cari kenapa ia merah, dan di level mana bug ini mungkin ditangkap."
- **Gejala:** `naik: 0` dan semua service `healthy`. `kode keluar: 1`. Satu kegagalan,
  di `GatewayLambatTest`: `expected: 502` dan `but was: 200`. Tes alur dan smoke tetap hijau.
- **Petunjuk 1 (penuntun):** Gateway menjawab setelah 1,2 detik. Berapa timeout yang
  seharusnya dipakai app, dan berapa yang sebenarnya? Bagaimana kamu melihat nilai yang diterima
  container? (K2: `exec app printenv`.)
- **Petunjuk 2 (arah):** Bandingkan nama variabel di `compose.yaml` dengan nama yang dibaca
  `application.properties` (relaxed binding: `payment.timeout-ms` menjadi `PAYMENT_TIMEOUT_MS`). Apa
  yang dipakai Spring bila variabelnya tidak ada dan propertinya punya nilai bawaan? (K1.)
- **Akar masalah:** Compose memberi `PAYMENT_TIMEOUT`, aplikasi membaca `PAYMENT_TIMEOUT_MS`.
  Variabel yang salah nama tidak menimbulkan error: `${PAYMENT_TIMEOUT_MS:2000}` jatuh ke nilai
  bawaan dua detik, jadi gateway yang menjawab dalam 1,2 detik dianggap sukses. Tes integrasi
  memakai `application-test.properties` dan tidak membaca `compose.yaml`, jadi tidak mungkin
  melihatnya. Healthcheck juga hijau, karena service memang hidup. Level yang tepat:
  **automation API**, yang menjalankan konfigurasi yang dirilis dan memanggilnya seperti klien.
- **Perbaikan benar:** Kembalikan nama variabel ke `PAYMENT_TIMEOUT_MS`, naikkan ulang Compose.
  Bukti: `GatewayLambatTest` hijau, dan `docker compose ... exec app printenv | grep TIMEOUT`
  menunjukkan nama yang benar. **Bukan perbaikan:** menaikkan batas asersi tes menjadi 3 detik,
  menghapus tes lambat, atau mengubah bawaan di `application.properties` menjadi 500 (menutupi
  salah ketik berikutnya).
  ```
  cd ~/labs/spring/5-06/toko
  cp compose.asli compose.yaml
  docker compose -p idp-lab-5-06 up -d --wait > /dev/null 2>&1
  cd ../tes-api && ./mvnw test -Dtest=GatewayLambatTest 2>&1 | grep -E "Tests run:.*[0-9]$|BUILD"
  ```
  Hasil: `Tests run: 1, Failures: 0` dan `BUILD SUCCESS`.
- **Pemulihan lab:**
  ```
  cd ~/labs/spring/5-06/toko
  cp compose.asli compose.yaml && rm -f compose.asli compose.yaml.bak
  docker compose -p idp-lab-5-06 up -d --wait > /dev/null 2>&1
  cd ../tes-api && rm -f src/test/java/lab/idp/api/GatewayLambatTest.java breakit1.log
  ./mvnw -q test > /dev/null 2>&1; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Bug konfigurasi mana yang tidak bisa dilihat tes integrasi, dan
  bagaimana kamu membuat salah ketik variabel tidak lagi diam-diam jatuh ke nilai bawaan?"
  (Konfigurasi yang dirilis hanya terlihat di level rilisan. Properti kritis tanpa nilai bawaan,
  agar gagal naik, dan satu tes automation yang membuktikan nilainya.)

## Skenario 2: tes yang bergantung data dan urutan, dan tes yang menembak lingkungan salah
- **Prasyarat:** tugas mandiri lolos review hasil, `ApiTestBase` dari lab utuh.
- **Sabotase (perintah):** Mulai dari lingkungan baru supaya run pertama bersih.
  ```
  cd ~/labs/spring/5-06/toko
  docker compose -p idp-lab-5-06 down -v > /dev/null 2>&1
  docker compose -p idp-lab-5-06 up -d --wait > /dev/null 2>&1; echo "naik: $?"
  cd ../tes-api
  cp $REPO/modules/5-06-automation-api/aset/breakit/UrutanTest.java src/test/java/lab/idp/api/
  for i in 1 2; do ./mvnw test -Dtest=UrutanTest > urutan-$i.log 2>&1; echo "run $i: $?"; grep -E "Tests run:.*[0-9]$|expected|but was" urutan-$i.log | head -3; done
  BASE_URL=http://produksi.example.invalid:58560 ./mvnw test -Dtest=UrutanTest > urutan-3.log 2>&1; echo "run produksi: $?"
  grep -o "UnresolvedAddressException" urutan-3.log | head -1
  ```
  Beri tahu mentee: "Rekanmu menulis `UrutanTest` cepat-cepat. Hijau di CI (lingkungan baru), merah
  di laptop kalau dijalankan dua kali. Dan kemarin seseorang salah mengisi `BASE_URL` di pipeline
  dengan alamat produksi. Alamat di sini palsu, tetapi apa yang dilakukan tesnya sungguhan. Cari
  semua yang salah dari tes ini."
- **Gejala:** `run 1: 0` (`Tests run: 2, Failures: 0`). `run 2: 1`, `Failures: 1`, `expected: 201`
  dan `but was: 500` (email sudah ada). `run produksi: 1` dengan `UnresolvedAddressException`:
  tes **mencoba menyambung** ke host itu tanpa ditahan. Kalau host itu nyata, ia membuat
  pelanggan dan order di sana.
- **Petunjuk 1 (penuntun):** Apa yang sama di run pertama dan kedua? Apa yang tidak sama di
  CI dan di laptopmu? (K4.)
- **Petunjuk 2 (arah):** `UrutanTest` tidak memakai `ApiTestBase`. Apa yang dilakukan kelas
  dasar sebelum tes mana pun mengirim request, dan apa yang ia sediakan untuk data? (K3, K4.)
- **Akar masalah:** Tiga kesalahan. Email tetap (`UNIQUE` bentrok di run kedua), id tetap `1`
  yang hanya benar di lingkungan kosong, dan `b_` bergantung pada `a_`. Ditambah tes ini
  melewati penjaga host karena membaca `BASE_URL` sendiri. Satu prinsip memperbaiki semuanya:
  **data sendiri, lingkungan terisolasi, dan penjaga yang menolak host non-lokal**.
- **Perbaikan benar:** Tulis ulang `UrutanTest` agar `extends ApiTestBase`, `b_` membuat
  pelanggan dan order sendiri lewat `buatPelanggan()` dan memakai id dari respons, tanpa
  `@TestMethodOrder`. Bukti: dua run berturut-turut hijau (juga tiap tes sendirian), dan run dengan
  host produksi palsu berhenti dengan `menolak menembak host non-lokal`, tanpa request.
  **Bukan perbaikan:** menambah `@Order` agar `a_` duluan, menghapus `b_`, mengganti
  email tetap menjadi email tetap lain, atau menghapus penjaga supaya tes "bisa dipakai di mana saja".
  ```
  BASE_URL=http://produksi.example.invalid:58560 ./mvnw test -Dtest=UrutanTest 2>&1 | grep -o "menolak menembak host non-lokal: [a-z.]*" | head -1
  ```
- **Pemulihan lab:**
  ```
  cd ~/labs/spring/5-06/tes-api
  rm -f src/test/java/lab/idp/api/UrutanTest.java urutan-1.log urutan-2.log urutan-3.log
  cd ../toko && docker compose -p idp-lab-5-06 down -v > /dev/null 2>&1
  docker compose -p idp-lab-5-06 up -d --wait > /dev/null 2>&1
  cd ../tes-api && ./mvnw -q test > /dev/null 2>&1; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Bagaimana kamu memastikan tes automation bisa diulang di lingkungan
  yang sama dan tidak pernah menyentuh lingkungan yang salah?" (Data unik dan id dari respons,
  tanpa urutan, lingkungan efemeral yang dibuang, dan penjaga host dengan daftar izin eksplisit.)
