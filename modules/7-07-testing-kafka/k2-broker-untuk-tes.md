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
  bawaan Boot, **tetapi tidak** untuk kode yang membaca `KafkaProperties` sendiri: helper tes `BantuKafka.bootstrap()`
  (`AdminClient`, producer mentah, consumer baca-balik) dan `KonfigurasiError` (producer DLQ dari
  `props.buildProducerProperties()`). Tanpa tambahan keduanya tetap menunjuk `localhost:59092`. Pakai
  `@DynamicPropertySource` yang mengisi `spring.kafka.bootstrap-servers`: semua jalur ikut. Gejala terukur dengan
  `@ServiceConnection` saja: `kirim` lewat `KafkaTemplate` bawaan sukses, tetapi `baca`, `terkomit`, `akhir`, dan
  `kirimMentah` menunjuk `59092`. `ProduserTest` 3 gagal (daftar kosong, kurang lebih 55 detik), `DlqTest` 3 error (kurang
  lebih 112 detik: `TimeoutException ... not present in metadata after 60000 ms` dan `ConditionTimeout`), dan log berisi
  ratusan `could not be established` dari `adminclient`. `TODO(verify)`: jalur producer DLQ dibaca dari kode, belum diisolasi
  di log. (4) **Ukuran** (mesin
  pengembang, kurang lebih): satu kelas dari nol 7 sampai 14 detik di keduanya (bergantung beban mesin). Seluruh suite 24 sampai 27 detik (Testcontainers) dan 27 sampai 29 detik
  (`@EmbeddedKafka`), karena PostgreSQL tetap container dan broker embedded dibuat ulang tiap konteks. (5) **Pilihan.**
  Testcontainers: image sama dengan lab, satu broker untuk semua konteks, perilaku mendekati produksi. Butuh Docker dan
  unduhan image pertama. `@EmbeddedKafka`: tanpa Docker untuk Kafka, start broker cepat, cocok untuk CI tanpa Docker atau
  suite kecil. Tetapi broker-nya berjalan di classpath tes, dan versi serta konfigurasinya bukan milik lab.
- **Analogi:** Bandara latihan: simulator di ruangan (embedded) atau pesawat latihan sungguhan di landasan (container).
  Analogi ini berhenti di satu titik: simulator kita menjalankan kode broker yang asli, jadi bedanya bukan tiruan
  lawan asli, melainkan siapa yang mengatur konfigurasi dan di mana prosesnya hidup.
- **Contoh konkret:** `AlamatBrokerTest` membandingkan `props.getBootstrapServers()` dengan alamat container. Dengan
  `@ServiceConnection` ia merah: `localhost:59092` melawan port acak. Dengan `@DynamicPropertySource` ia hijau.
  Embedded memakai `kafka-server` 4.4.0 dari `spring-kafka-test` (`./mvnw dependency:tree`), kebetulan sama dengan tag README.
- **Salah kaprah umum:** (1) "`@EmbeddedKafka` pasti lebih cepat." Terukur: tidak, begitu konteks Spring lebih dari
  satu. (2) "`@ServiceConnection` mengurus semua koneksi." Hanya bean bawaan Boot. (3) "Port tetap 59092 saja, toh sama
  dengan Compose." Bentrok kalau lab Compose hidup, dan tes memakai data lab. (4) "Tes lolos berarti sama dengan produksi."
  Hanya sejauh versi dan konfigurasi broker tes sama dengan produksi.
- **Pendalaman:** [S] Broker embedded bersama banyak konteks lewat kelas dasar tanpa `@EmbeddedKafka` per konteks.
  [B] Mode reuse container antar run (`testcontainers.reuse.enable`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu memasang `@EmbeddedKafka` di kelas dasar supaya suite "lebih cepat". Suite punya lima kombinasi
  properti `@SpringBootTest` (lima konteks Spring). Berapa broker yang menyala, dan apa artinya bagi alasan "lebih cepat"?
- **Pertanyaan varian:** Tim memakai `apache/kafka:latest` di tes "supaya selalu yang terbaru", sedangkan produksi di versi
  yang dipatok. Tes hijau terus. Apa yang sebenarnya tidak kamu ketahui, dan dari mana tag seharusnya datang?
- **Kriteria tuntas:** Lima broker, satu per konteks (blok `static` Testcontainers tetap satu). Dugaan "lebih cepat" harus
  diukur pada seluruh suite: terukur 27 sampai 29 detik lawan 24 sampai 27 detik di mesin sepi (58 lawan 43 detik di mesin sangat sibuk, 5 broker embedded lawan 1 container), tidak lebih cepat. Data yang diminta: waktu
  seluruh suite, jumlah konteks, versi broker lawan produksi, dan PostgreSQL yang tetap butuh Docker. Varian: hijau pada
  `latest` tidak membuktikan apa pun tentang versi produksi, dan hasilnya bisa berubah tanpa perubahan kode. Tag dipatok dari
  satu sumber yang sama dengan lab dan produksi (di sini `KAFKA_TAG` dari README).
- **Jawaban keliru yang lazim:** "Satu broker, karena embedded dibuat sekali" atau "pakai `latest` biar sama dengan produksi".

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
  Ganti dengan versi yang benar (`@DynamicPropertySource`, ada di `aset/contoh/DasarTes.java`: baca bedanya dengan yang kamu
  tulis) dan jalankan lagi. Lalu pasang pembanding Embedded dan ukur.
  ```
  cp $A/contoh/DasarTes.java src/test/java/lab/idp/checkout/DasarTes.java
  uji -Dtest=AlamatBrokerTest
  cp $A/contoh/DasarEmbedded.java src/test/java/lab/idp/checkout/
  sed 's/extends DasarTes/extends DasarEmbedded/;s/AlamatBrokerTest/AlamatBrokerEmbeddedTest/;s/containsExactly(KAFKA.getBootstrapServers())/isNotEmpty()/' src/test/java/lab/idp/checkout/AlamatBrokerTest.java > src/test/java/lab/idp/checkout/AlamatBrokerEmbeddedTest.java
  for t in AlamatBrokerTest AlamatBrokerEmbeddedTest; do for i in 1 2; do /usr/bin/time -p ./mvnw test -Dtest=$t > mvn.log 2>&1; echo "$t $(grep '^real' mvn.log)"; done; done
  ```
- **Hasil diharapkan:** Run pertama merah: `Expecting actual: ["localhost:59092"]` melawan `localhost:` dengan port acak
  (lima digit, berbeda tiap run). Sesudah perbaikan hijau. Empat baris `real`: kurang lebih 7 sampai 14 detik untuk tiap kelas
  (selisih satu atau dua detik, bisa terbalik). Jangan menyimpulkan satu kelas; K6 mengukur seluruh suite.
  Hapus `AlamatBrokerEmbeddedTest` sesudahnya: ia hanya pembanding waktu.
- **Gerbang 2:** Kalau merah dengan `Cannot connect to the Docker daemon`: Docker belum jalan. Kalau `PG_TAG` atau `KAFKA_TAG`
  kosong, image bernama `postgres:null`: isi ulang `PG_TAG` dan `KAFKA_TAG` di terminal ini.
