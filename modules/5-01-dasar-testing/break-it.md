# Break-it

Hanya di lab (`~/labs/spring/5-01`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil dan `REPO`
terisi. Dua skenario ini tidak memakai Docker dan tidak menjalankan server. Jangan
beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis. Pesan gagal dan
waktu di bawah ini bisa sedikit berbeda di mesinmu.

## Skenario 1: CI hijau, tetapi bug lolos
- **Prasyarat:** tugas mandiri lolos review hasil, `HitungOrder.java` sama dengan aslinya.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-01
  cp src/main/java/lab/idp/toko/HitungOrder.java HitungOrder.asli
  cp $REPO/modules/5-01-dasar-testing/aset/breakit/HitungOrderLemahTest.java src/test/java/lab/idp/toko/
  sed -i.bak 's/compareTo(BATAS_5_PERSEN) >= 0/compareTo(BATAS_5_PERSEN) > 0/' src/main/java/lab/idp/toko/HitungOrder.java
  rm src/main/java/lab/idp/toko/HitungOrder.java.bak
  ./mvnw test -Dtest=HitungOrderLemahTest 2>&1 | grep -E "total =|Tests run:|BUILD"
  ```
  Beri tahu mentee: "Rekanmu mengubah kode diskon dan melapor: tes hijau, aman rilis.
  Pelanggan dengan pesanan tepat 500.000 kemudian melapor tidak mendapat diskon yang
  dijanjikan. Tes yang dimaksud rekanmu ada di `HitungOrderLemahTest`. Cari kenapa ia
  tetap hijau dan perbaiki **tesnya**."
- **Gejala:** `total = 500000.00`, `Tests run: 4, Failures: 0`, `BUILD SUCCESS`. Seharusnya
  total pesanan 500.000 menjadi `475000.00`, tetapi tidak ada tes yang gagal.
  Pelajaran tambahan: `./mvnw test -Dtest='HitungOrderTest*'` (suite milik mentee) gagal
  dengan pesan jelas di baris parameter batas 500.000.
- **Petunjuk 1 (penuntun):** Untuk tiap tes di `HitungOrderLemahTest`, tanyakan: kalau
  kode produksinya salah, di baris mana tes ini akan gagal? (K3.)
- **Petunjuk 2 (arah):** Cari assert yang tidak memeriksa nilai. Ada satu tes tanpa assert
  sama sekali, satu yang hanya memeriksa `isNotNull`, satu yang hanya `isNotNegative`, dan satu
  `assertThat(persen);` tanpa kondisi.
- **Akar masalah:** Tes memanggil kode (coverage penuh) tetapi tidak menegaskan hasilnya
  secara spesifik. Satu tes hanya mencetak, satu memeriksa `isNotNull`, satu memeriksa
  `isNotNegative` (selalu benar untuk diskon), dan satu `assertThat(persen);` tanpa
  kondisi tidak memeriksa apa pun. Tes yang tidak bisa gagal tidak memberi tahu
  apa-apa. Mutasi `>=` jadi `>` tidak tertangkap.
- **Perbaikan benar:** Tegaskan nilai tepatnya, dengan angka dari aturan bisnis
  (bukan dari menjalankan kode): `total` untuk 2 x 250.000 adalah `475000.00`,
  `persenDiskon(500000.00)` adalah `5`, dan seterusnya. Bukti: tes yang sudah
  diperbaiki **gagal** pada kode yang bermutasi, dan **lulus** setelah kode dikembalikan.
  **Bukan perbaikan:** menambah lebih banyak tes `isNotNull`, atau menaikkan coverage.
  Bukti coverage-nya sudah penuh sebelum tes ini diperbaiki.
- **Pemulihan lab:**
  ```
  cp HitungOrder.asli src/main/java/lab/idp/toko/HitungOrder.java
  rm -f src/test/java/lab/idp/toko/HitungOrderLemahTest.java HitungOrder.asli
  ./mvnw -q test -Dtest='HitungOrderTest*'; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Bagaimana kamu tahu sebuah tes bisa gagal sebelum
  mempercayainya?" (Lihat tesnya gagal dulu: ubah kode produksi sedikit, atau tulis tes
  sebelum kodenya. Review kode memeriksa tiap tes punya assert yang spesifik.
  Mutation testing mengotomatiskan ini.)

## Skenario 2: Tes yang merah sendiri
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/5-01
  KEMARIN=$(python3 -c "import datetime;print(datetime.date.today()-datetime.timedelta(days=1))")
  cp $REPO/modules/5-01-dasar-testing/aset/breakit/Kupon.java src/main/java/lab/idp/toko/
  sed "s/__KEMARIN__/$KEMARIN/" $REPO/modules/5-01-dasar-testing/aset/breakit/KuponTest.java > src/test/java/lab/idp/toko/KuponTest.java
  ./mvnw test -Dtest=KuponTest 2>&1 | grep -E "Tests run:|KuponTest\.|Expecting"
  ```
  Beri tahu mentee: "Tes `KuponTest` ditulis kemarin dan hijau. Tidak ada yang mengubah
  kode, tetapi hari ini ia merah. Besok mungkin merah juga, dan di CI kadang hijau
  kadang tidak, tergantung kapan dijalankan. Cari penyebabnya dan perbaiki dengan benar."
- **Gejala:** `Tests run: 2, Failures: 1`. `KuponTest.masihBerlakuDiHariTerakhir` gagal
  dengan `Expecting value to be true but was false`. Tes kedua lulus.
- **Petunjuk 1 (penuntun):** Apa yang berubah antara kemarin dan hari ini, kalau kodenya
  sama? (K5.)
- **Petunjuk 2 (arah):** Cari pemanggilan yang membaca waktu di `Kupon`. Siapa yang
  menentukan "hari ini" saat tes jalan?
- **Akar masalah:** `Kupon.masihBerlaku()` memanggil `LocalDate.now()`, jadi hasilnya
  bergantung jam sistem. Tes memakai tanggal tetap dan benar hanya pada hari tertentu.
  Setelah hari itu lewat, tes gagal tanpa ada perubahan kode. Itu tes flaky yang
  bergantung waktu.
- **Perbaikan benar:** Suntikkan `Clock` ke `Kupon` (konstruktor menerima `Clock`, method
  memakai `LocalDate.now(jam)`), dan di tes pakai `Clock.fixed(...)` pada tanggal yang
  kamu pilih (hari terakhir dan sehari sesudahnya). Bukti: tes lulus hari ini, dan
  lulus pada hari mana pun kamu menjalankannya, karena tidak ada lagi `now()` di jalur
  tes (hasilnya hanya bergantung pada `Clock` yang kamu beri). **Bukan perbaikan:** mengulang tes sampai hijau (retry),
  mengganti tanggal di tes setiap hari, `Thread.sleep`, atau mengubah zona waktu mesin.
- **Pemulihan lab:**
  ```
  rm -f src/main/java/lab/idp/toko/Kupon.java src/test/java/lab/idp/toko/KuponTest.java
  ./mvnw -q test -Dtest='HitungOrderTest*'; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Bagaimana kamu mendeteksi tes yang bergantung waktu lebih
  awal?" (Aturan tim: tidak ada `now()` tanpa `Clock` di kode yang diuji. Cari
  `now()` di review. Jalankan suite di jam berbeda atau lewat tengah malam.
  Tes yang flaky segera dicatat dan diperbaiki, bukan di-retry.)
