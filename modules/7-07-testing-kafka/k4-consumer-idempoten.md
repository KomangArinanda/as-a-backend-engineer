# K4. Menguji consumer idempoten: event ganda, satu efek [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tes idempotensi mengirim **event yang sama dua kali**, menunggu consumer selesai memprosesnya **semua**, lalu
  memeriksa **tabel** di PostgreSQL nyata: satu baris `fulfillment` dan satu baris `processed_event`. Bagian tersulitnya
  bukan assert-nya, melainkan **sinyal selesai**: kamu membuktikan "tidak ada efek kedua", dan itu hanya sah kalau kamu
  yakin consumer sudah memproses record kedua.
- **Mekanisme:** (1) **Event ganda.** `eventId` diturunkan dari `orderId` (`EventEnvelope.orderCreated`), jadi mengirim
  `o-1` dua kali menghasilkan dua record dengan `eventId` sama. Varian lain: dua record sama di **partisi berbeda**
  (`kafka.send(topik, partisi, key, event)`), yang di produksi terjadi saat producer berganti key atau ada replay (7-05).
  (2) **Consumer aplikasi per tes.** `mulaiKonsumen(topik, group)` membuat container dari `ConcurrentKafkaListenerContainerFactory`
  milik aplikasi (deserializer, ack manual, error handler), dengan listener yang memanggil `PemrosesEvent.proses` lalu
  `acknowledge()`. Itu menguji transaksi dedup dan konfigurasinya, tetapi **bukan** method `@KafkaListener`: satu tes
  terpisah (`ListenerAsliTest`) menutup celah itu dengan topik dan group dari properti. (3) **Sinyal selesai.**
  `await().until(() -> terkomit(group, topik) == 2)` menunggu offset ter-commit mencapai jumlah record yang dikirim.
  Ack dikirim **sesudah** transaksi commit, jadi pada saat itu efek kedua sudah diproses atau dilewati. Menunggu "ada satu
  baris di tabel" salah: itu benar sebelum event kedua diproses, jadi tes hijau walau dedup rusak. Terukur
  (`lab.dedup=tanpa`, kondisi `fulfillment == 1` lalu `isEqualTo(1)`, 10 ulangan): dengan `lab.proses-ms=200` (consumer lambat)
  20 dari 20 **hijau** (kondisi `== 1` benar di jendela kurang lebih 200 ms: baris pertama kurang lebih 280 ms, baris kedua
  kurang lebih 500 ms sejak `kirim`). Dengan `lab.proses-ms=0` jendela hanya kurang lebih 35 ms: hampir selalu merah
  (`ConditionTimeout`, atau `expected 1 but was 2` untuk kondisi `>= 1`), dan 1 dari 20 hijau. Jadi tes itu lulus atau gagal
  menurut kecepatan consumer, bukan menurut benar tidaknya dedup. (4) **Assert di dua
  tempat.** `fulfillment` (efek) dan `processed_event` (catatan dedup). Kolom `consumer_group` di `processed_event` berasal
  dari `lab.group` (properti aplikasi), bukan dari group container tes, jadi jangan menyaring baris dengan group tes.
  (5) **Tanpa `@Transactional` di tes.** Consumer berjalan di thread lain dengan koneksinya sendiri (5-05 K4), jadi data
  dibersihkan dengan `TRUNCATE` di `@BeforeEach`. (6) **Tajamkan dengan mutasi.** Tes baru berguna kalau ia merah saat
  dedup dirusak (K6). Hapus `ON CONFLICT ... DO NOTHING` dari `DedupRepo`, atau ubah `lab.dedup=unique` menjadi `tanpa`.
- **Analogi:** Menghitung tamu di pintu setelah semua undangan ganda sudah lewat, bukan setelah tamu pertama masuk.
  Analogi ini berhenti di satu titik: di pintu kamu bisa melihat orangnya, di sini kamu hanya melihat catatan offset.
- **Contoh konkret:** Dua kali `o-1` dikirim, `terkomit == 2`, lalu `fulfillment` satu baris dan `processed_event` satu
  baris. Dengan `lab.dedup=tanpa`: `fulfillment` dua baris dan tes merah. Dengan `ON CONFLICT` dihapus: record kedua
  melempar `DuplicateKeyException`, tidak pernah di-commit, dan tes merah dengan `ConditionTimeout` (offset berhenti di 1;
  `IdempotenTest` 2 error, kurang lebih 50 sampai 65 detik, `PemrosesEventTest` tetap hijau). Dengan `lab.dedup=cek-dulu`
  (SELECT lalu INSERT, 7-05) ketiga skenario **hijau**: record datang berurutan ke satu consumer, jadi cek dan catat tidak
  pernah berselang-seling. Celahnya hanya muncul dengan dua consumer yang berlomba (7-05 K4).
- **Salah kaprah umum:** (1) "Cek tabel segera setelah baris pertama muncul." Ada kemungkinan event kedua belum diproses
  (hijau palsu). (2) "Mock `DedupRepo` cukup" (K1). (3) "`Thread.sleep(2000)` sebagai sinyal selesai." K3. (4) "Tes dedup
  selesai kalau satu event diproses." Itu tes jalur normal, bukan idempotensi. (5) "Satu partisi cukup." Duplikat di
  partisi berbeda menguji kuncinya lintas partisi.
- **Pendalaman:** [S] Dua consumer dalam satu group yang berlomba memproses `eventId` sama. [B] Menguji kegagalan sesudah
  commit dan sebelum ack (`lab.crash-titik`, 7-05) dengan proses terpisah.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tes idempotensimu memakai sinyal yang benar (`terkomit == 2`). Seseorang menghapus
  `ON CONFLICT ... DO NOTHING` dari `DedupRepo`, dan tes gagal dengan `ConditionTimeout`, bukan `AssertionError`. Apa yang
  terjadi di consumer sehingga offset tidak mencapai dua, dan kenapa unit test K1 tetap hijau?
- **Pertanyaan varian:** `IdempotenTest` hijau ketika `lab.dedup=cek-dulu` (pola SELECT lalu INSERT dari 7-05), padahal pola
  itu tidak aman. Apa yang tidak dibuktikan tesnya, dan tes apa yang kamu tambahkan?
- **Kriteria tuntas:** Record kedua melempar `DuplicateKeyException`, transaksi rollback, ack tidak dikirim, dan error handler
  bawaan mengulangnya lalu melewatinya tanpa meng-commit (7-06, tanpa `setCommitRecovered`): offset tertahan di 1, jadi
  Awaitility kehabisan waktu. Unit test hijau karena `DedupRepo` di-mock dan tidak menjalankan SQL (K1). Varian: tes mengirim
  record berurutan ke satu consumer, jadi SELECT dan INSERT tidak pernah berselang-seling. Tambah tes dengan dua consumer
  dalam satu group (atau `concurrency` dua) dan jeda lebar di antara cek dan catat (`lab.jeda-ms`), [S] di bawah.
- **Jawaban keliru yang lazim:** "Tambahkan `sleep` sebelum assert" atau "tes salah, naikkan timeout".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan `lab.dedup=tanpa`, tes mana yang merah dan apa pesannya? Dengan `ON CONFLICT`
  dihapus, tes mana yang merah, dan apakah unit test K1 ikut merah?
- **Perintah:**
  ```
  cd ~/labs/spring/7-07
  cat > src/test/java/lab/idp/checkout/IdempotenTest.java <<'EOF'
  package lab.idp.checkout;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.awaitility.Awaitility.await;

  import java.time.Duration;

  import org.junit.jupiter.api.Test;

  class IdempotenTest extends DasarTes {

      @Test
      void event_ganda_menghasilkan_satu_efek() throws Exception {
          String topik = topikBaru(1), group = groupBaru();
          mulaiKonsumen(topik, group);
          kirim(topik, "o-1");
          kirim(topik, "o-1"); // eventId sama: diturunkan dari orderId
          await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 2);
          assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
          assertThat(baris("SELECT count(*) FROM processed_event")).isEqualTo(1);
      }

      @Test
      void dua_order_berbeda_menghasilkan_dua_efek() throws Exception {
          String topik = topikBaru(1), group = groupBaru();
          mulaiKonsumen(topik, group);
          kirim(topik, "o-1");
          kirim(topik, "o-2");
          await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 2);
          assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(2);
      }

      @Test
      void duplikat_di_partisi_berbeda_tetap_satu_efek() throws Exception {
          String topik = topikBaru(2), group = groupBaru();
          mulaiKonsumen(topik, group);
          var e = EventEnvelope.orderCreated(new OrderCreatedEvent("o-9", "c-1", 25_000), 1);
          kafka.send(topik, 0, "o-9", e).get();
          kafka.send(topik, 1, "o-9", e).get();
          await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 2);
          assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
      }
  }
  EOF
  uji -Dtest=IdempotenTest
  P=src/main/resources/application.properties; cp $P props.asli
  sed -i.bak 's/^lab.dedup=unique/lab.dedup=tanpa/' $P && rm $P.bak
  uji -Dtest=IdempotenTest; cp props.asli $P; rm props.asli
  D=src/main/java/lab/idp/checkout/DedupRepo.java; cp $D DedupRepo.asli
  sed -i.bak 's/ON CONFLICT (consumer_group, event_id) DO NOTHING//' $D && rm $D.bak
  uji -Dtest='IdempotenTest,PemrosesEventTest'; cp DedupRepo.asli $D; rm DedupRepo.asli; touch $D
  ```
- **Hasil diharapkan:** Run pertama hijau: `Tests run: 3, Failures: 0` (kurang lebih 17 sampai 25 detik). Dengan `lab.dedup=tanpa`: kurang lebih `Failures: 2`
  (`event_ganda` dan `partisi_berbeda`, pesan `expected: 1L but was: 2L`), `dua_order_berbeda` tetap hijau. Dengan `ON CONFLICT`
  dihapus: `IdempotenTest` `Errors: 2` bertulis `ConditionTimeout` (kurang lebih 50 detik karena tiap tes menunggu 20
  detik), sedangkan `PemrosesEventTest` tetap `Failures: 0`. Itulah celah yang ditutup tes integration.
- **Gerbang 2:** Kalau `dua_order_berbeda` ikut merah di mutasi kedua: kamu memakai `fulfillment == 1` di tes itu. Kalau semua hijau
  di mutasi pertama: periksa `grep dedup src/main/resources/application.properties`, mungkin `sed` tidak mengenai barisnya.
