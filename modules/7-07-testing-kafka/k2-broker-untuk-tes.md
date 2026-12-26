# K2. Broker untuk tes: Testcontainers atau `@EmbeddedKafka` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Integration test Kafka butuh broker sungguhan, dan ada dua cara menyediakannya. **Testcontainers** menjalankan
  image Kafka di Docker dengan port acak. **`@EmbeddedKafka`** menjalankan broker di dalam JVM tes, tanpa Docker.
  Kamu memilih dengan ukuran, bukan selera. Di modul ini pilihannya Testcontainers, dengan alasan di bawah, dan
  `@EmbeddedKafka` tetap kamu pasang sekali supaya bisa membandingkan angkanya sendiri.
- **Mekanisme:** (1) **Testcontainers.** `new KafkaContainer("apache/kafka:" + tag)` (paket `org.testcontainers.kafka`)
  dinyalakan sekali di blok `static`, satu container untuk seluruh JVM tes, dibuang Ryuk. Image dan mode KRaft sama dengan
  lab 7-01. Port acak, jadi tidak bentrok dengan Compose lab (`59092`). (2) **`@EmbeddedKafka`.** Anotasi di kelas dasar
  menyalakan broker **per konteks Spring**: lima konteks berbeda (seperti di suite ini) berarti lima broker. Alamatnya masuk ke properti lewat
  `bootstrapServersProperty`. Broker-nya versi `spring-kafka-test`, bukan tag di README. (3) **Menyambungkan ke Spring.**
  `@ServiceConnection` pada `KafkaContainer` mengganti detail koneksi untuk `KafkaTemplate` dan consumer factory
  bawaan Boot, **tetapi tidak** untuk kode yang membaca `KafkaProperties` sendiri. `KonfigurasiError` membuat producer DLQ
  dari `props.buildProducerProperties()`, jadi tanpa tambahan ia tetap menunjuk `localhost:59092`. Pakai
  `@DynamicPropertySource` yang mengisi `spring.kafka.bootstrap-servers`: semua jalur ikut. (4) **Ukuran** (mesin
  pengembang, kurang lebih): satu kelas dari nol 6 sampai 9 detik di keduanya. Seluruh suite 24 sampai 27 detik (Testcontainers) dan 27 sampai 29 detik
  (`@EmbeddedKafka`), karena PostgreSQL tetap container dan broker embedded dibuat ulang tiap konteks. (5) **Pilihan.**
  Testcontainers: image sama dengan lab, satu broker untuk semua konteks, perilaku mendekati produksi. Butuh Docker dan
  unduhan image pertama. `@EmbeddedKafka`: tanpa Docker untuk Kafka, start broker cepat, cocok untuk CI tanpa Docker atau
  suite kecil. Tetapi broker-nya berjalan di classpath tes, dan versi serta konfigurasinya bukan milik lab.
- **Analogi:** Bandara latihan: simulator di ruangan (embedded) atau pesawat latihan sungguhan di landasan (container).
  Analogi ini berhenti di satu titik: simulator kita menjalankan kode broker yang asli, jadi bedanya bukan tiruan
  lawan asli, melainkan siapa yang mengatur konfigurasi dan di mana prosesnya hidup.
- **Contoh konkret:** `AlamatBrokerTest` membandingkan `props.getBootstrapServers()` dengan alamat container. Dengan
  `@ServiceConnection` ia merah: `localhost:59092` melawan port acak. Dengan `@DynamicPropertySource` ia hijau.
- **Salah kaprah umum:** (1) "`@EmbeddedKafka` pasti lebih cepat." Terukur: tidak, begitu konteks Spring lebih dari
  satu. (2) "`@ServiceConnection` mengurus semua koneksi." Hanya bean bawaan Boot. (3) "Port tetap 59092 saja, toh sama
  dengan Compose." Bentrok kalau lab Compose hidup, dan tes memakai data lab. (4) "Tes lolos berarti sama dengan produksi."
  Hanya sejauh versi dan konfigurasi broker tes sama dengan produksi.
- **Pendalaman:** [S] Broker embedded bersama banyak konteks lewat kelas dasar tanpa `@EmbeddedKafka` per konteks.
  [B] Mode reuse container antar run (`testcontainers.reuse.enable`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tes DLQ-mu menggantung 30 detik lalu gagal "timeout", padahal tes producer hijau. Log penuh
  `Connection to node -1 (localhost/127.0.0.1:59092) could not be established`. Broker Testcontainers hidup di port
  acak dan kamu memakai `@ServiceConnection`. Apa penyebabnya dan apa perbaikannya?
- **Pertanyaan varian:** Tim ingin pindah ke `@EmbeddedKafka` "supaya suite lebih cepat". Data apa yang kamu minta
  sebelum setuju?
- **Kriteria tuntas:** Producer DLQ dibuat dari `KafkaProperties` yang tidak disentuh `@ServiceConnection`, jadi ia
  menunjuk alamat dari `application.properties`. Perbaiki dengan `@DynamicPropertySource` untuk
  `spring.kafka.bootstrap-servers` (atau isi properti itu di sumber lain). Varian: ukur waktu seluruh suite
  (bukan satu tes), jumlah konteks Spring (tiap konteks membawa satu broker embedded), versi broker yang dibandingkan
  dengan produksi, dan apakah PostgreSQL tetap butuh Docker. Tanpa angka itu, "lebih cepat" hanya dugaan.
- **Jawaban keliru yang lazim:** "Naikkan timeout" atau "restart Docker".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan `@ServiceConnection` pada `KafkaContainer`, apa isi
  `props.getBootstrapServers()`? Lalu, mana yang lebih cepat untuk satu kelas tes dan mana untuk seluruh suite?
- **Perintah:** Tulis `DasarTes` versi pertama (dengan `@ServiceConnection` pada Kafka), satu tes, dan jalankan.
  ```
  cd ~/labs/spring/7-07
  cat > src/test/java/lab/idp/checkout/DasarTes.java <<'EOF'
  package lab.idp.checkout;

  import org.springframework.boot.test.context.SpringBootTest;
  import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
  import org.springframework.test.context.ActiveProfiles;
  import org.testcontainers.kafka.KafkaContainer;
  import org.testcontainers.postgresql.PostgreSQLContainer;

  @SpringBootTest
  @ActiveProfiles("test")
  abstract class DasarTes extends BantuKafka {
      @ServiceConnection
      static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));
      @ServiceConnection
      static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:" + System.getenv("KAFKA_TAG"));

      static {
          PG.start();
          KAFKA.start();
      }
  }
  EOF
  cat > src/test/java/lab/idp/checkout/AlamatBrokerTest.java <<'EOF'
  package lab.idp.checkout;

  import static org.assertj.core.api.Assertions.assertThat;

  import org.junit.jupiter.api.Test;

  class AlamatBrokerTest extends DasarTes {
      @Test
      void alamat_di_properti_sama_dengan_container() {
          assertThat(props.getBootstrapServers()).containsExactly(KAFKA.getBootstrapServers());
      }
  }
  EOF
  uji -Dtest=AlamatBrokerTest; grep -m1 'Expecting' -A3 mvn.log
  ```
  Ganti dengan versi yang benar (`@DynamicPropertySource`, ada di `aset/solusi/DasarTes.java`: baca bedanya dengan yang kamu
  tulis) dan jalankan lagi. Lalu pasang pembanding Embedded dan ukur.
  ```
  cp $A/solusi/DasarTes.java src/test/java/lab/idp/checkout/DasarTes.java
  uji -Dtest=AlamatBrokerTest
  cp $A/solusi/DasarEmbedded.java src/test/java/lab/idp/checkout/
  sed 's/extends DasarTes/extends DasarEmbedded/;s/AlamatBrokerTest/AlamatBrokerEmbeddedTest/;s/containsExactly(KAFKA.getBootstrapServers())/isNotEmpty()/' src/test/java/lab/idp/checkout/AlamatBrokerTest.java > src/test/java/lab/idp/checkout/AlamatBrokerEmbeddedTest.java
  for t in AlamatBrokerTest AlamatBrokerEmbeddedTest; do for i in 1 2; do /usr/bin/time -p ./mvnw test -Dtest=$t > mvn.log 2>&1; echo "$t $(grep '^real' mvn.log)"; done; done
  ```
- **Hasil diharapkan:** Run pertama merah: `Expecting actual: ["localhost:59092"]` melawan `localhost:` dengan port acak
  (lima digit, berbeda tiap run). Sesudah perbaikan hijau. Empat baris `real`: kurang lebih 6 sampai 9 detik untuk tiap kelas
  (selisih satu atau dua detik, bisa terbalik). Jangan menyimpulkan satu kelas; K6 mengukur seluruh suite.
  Hapus `AlamatBrokerEmbeddedTest` sesudahnya: ia hanya pembanding waktu.
- **Gerbang 2:** Kalau merah dengan `Cannot connect to the Docker daemon`: Docker belum jalan. Kalau `PG_TAG` atau `KAFKA_TAG`
  kosong, image bernama `postgres:null`: ketik ulang variabel di terminal ini.
