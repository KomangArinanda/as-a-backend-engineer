# K5. Menguji retry dan DLQ: poison berakhir di `.DLQ`, yang sehat tetap jalan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tes DLQ membuktikan tiga hal sekaligus pada satu urutan record `[sehat, beracun, sehat]`: record beracun
  **ada di `<topik>.DLQ`** dengan key, nilai asli, dan header galat yang benar. Record sehat **tetap menghasilkan efek**.
  Offset semua record, termasuk yang dipindahkan, **ter-commit**. Kebijakan retry dari 7-06 memakai jeda detik, jadi tes
  menurunkannya lewat properti supaya satu tes tidak makan puluhan detik.
- **Mekanisme:** (1) **Konteks per skenario.** `@SpringBootTest(properties = {"lab.retry=dlq", "lab.gagal-order=o-racun",
  "lab.backoff-awal-ms=100", "lab.backoff-total-ms=500"})` membuat konteks sendiri, dengan `DefaultErrorHandler`,
  `ExponentialBackOff` dan `DeadLetterPublishingRecoverer` dari `KonfigurasiError`. Order `o-racun` selalu gagal (`JejakLab`),
  jadi poison dibuat lewat data, bukan lewat mock. (2) **Topik `.DLQ` dibuat tes** dengan partisi sama dengan topik asal
  (`topikBaru` melakukannya), sama seperti aturan 7-06. (3) **Poison dua jenis.** Bisnis: `o-racun` melempar
  `IllegalStateException` di dalam transaksi, jadi `fulfillment` dan `processed_event` ter-rollback (tegaskan **dua** baris
  untuk dua order sehat). Deserialisasi: `kirimMentah(topik, "k1", "{bukan json")` memakai producer `String` mentah,
  karena producer aplikasi akan membungkus string itu sebagai JSON valid. Di DLQ nilainya harus `{bukan json` persis
  (template `byte[]` di `KonfigurasiError`, 7-06 K3). (4) **Header.** `kafka_dlt-original-topic` sama dengan topik asal, dan
  `kafka_dlt-exception-cause-fqcn` berakhir `IllegalStateException`. (5) **Poison sebagai record terakhir.** Tes dengan
  banyak record sehat **sesudah** poison tidak menangkap `setCommitRecovered(true)` yang hilang, karena `acknowledge()`
  record sehat berikutnya meng-commit offset di atasnya. Perlu satu tes dengan `[sehat, racun]`: tegaskan offset
  ter-commit `== 2` dan `akhir(.DLQ) == 1`. (6) **Kegagalan sementara.** `lab.gagal-sampai=2` membuat `o-sementara` gagal dua kali
  lalu sukses: `fulfillment` satu baris, `akhir(.DLQ) == 0`. Hitungan percobaan disimpan di `JejakLab` per order, jadi satu tes
  per konteks. (7) **Retry topic.** `lab.retry=topik` mengaktifkan `@RetryableTopic` (`PemrosesPesananRetry`): record sehat
  diproses kurang dari satu detik, poison sukses belakangan lewat topik retry. Ini memakai listener asli, jadi topik dan
  group datang dari `@DynamicPropertySource` yang unik per kelas.
- **Analogi:** Memeriksa kotak "barang bermasalah" di gudang: ada barangnya, labelnya benar, dan lintasan tidak berhenti.
  Analogi ini berhenti di satu titik: tes juga harus membuktikan lintasan **bergerak lagi** (offset), bukan hanya barangnya ada.
- **Contoh konkret:** `[o-1, o-racun, o-2]`: `fulfillment = [o-1, o-2]`, `processed_event = 2`, DLQ satu record dengan key
  `o-racun`, offset ter-commit tiga. Untuk `[o-1, o-racun]`: offset dua dan DLQ satu. Tanpa `setCommitRecovered(true)`, hanya
  tes kedua yang merah. Terukur: dengan `setCommitRecovered` dihapus, `DlqTest` (dua tes) tetap hijau dan `DlqTerakhirTest` merah
  `ConditionTimeout` dalam kurang lebih 25 sampai 35 detik. Dengan template `byte[]` dihapus dari `KonfigurasiError`, tes JSON rusak
  merah dengan `expected: "{bukan json" but was: ""e2J1a2FuIGpzb24=""` (base64 yang dibungkus sebagai string JSON).
- **Salah kaprah umum:** (1) "Cukup `verify` bahwa recoverer dipanggil." K1. (2) "Tes poison cukup satu skenario."
  Offset record terakhir dan JSON rusak adalah dua jalur berbeda. (3) "Backoff produksi dipakai apa adanya di tes." Terukur untuk
  `DlqTest` (dua tes): kurang lebih 26 detik dengan backoff produksi, kurang lebih 17 detik dengan 100 ms (keduanya termasuk start container). (4) "DLQ kosong berarti tidak ada
  poison." Bisa juga consumer tidak pernah jalan (K6). (5) "Tes retry berhasil berarti nilai backoff produksi benar." Tes
  memakai nilai pendek: nilai produksi dicek di konfigurasi atau automation.
- **Pendalaman:** [S] Exception permanen (`lab.gagal-jenis=permanen`) langsung ke DLQ dalam satu percobaan. [B] Mengaitkan
  header `kafka_dlt-*` ke alarm DLQ.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tes JSON rusak lulus, tetapi di produksi nilai di DLQ berupa base64. Apa di tesmu yang tidak memeriksa jalur
  itu, dan apa yang kamu tegaskan serta kirim lewat apa?
- **Pertanyaan varian:** Waktu `DlqTest` terasa lama, tim menurunkan backoff di tes dari 1, 2, 4 detik menjadi 100 ms. Suite
  jadi kurang lebih 9 detik lebih cepat untuk dua tes. Apa yang tidak lagi dibuktikan tes itu, dan di mana nilai produksi dicek?
- **Kriteria tuntas:** Bandingkan **byte** nilai DLQ dengan yang dikirim (`{bukan json`) lewat producer mentah, bukan lewat
  producer aplikasi (yang membungkus string sebagai JSON valid). Tanpa template `byte[]` di `KonfigurasiError`, record yang
  gagal dideserialisasi masih byte dan diserialisasi JSON menjadi string base64 (7-06 K3). Varian: nilai backoff produksi
  (jeda, faktor, total) tidak lagi teruji, hanya mekanisme (retry, lalu DLQ, lalu commit). Nilainya dicek di konfigurasi,
  review, atau automation, dan tes boleh dibuat dengan dua nilai berbeda (produksi dan pendek) hanya bila diperlukan.
- **Jawaban keliru yang lazim:** "Tambah satu record sehat lagi sesudah poison" atau "backoff pendek itu curang, pakai nilai produksi".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tanpa `setCommitRecovered(true)`, berapa dari dua tes DLQ pertama yang merah? Dan
  tes ketiga `[sehat, racun]`?
- **Perintah:** Tulis `DlqTest` (dua tes), jalankan, rusak `KonfigurasiError`, jalankan lagi, lalu tambahkan tes ketiga.
  ```
  cd ~/labs/spring/7-07
  cat > src/test/java/lab/idp/checkout/DlqTest.java <<'EOF'
  package lab.idp.checkout;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.awaitility.Awaitility.await;

  import java.nio.charset.StandardCharsets;
  import java.time.Duration;

  import org.apache.kafka.clients.consumer.ConsumerRecord;
  import org.junit.jupiter.api.Test;
  import org.springframework.boot.test.context.SpringBootTest;

  @SpringBootTest(properties = {"lab.retry=dlq", "lab.gagal-order=o-racun", "lab.backoff-awal-ms=100", "lab.backoff-total-ms=500"})
  class DlqTest extends DasarTes {

      static String header(ConsumerRecord<String, String> r, String nama) {
          var h = r.headers().lastHeader(nama);
          return h == null ? null : new String(h.value(), StandardCharsets.UTF_8);
      }

      @Test
      void record_beracun_masuk_dlq_dan_record_sehat_tetap_diproses() throws Exception {
          String topik = topikBaru(1), group = groupBaru();
          mulaiKonsumen(topik, group);
          kirim(topik, "o-1");
          kirim(topik, "o-racun");
          kirim(topik, "o-2");
          await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 3);
          assertThat(jdbc.queryForList("SELECT order_id FROM fulfillment ORDER BY id", String.class)).containsExactly("o-1", "o-2");
          assertThat(baris("SELECT count(*) FROM processed_event")).isEqualTo(2);
          var dlq = baca(topik + ".DLQ", 1);
          assertThat(dlq).hasSize(1);
          assertThat(dlq.get(0).key()).isEqualTo("o-racun");
          assertThat(header(dlq.get(0), "kafka_dlt-original-topic")).isEqualTo(topik);
          assertThat(header(dlq.get(0), "kafka_dlt-exception-cause-fqcn")).endsWith("IllegalStateException");
      }

      @Test
      void json_rusak_masuk_dlq_dengan_byte_asli() throws Exception {
          String topik = topikBaru(1), group = groupBaru();
          mulaiKonsumen(topik, group);
          kirimMentah(topik, "k1", "{bukan json");
          kirim(topik, "o-1");
          await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 2);
          assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
          var dlq = baca(topik + ".DLQ", 1);
          assertThat(dlq).hasSize(1);
          assertThat(dlq.get(0).value()).isEqualTo("{bukan json");
      }
  }
  EOF
  uji -Dtest=DlqTest
  K=src/main/java/lab/idp/checkout/KonfigurasiError.java; cp $K KE.asli
  sed -i.bak '/setCommitRecovered/d' $K && rm $K.bak
  uji -Dtest=DlqTest
  ```
  Dua tes tadi hijau tanpa `setCommitRecovered(true)`? Tulis tes ketiga di berkas baru dan jalankan pada kode yang masih rusak.
  ```
  cat > src/test/java/lab/idp/checkout/DlqTerakhirTest.java <<'EOF'
  package lab.idp.checkout;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.awaitility.Awaitility.await;

  import java.time.Duration;

  import org.junit.jupiter.api.Test;
  import org.springframework.boot.test.context.SpringBootTest;

  @SpringBootTest(properties = {"lab.retry=dlq", "lab.gagal-order=o-racun", "lab.backoff-awal-ms=100", "lab.backoff-total-ms=500"})
  class DlqTerakhirTest extends DasarTes {

      @Test
      void poison_sebagai_record_terakhir_tetap_ter_commit() throws Exception {
          String topik = topikBaru(1), group = groupBaru();
          mulaiKonsumen(topik, group);
          kirim(topik, "o-1");
          kirim(topik, "o-racun"); // tidak ada record sehat sesudahnya
          await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 2);
          assertThat(akhir(topik + ".DLQ")).isEqualTo(1);
      }
  }
  EOF
  uji -Dtest=DlqTerakhirTest
  cp KE.asli $K; rm KE.asli; touch $K
  uji -Dtest='DlqTest,DlqTerakhirTest'
  ```
- **Hasil diharapkan:** Run pertama `Tests run: 2, Failures: 0`. Sesudah `setCommitRecovered` dihapus, `DlqTest` **tetap hijau**
  (itu celahnya). `DlqTerakhirTest` merah dengan `ConditionTimeout` (kurang lebih 25 sampai 35 detik: 20 detik menunggu plus start).
  Sesudah pemulihan, ketiga tes hijau dalam kurang lebih 12 sampai 30 detik (bergantung beban mesin).
- **Gerbang 2:** Kalau `json_rusak` merah dengan `expected "{bukan json" but was "e2J1a2Egan..."`: template `byte[]` hilang di
  `KonfigurasiError`. Kalau semua tes menggantung 15 detik: periksa `@DynamicPropertySource` di `DasarTes` (K2).
