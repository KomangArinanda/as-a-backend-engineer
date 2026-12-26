# K1. Peta level untuk kode Kafka dan unit test tanpa broker [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kode Kafka terdiri dari tiga lapis dengan jenis bug berbeda. **Logika** (cabang `if`, penurunan `eventId`,
  argumen `send`) bisa diuji unit tanpa broker, dalam milidetik. **Sambungan** (serializer, key ke partisi, container,
  error handler, transaksi dedup) hanya muncul dengan broker dan database nyata. **Konfigurasi dan rilisan** (listener
  produksi, image) masuk ke automation (5-06). Unit test menjawab "logikaku benar", bukan "Kafka berperilaku seperti
  yang kuasumsikan".
- **Mekanisme:** (1) **Unit consumer.** Panggil `PemrosesEvent.proses(event)` langsung. `DedupRepo` di-mock: kembalian
  `1` berarti event baru (efek ditulis), `0` berarti duplikat (tidak ada interaksi ke database). `JdbcClient` di-mock
  dengan `RETURNS_DEEP_STUBS` karena API-nya berantai. (2) **Unit producer.** Mock `KafkaTemplate`, panggil
  `ProduserController.kirim`, tegaskan jumlah `send` dan key dengan `ArgumentCaptor`. Ini hanya membuktikan argumen:
  serializer dan partisi tidak ikut berjalan. (3) **Batas mock.** `DedupRepo` yang di-mock tidak menjalankan SQL, jadi
  `ON CONFLICT` yang terhapus tidak terdeteksi. Kebijakan retry (`DefaultErrorHandler`) hanya hidup di dalam container
  Kafka, jadi menguji "ia dipanggil" dengan mock hanya menguji mock-mu. (4) **Aturan pilih.** Bug cabang logika: unit.
  Bug isi record, partisi, header, offset: integration producer (K3). Bug efek ganda, rollback, DLQ: integration
  consumer (K4, K5). Bug konfigurasi produksi: automation.
- **Analogi:** Memeriksa mesin di atas meja (unit) dan memeriksanya terpasang di mobil yang berjalan (integration).
  Analogi ini berhenti di satu titik: di meja kamu tidak bisa menyalakan mesinnya, jadi unit test tidak melihat
  bagaimana potongan-potongan berinteraksi di jalan.
- **Contoh konkret:** `PemrosesEventTest` punya tiga tes dan selesai dalam kurang lebih 0,2 detik tanpa Docker. Kalau
  `ON CONFLICT (consumer_group, event_id) DO NOTHING` dihapus dari `DedupRepo`, ketiganya tetap hijau. Dua mutasi lain
  (terukur): membalik `== 0` menjadi `!= 0` di `PemrosesEvent` membuat dua dari tiga tes merah dalam kurang lebih 6 detik.
  Mengganti `spring.kafka.producer.value-serializer` menjadi `StringSerializer` membuat keempat unit test **tetap hijau**
  (kurang lebih 5 detik), tetapi `ProduserTest` (K3) merah semua dengan `SerializationException: Can't convert value of
  class ...EventEnvelope to class ...StringSerializer` (kurang lebih 10 sampai 15 detik): `KafkaTemplate` mock tidak
  pernah membaca properti serializer.
- **Salah kaprah umum:** (1) "Semua hijau berarti dedup benar." Unit dengan repository di-mock tidak menjalankan SQL.
  (2) "Mock `KafkaTemplate` membuktikan pesan sampai." Ia hanya membuktikan `send` dipanggil. (3) "Unit test Kafka harus
  memakai broker." Logikanya tidak butuh broker, jadi pisahkan logika dari sambungan. (4) "Lebih banyak mock, tes lebih
  cepat, jadi lebih baik." Mock yang menggantikan perilaku yang justru bisa salah memberi rasa aman palsu.
- **Pendalaman:** [S] Memisahkan logika murni dari kelas listener supaya unit tidak perlu `RETURNS_DEEP_STUBS`.
  [B] Tes kontrak antar service (consumer-driven contract). Studi kasus di halaman konsep: "suite hijau, order tidak
  terkirim" karena properti serializer berubah (tidak ada tes unit yang membacanya).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim menulis unit test `PemrosesEvent` dengan `DedupRepo` di-mock dan semuanya hijau, lalu merasa dedup
  sudah teruji. Seseorang menghapus `ON CONFLICT ... DO NOTHING` dari `DedupRepo.catatJikaBaru`. Tes mana yang merah,
  dan tes level apa yang kamu tambahkan?
- **Pertanyaan varian:** Rekanmu ingin menguji "poison masuk DLQ" dengan me-mock `DeadLetterPublishingRecoverer` dan
  `verify` bahwa ia dipanggil. Apa yang sebenarnya terbukti, dan apa yang tidak?
- **Kriteria tuntas:** Tidak ada yang merah, karena mock tidak menjalankan SQL. Tambahkan integration test consumer
  dengan broker dan PostgreSQL nyata yang mengirim event ganda dan memeriksa tabel (K4). Varian: hanya terbukti bahwa
  kodemu memanggil objek yang kamu buat sendiri. Bukti bahwa record sampai di `.DLQ` dengan header galat membutuhkan
  broker dan container sungguhan (K5).
- **Jawaban keliru yang lazim:** "Tambahkan lebih banyak unit test di `DedupRepo`" (tetap tidak menjalankan SQL).

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa lama tiga tes unit berjalan dan apakah butuh Docker? Kalau satu baris SQL
  di `DedupRepo` dihapus, berapa tes yang merah?
- **Perintah:**
  ```
  cd ~/labs/spring/7-07
  cp $A/solusi/PemrosesEventTest.java $A/solusi/ProduserControllerTest.java src/test/java/lab/idp/checkout/
  ```
  Baca keduanya sampai paham tiap `verify`. Lalu jalankan (tes ini tidak memakai Docker) dan rusak `DedupRepo`
  dengan sengaja:
  ```
  uji -Dtest='PemrosesEventTest,ProduserControllerTest'
  D=src/main/java/lab/idp/checkout/DedupRepo.java
  cp $D DedupRepo.asli
  sed -i.bak 's/ON CONFLICT (consumer_group, event_id) DO NOTHING//' $D && rm $D.bak
  grep -c 'ON CONFLICT (consumer_group' $D
  uji -Dtest='PemrosesEventTest,ProduserControllerTest'
  cp DedupRepo.asli $D && rm DedupRepo.asli
  ```
- **Hasil diharapkan:** Dua baris `Tests run: 3` dan `Tests run: 1`, `BUILD SUCCESS`, selesai dalam kurang lebih 10 detik
  (sebagian besar kompilasi). `grep -c` mencetak `0` dan kedua kelas **tetap hijau**. Itu yang mau kamu lihat: kegagalan
  ini menunggu K4. Perintah terakhir memulihkan berkas.
- **Gerbang 2:** Kalau mentee bilang "berarti unit test tidak berguna": tanya "bug apa yang unit test ini tangkap, dan
  berapa lama ia memberi tahu?" (Salah cabang `if`, `eventId` yang tidak deterministik, key salah: dalam milidetik.)
