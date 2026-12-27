# Break-it

Hanya di lab (`~/labs/spring/7-07`, laptop atau VPS). Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas
mandiri sudah lolos review hasil (`uji.sh` semua `ok`), `A`, `PG_TAG`, `KAFKA_TAG`, dan `uji` terdefinisi. Jangan beri tahu
mentee isi sabotase sebelum ia mendiagnosis. Tiap skenario berjalan kurang lebih satu menit. Modul ini tidak memakai Compose
lab, jadi tidak ada yang dipulihkan di Kafka atau PostgreSQL lab.

## Skenario 1: "Semua hijau, tetapi order ganda lolos ke produksi"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** seseorang "merapikan" tes idempotensi, dan di cabang lain dedup dimatikan lewat konfigurasi.
  ```
  cd ~/labs/spring/7-07
  T=src/test/java/lab/idp/checkout; P=src/main/resources/application.properties
  cp $T/IdempotenTest.java IdempotenTest.asli; cp $P props.asli
  sed 's/IdempotenPalsuTest/IdempotenTest/' $A/breakit/IdempotenPalsuTest.java > $T/IdempotenTest.java
  sed -i.bak 's/^lab.dedup=unique/lab.dedup=tanpa/' $P && rm $P.bak
  uji -Dtest=IdempotenTest; grep -c 'MASUK' mvn.log
  ```
  Beri tahu mentee: "CI hijau sejak refactor tes kemarin. Hari ini tim support melaporkan order ganda. Perubahan terakhir:
  tes idempotensi dirapikan dan konfigurasi dedup disentuh."
- **Gejala:** `Tests run: 1, Failures: 0`, `BUILD SUCCESS` (kurang lebih 6 detik), dan `grep -c MASUK` mencetak `0`: consumer
  tidak pernah memproses satu record pun.
- **Petunjuk 1 (penuntun):** Berapa baris `MASUK` di `mvn.log`, dan berapa baris `fulfillment` yang dilihat tes saat
  menegaskan?
- **Petunjuk 2 (arah):** Bandingkan topik tempat consumer berlangganan dengan topik tujuan `kirim`. Lalu baca kondisi assert:
  nilai berapa saja yang membuatnya benar?
- **Akar masalah:** Consumer berlangganan `order-events` (sisa refactor), event dikirim ke topik unik, jadi tidak ada yang
  diproses dan `fulfillment` kosong. Assert `isLessThanOrEqualTo(1)` benar untuk nol, dan `Thread.sleep` tidak menunggu sinyal
  apa pun. Tes ini tidak bisa merah, jadi dedup yang mati tidak terlihat.
- **Perbaikan benar:** satu topik untuk consumer dan `kirim`, tunggu `terkomit == 2`, tegaskan `isEqualTo(1)` (kembalikan tes
  K4), dan buktikan dengan mutasi bahwa tes itu merah saat dedup mati. Bukan perbaikan: memperbesar `sleep`, mengganti
  `<=` menjadi `==` tanpa membetulkan topik (merah karena nol, bukan karena dedup), atau me-mock `DedupRepo`. Bukti:
  ```
  cp IdempotenTest.asli $T/IdempotenTest.java
  uji -Dtest=IdempotenTest
  ```
  `Failures: 2` (`event_ganda` dan `partisi_berbeda`) selama `lab.dedup=tanpa`.
- **Pemulihan lab:**
  ```
  cp props.asli $P; cp IdempotenTest.asli $T/IdempotenTest.java; rm -f props.asli IdempotenTest.asli
  touch $P $T/IdempotenTest.java; uji -Dtest=IdempotenTest
  ```
  `Failures: 0`, `Tests run: 4` atau lebih (sesuai tesmu).
- **Pertanyaan pencegahan:** "Pemeriksaan apa yang memaksa tes idempotensi merah kalau dedup mati (mutasi di CI atau tes
  mutasi berkala), dan assertion mana yang membuktikan consumer benar-benar memproses sesuatu sebelum kamu menegaskan
  'tidak ada efek kedua'?"

## Skenario 2: "Hijau di laptop, merah di CI, hijau lagi kalau dijalankan sendiri"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** rekan menambah dua tes consumer yang disalin dari tes lain.
  ```
  cd ~/labs/spring/7-07
  T=src/test/java/lab/idp/checkout
  cp $A/breakit/BersamaTest.java $T/
  uji -Dtest=BersamaTest
  uji -Dtest='BersamaTest#order_pertama_diproses_sekali'
  uji -Dtest='BersamaTest#order_kedua_diproses_sekali'
  ```
  Beri tahu mentee: "Dua tes baru. Di CI satu merah dengan timeout. Kalau saya jalankan sendiri-sendiri, hijau semua."
- **Gejala:** kelas penuh `Failures: 1` atau `Errors: 1` (`order_kedua_diproses_sekali`: assertion atau `ConditionTimeout`, 14 sampai 20 detik, tergantung urutan tes). Tiap tes sendiri:
  `Tests run: 1, Failures: 0`.
- **Petunjuk 1 (penuntun):** Tes mana yang merah dan apa yang berbeda antara menjalankannya sendiri dan bersama?
- **Petunjuk 2 (arah):** Cari nama topik dan group di kedua tes. Offset ter-commit group itu disimpan di mana, dan berapa
  nilainya saat tes kedua mulai?
- **Akar masalah:** Kedua tes memakai topik `t-bersama` dan group `g-bersama`. Offset ter-commit milik group di broker, jadi
  tes pertama meninggalkan `1`. Tes kedua mengirim satu record lagi dan offset menjadi `2`, sedangkan tesnya menunggu `1`.
  Tabel sudah di-`TRUNCATE`, tetapi broker tidak.
- **Perbaikan benar:** topik dan group unik per tes (`topikBaru`, `groupBaru`). Bukan perbaikan: `@DirtiesContext`, urutan tes
  dipaksa, menunggu `terkomit == 2`, atau menghapus topik di `@AfterEach`. Bukti:
  ```
  sed -i.bak 's/mulaiKonsumen(TOPIK, GROUP)/String topik = topikBaru(1), group = groupBaru(); mulaiKonsumen(topik, group)/; s/kirim(TOPIK,/kirim(topik,/; s/terkomit(GROUP, TOPIK)/terkomit(group, topik)/' $T/BersamaTest.java; rm $T/BersamaTest.java.bak
  uji -Dtest=BersamaTest
  ```
  `Tests run: 2, Failures: 0`.
- **Pemulihan lab:**
  ```
  rm -f $T/BersamaTest.java mvn.log
  uji -Dtest='IdempotenTest'
  ```
- **Pertanyaan pencegahan:** "Bagaimana kamu menemukan nama bersama seperti ini sebelum CI (pencarian literal topik atau group di
  `src/test`, menjalankan tiap tes sendiri-sendiri dan dalam urutan acak), dan kenapa `TRUNCATE` di `@BeforeEach`
  tidak cukup?"
