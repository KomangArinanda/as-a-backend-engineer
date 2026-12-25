# Break-it

Hanya di lab (`~/labs/spring/5-02`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil dan `REPO`
terisi. Skenario 1 tanpa Docker. Skenario 2 memakai Docker Compose (project `idp-lab-5-02`),
dan bagian Docker-nya hanya untuk membuktikan, bukan untuk memperbaiki tes. Jangan beri tahu
mentee isi sabotase sebelum dia mencoba mendiagnosis. Pesan gagal dan waktu di bawah ini bisa
sedikit berbeda di mesinmu.

## Skenario 1: tes over-mock hijau, bug lolos
- **Prasyarat:** tugas mandiri lolos review hasil, `OrderService.java` sama dengan aslinya.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-02
  cp src/main/java/lab/idp/toko/OrderService.java OrderService.asli
  cp $REPO/modules/5-02-unit-test-service/aset/breakit/OrderServiceOverMockTest.java src/test/java/lab/idp/toko/
  sed -i.bak 's/repo.ubahStok(item.kode(), item.jumlah());/repo.ubahStok(item.kode(), -item.jumlah());/' src/main/java/lab/idp/toko/OrderService.java
  rm src/main/java/lab/idp/toko/OrderService.java.bak
  ./mvnw test -Dtest=OrderServiceOverMockTest 2>&1 | grep -E "Tests run:|BUILD"
  ```
  Beri tahu mentee: "Rekanmu menulis tes lengkap untuk `OrderService`, semuanya hijau, lalu
  rilis. Di produksi stok terus turun tiap pembayaran gagal dan tiap pembatalan, padahal
  seharusnya kembali. Tesnya ada di `OrderServiceOverMockTest`. Cari kenapa tes itu hijau dan
  perbaiki **tesnya**."
- **Gejala:** `Tests run: 4, Failures: 0`, `BUILD SUCCESS`. Sebagai pembanding, tes
  milikmu sendiri gagal pada kode yang sama:
  `./mvnw test -Dtest='OrderServiceTest*' 2>&1 | grep -E "Tests run:|BUILD"` menunjukkan
  beberapa kegagalan (tes kompensasi dan batal).
- **Petunjuk 1 (penuntun):** Untuk tiap tes di berkas itu, tanyakan: kalau stok dikembalikan
  dengan angka yang salah, baris mana yang akan merah? (K3.)
- **Petunjuk 2 (arah):** Lihat argumen `verify`. `anyString()` dan `anyInt()` menerima angka apa
  pun, dan tidak ada `assertThat` untuk status. `HitungOrder` juga di-mock, jadi total tidak
  pernah dihitung. (K4.)
- **Akar masalah:** Tes mengunci **bahwa** method dipanggil, bukan **apa** yang terjadi.
  `verify(repo).ubahStok(anyString(), anyInt())` lulus untuk `+2` maupun `-2`. Total berasal dari
  mock yang kamu program sendiri. Tes seperti ini juga merah saat refactor aman (K4), jadi
  ia mahal dirawat dan tidak melindungi apa pun.
- **Perbaikan benar:** Tulis ulang tes menjadi tes perilaku: `HitungOrder` asli, argumen
  eksplisit (`ubahStok("A", 2)`), dan `assertThat` pada status dan total pesanan yang disimpan
  (captor). Bukti: tes yang diperbaiki **gagal** pada kode sabotase dan **lulus** setelah kode
  dikembalikan, dan tetap lulus setelah refactor K4. **Bukan perbaikan:** menambah lebih banyak
  `verify(any())`, atau menurunkan `strict stubs`.
- **Pemulihan lab:**
  ```
  cp OrderService.asli src/main/java/lab/idp/toko/OrderService.java
  rm -f src/test/java/lab/idp/toko/OrderServiceOverMockTest.java OrderService.asli
  ./mvnw -q test -Dtest='OrderServiceTest*'; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Kapan sebuah `verify` layak ditulis, dan bagaimana kamu
  memeriksa sebuah tes mock benar-benar bisa gagal?" (Efek ke luar tanpa hasil yang bisa
  dibaca, dengan argumen eksplisit. Rusak kodenya sedikit dan lihat tesnya merah, K3.)

## Skenario 2: query salah lolos di tes service
- **Prasyarat:** tugas mandiri lolos review hasil, `JdbcOrderRepository.java` sama dengan aslinya,
  Docker Compose berjalan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-02
  cp src/main/java/lab/idp/toko/JdbcOrderRepository.java JdbcOrderRepository.asli
  sed -i.bak 's/created_at < ?/created_at > ?/' src/main/java/lab/idp/toko/JdbcOrderRepository.java
  rm src/main/java/lab/idp/toko/JdbcOrderRepository.java.bak
  ./mvnw test -Dtest='OrderServiceTest*,K5Test' 2>&1 | grep -E "Tests run:|BUILD"
  ```
  Beri tahu mentee: "Setelah rilis, pesanan yang baru dibuat lima menit lalu ikut dibatalkan
  scheduler, sedangkan pesanan tiga hari lalu tidak pernah. Semua tes service hijau. Tunjukkan
  kenapa tes service tidak mungkin menangkapnya, tentukan level tes yang tepat, dan perbaiki."
- **Gejala:** `Failures: 0`, `BUILD SUCCESS`. Logika `batalkanKedaluwarsa` memang benar: ia
  meminta pesanan sebelum batas dan membatalkan hasilnya.
- **Petunjuk 1 (penuntun):** Di tes `batalkanKedaluwarsa`, siapa yang menjalankan SQL? (K5.)
- **Petunjuk 2 (arah):** Baca konstanta SQL di `JdbcOrderRepository`. Jalankan di database
  nyata: salin `compose.yaml`, `seed-orders.sql`, dan `cek-sql.sh` dari `aset/breakit/`
  (`cp $REPO/modules/5-02-unit-test-service/aset/breakit/{compose.yaml,seed-orders.sql,cek-sql.sh} .`),
  buat `.env`:
  ```
  printf 'COMPOSE_PROJECT_NAME=idp-lab-5-02\nPG_TAG=<isi dari README>\nDB_PORT=56452\nPOSTGRES_PASSWORD=%s\n' "$(openssl rand -hex 8)" > .env
  docker compose up -d --wait
  docker compose exec -T db psql -U idp -d idpspring -v ON_ERROR_STOP=1 -q < seed-orders.sql
  ./cek-sql.sh
  ```
- **Akar masalah:** Mock repository mengembalikan apa yang kamu suruh, jadi query tidak pernah
  jalan. `created_at > ?` mengembalikan pesanan **yang lebih baru** dari batas. `cek-sql.sh`
  menampilkan `segar-baru` (seharusnya `lama-baru`). Itu bug SQL, jadi levelnya **unit test
  repository dengan database nyata** (5-04), bukan tes service.
- **Perbaikan benar:** Kembalikan `<` di SQL, jalankan `./cek-sql.sh` lagi: hanya `lama-baru`.
  Lalu tulis di `CATATAN.md` rencana satu tes 5-04: isi dua pesanan `BARU` (3 hari dan 5 menit
  lalu), panggil `cariBaruSebelum`, tegaskan hanya yang lama. Bukti tambahan: tes service tetap
  hijau sebelum dan sesudah. **Bukan perbaikan:** menambah `verify` atau mengubah tes service
  supaya merah, atau mengganti mock dengan fake yang "mengerti" SQL.
- **Pemulihan lab:**
  ```
  docker compose down -v
  cp JdbcOrderRepository.asli src/main/java/lab/idp/toko/JdbcOrderRepository.java
  rm -f JdbcOrderRepository.asli compose.yaml seed-orders.sql cek-sql.sh .env
  docker ps -a --filter name=idp-lab-5-02 -q | wc -l | tr -d ' '
  ```
  Harus `0` di baris terakhir, dan `JdbcOrderRepository.java` kembali seperti aslinya.
- **Pertanyaan pencegahan:** "Bug mana yang kamu tangkap di tes service, mana di tes repository,
  dan bagaimana kamu memutuskannya?" (Aturan pilih di K5: logika, tes service. Query, tes
  repository dengan database nyata.)
