# K6. Isolasi antar-tes, kecepatan suite, dan menguji tesmu dengan mutasi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di 5-05 satu tes bisa mengotori tes lain lewat tabel. Di Kafka ada dua penyimpanan bersama lagi di luar JVM:
  **topik** (record dan offset) dan **group** (offset ter-commit). Tes yang berbagi nama saling mengotori dan hasilnya
  bergantung urutan. Obatnya murah: nama unik per tes. Suite juga harus cepat, dan tesnya harus terbukti merah saat
  fiturnya rusak, kalau tidak ia hanya hiasan.
- **Mekanisme:** (1) **Topik unik.** `topikBaru(partisi)` membuat `t-<8 heksadesimal>` beserta `.DLQ`, jadi record tes lain
  tidak pernah terbaca. (2) **Group unik.** `groupBaru()`, supaya offset ter-commit tes lain tidak membuat consumer
  melewati record kita, dan `terkomit(group, topik) == n` selalu menghitung dari nol. (3) **Hentikan consumer.**
  `@AfterEach` menghentikan container yang dinyalakan tes. Consumer yang tertinggal tetap mengambil record dari topik lain.
  (4) **Database.** `TRUNCATE` di `@BeforeEach` (5-05 K4). Group untuk dedup berasal dari `lab.group`, bukan group tes,
  jadi event dengan `eventId` sama di dua tes akan saling melewati kalau tabel tidak dibersihkan. (5) **Kecepatan.** Satu
  broker dan satu PostgreSQL per JVM (container static). Sedikit konteks Spring: tiap kombinasi properti berbeda
  (`lab.retry`, `lab.gagal-order`) membuat konteks baru, di suite ini lima. Backoff pendek lewat properti tes: kelas
  `DlqTest` (dua tes) kurang lebih 26 detik dengan backoff produksi (1, 2, 4 detik), kurang lebih 17 detik dengan 100 ms (keduanya
  memuat start container). `@DirtiesContext` di kelas dasar mengubah 5 konteks menjadi 7 (kurang lebih 4 detik lebih lambat), tidak
  menyentuh broker. Batas `atMost` longgar tidak mahal. Unit test untuk logika, integration untuk sambungan.
  (6) **Mutasi.** Rusakkan fitur satu per satu dan harapkan tes tertentu merah. Tiga mutasi:
  `lab.dedup=tanpa` (merah: `IdempotenTest`), hapus `setCommitRecovered(true)` (merah hanya `poison_sebagai_record_terakhir`),
  ubah `.DLQ` menjadi `.dead` (merah: seluruh `DlqTest`). Unit test tidak merah pada mutasi pertama, karena
  ia menetapkan `mode = "unique"` sendiri. Mutasi yang lolos berarti celah tes, bukan kode yang aman. Contoh yang lolos: hapus
  `addNotRetryableExceptions(DataTidakValidException.class)`, 18 tes tetap hijau (semua poison memakai exception sementara). Hanya
  tes dengan `lab.gagal-jenis=permanen` yang menangkapnya: tegaskan satu baris log `MASUK` (`OutputCaptureExtension`), merah dengan
  `expected: 1 but was: 4` (kurang lebih 20 detik).
- **Analogi:** Meja kerja bersama di kantor: kalau semua orang menaruh berkas di tumpukan yang sama, hasil kerjamu
  bergantung siapa yang datang lebih dulu. Analogi ini berhenti di satu titik: meja bisa dibersihkan, tetapi offset
  yang sudah ter-commit di broker tidak bisa kamu tarik mundur dari dalam tes.
- **Contoh konkret:** Dua tes memakai `t-bersama` dan `g-bersama`. Tes pertama mengirim satu event dan menunggu offset `1`. Tes
  kedua mengirim satu event dan menunggu offset `1`, tetapi offset group sudah `2`: merah, padahal hijau kalau
  dijalankan sendirian. Dengan nama unik keduanya hijau dalam urutan apa pun (Break-it 2).
- **Salah kaprah umum:** (1) "Hijau di laptopku, jadi tidak ada masalah isolasi." Urutan dan paralelisme berbeda di CI.
  (2) "`@DirtiesContext` membereskan topik." Ia membuang konteks Spring, bukan data di broker atau database. (3) "Hapus
  topik di akhir tes." Tes yang gagal di tengah melewatinya, dan penghapusan topik asinkron. Beri nama unik di awal.
  (4) "Cukup satu mutasi kebetulan." Pilih mutasi dari risiko yang kamu tahu (dedup, offset, nama topik).
- **Pendalaman:** [S] Menjalankan kelas tes paralel (`junit.jupiter.execution.parallel`) hanya aman bila semua tes tadi
  memakai nama unik dan tabel dipisah. [B] Pitest untuk mutasi otomatis.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tes `A` dan `B` di satu kelas memakai topik `order-events-test` dan group `g-test`. `A` hijau, `B` merah dengan
  `ConditionTimeout`, dan `B` hijau kalau dijalankan sendiri. Jelaskan, dan sebutkan dua hal yang kamu ubah.
- **Pertanyaan varian:** Mutasi `lab.dedup=tanpa` membuat `IdempotenTest` merah tetapi `PemrosesEventTest` tetap hijau. Apakah
  unit testnya salah? Apa yang kamu simpulkan tentang pembagian tugas kedua tes?
- **Kriteria tuntas:** Offset group `g-test` sudah naik karena `A` (offset ter-commit tidak ikut dibersihkan), jadi
  `terkomit == 1` tidak pernah benar di `B`, dan record `A` bisa terbaca `B`. Ubah: topik unik dan group unik per tes.
  Varian: tidak salah. Unit menguji cabang logika dengan mode yang ia tetapkan sendiri, integration menguji konfigurasi
  sesungguhnya, jadi keduanya perlu dan tidak menggantikan.
- **Jawaban keliru yang lazim:** "Tambahkan `@DirtiesContext`" atau "hapus topik di `@AfterEach`".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk tiap mutasi, tes mana yang merah? Dan `@EmbeddedKafka` untuk seluruh suite: lebih
  cepat atau lebih lambat dari Testcontainers, dan kenapa?
- **Perintah:**
  ```
  cd ~/labs/spring/7-07
  T=src/test/java/lab/idp/checkout
  mutasi() { cp "$1" "$1.asli"; sed -i.bak "$2" "$1"; rm "$1.bak"; uji -Dtest="$3"; cp "$1.asli" "$1"; rm "$1.asli"; touch "$1"; }
  /usr/bin/time -p ./mvnw test -Dtest='!TidurTest' > mvn.log 2>&1; grep -E '^real|BUILD' mvn.log
  grep -c 'Creating container for image: apache/kafka' mvn.log; grep -cE ' Started .* in .* seconds' mvn.log
  mutasi src/main/resources/application.properties 's/^lab.dedup=unique/lab.dedup=tanpa/' 'IdempotenTest,PemrosesEventTest'
  mutasi src/main/java/lab/idp/checkout/KonfigurasiError.java '/setCommitRecovered/d' 'DlqTest,DlqTerakhirTest'
  mutasi src/main/java/lab/idp/checkout/KonfigurasiError.java 's/".DLQ"/".dead"/' DlqTest
  mv $T/AlamatBrokerTest.java AlamatBrokerTest.simpan
  sed -i.bak 's/extends DasarTes/extends DasarEmbedded/' $T/*Test.java; rm $T/*.bak
  /usr/bin/time -p ./mvnw test -Dtest='!TidurTest' > mvn.log 2>&1; grep -E '^real|BUILD' mvn.log
  sed -i.bak 's/extends DasarEmbedded/extends DasarTes/' $T/*Test.java; rm $T/*.bak; mv AlamatBrokerTest.simpan $T/AlamatBrokerTest.java
  ```
- **[S] Mutasi keempat (yang lolos):** hapus `addNotRetryableExceptions` lalu jalankan seluruh suite: tetap hijau. Tulis `PermanenTest`
  (`@ExtendWith(OutputCaptureExtension.class)`, `@SpringBootTest(properties = {"lab.retry=dlq", "lab.gagal-order=o-racun",
  "lab.gagal-jenis=permanen", "lab.backoff-awal-ms=100", "lab.backoff-total-ms=500"})`, import `org.springframework.boot.test.system.*`):
  kirim `o-racun`, tunggu `terkomit == 1`, tegaskan `akhir(topik + ".DLQ") == 1` dan `log.getOut().split("MASUK").length - 1 == 1`
  (parameter `CapturedOutput log`). Dengan mutasi: `expected: 1 but was: 4`. Tanpa mutasi: hijau.
- **Hasil diharapkan:** Suite penuh (tanpa `TidurTest`, 20 ulangan menambah kurang lebih 18 detik) hijau dalam kurang lebih 24 sampai 27 detik (43 detik di mesin sangat sibuk),
  satu container Kafka, lima konteks. Mutasi 1: `IdempotenTest` `Failures: 2`, `PemrosesEventTest` hijau. Mutasi 2: `DlqTest` hijau,
  `DlqTerakhirTest` `Errors: 1` (kurang lebih 35 detik). Mutasi 3: `DlqTest` `Failures: 2` (kurang lebih 40 detik).
  `@EmbeddedKafka` seluruh suite: kurang lebih 27 sampai 29 detik (58 detik di mesin sibuk), tidak lebih cepat (lima konteks, lima broker, dan PostgreSQL tetap
  container). `AlamatBrokerTest` sengaja disingkirkan: ia memakai `KAFKA` milik kelas dasar Testcontainers.
- **Gerbang 2:** Kalau mutasi 2 membuat `DlqTest` ikut merah: kamu menaruh tes poison-terakhir di `DlqTest` dan itu benar,
  hanya saja prediksimu salah kelas. Kalau `sed` tidak mengubah apa-apa, `uji` tetap hijau: periksa polanya dengan `grep` dulu.
