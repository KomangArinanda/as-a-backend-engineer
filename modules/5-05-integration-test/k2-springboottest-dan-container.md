# K2. `@SpringBootTest` dengan port acak, klien tes, dan container yang dibagi antar kelas [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `@SpringBootTest(webEnvironment = RANDOM_PORT)` menaikkan seluruh aplikasi dengan
  server web sungguhan di port acak. Tes memanggilnya lewat HTTP dengan klien tes. PostgreSQL
  datang dari Testcontainers dan disambungkan oleh `@ServiceConnection`. Satu container dan
  satu konteks Spring dipakai bersama semua kelas tes.
- **Mekanisme:** (1) **Lingkungan web.** `RANDOM_PORT` menjalankan Tomcat sungguhan, jadi request
  melewati filter, serialisasi JSON, dan penanganan error seperti di produksi. Default
  `MOCK` tidak membuka port (dipakai `MockMvc`). (2) **Klien tes.** Di versi referensi pakai
  `RestTestClient` (`org.springframework.test.web.servlet.client`) dengan `@AutoConfigureRestTestClient`
  (`org.springframework.boot.resttestclient.autoconfigure`). Ia sudah menunjuk ke port acak:
  `http.get().uri("/orders/1").exchange().expectStatus().isOk()`. `TestRestTemplate` masih ada
  (`org.springframework.boot.resttestclient`, dengan `@AutoConfigureTestRestTemplate`), tetapi
  ceritanya sama. Dua-duanya butuh dependency tes dari Initializr (`spring-restclient`). (3) **Container bersama.** Di 5-04
  container hidup per kelas (`@Container static`). Di sini kita membuat satu kelas dasar
  abstrak dengan field `static final PostgreSQLContainer` yang dinyalakan di blok `static`.
  Semua kelas anak memakainya. `@ServiceConnection` pada field itu tetap bekerja. Container
  dihapus Ryuk saat JVM tes selesai. (4) **Cache konteks.** Spring menyimpan konteks yang sudah
  naik dan memakainya lagi untuk kelas tes dengan konfigurasi **identik** (anotasi, profil,
  properti). Kelas kedua tidak membayar waktu start lagi. Konfigurasi berbeda berarti konteks
  baru (K6).
- **Analogi:** Satu bengkel dengan satu ruang mesin yang dinyalakan pagi dan dimatikan sore,
  dipakai bergantian oleh semua mekanik. Analogi ini berhenti di satu titik: ruang itu tidak
  dibersihkan antar mekanik. Kebersihan data urusan kita (K4).
- **Contoh konkret:** `K2ATest` dan `K2BTest` sama-sama mewarisi `IntegrationTestBase`. Keduanya
  mencetak id container. Hasilnya id yang sama, satu container PostgreSQL, dan satu konteks
  Spring yang naik.
- **Salah kaprah umum:** (1) "`RANDOM_PORT` dan `MockMvc` sama saja." `MockMvc` tidak membuka
  port dan berjalan di thread tes, yang berpengaruh ke transaksi (K4). (2) "Tiap kelas
  mendapat konteks baru." Tidak, bila konfigurasinya identik. (3) "Container bersama aman
  karena Testcontainers membersihkannya." Ia hanya dihapus di akhir JVM. Data antar tes
  urusanmu. (4) "`@ServiceConnection` mengurus semua koneksi." Ia hanya mengganti bean bawaan Boot.
  Kode yang membaca properti sendiri (mis. `KafkaProperties` untuk producer DLQ) tetap membaca
  `application.properties` dan butuh `@DynamicPropertySource` (7-07 K2 dan K5).
- **Pendalaman:** [S] `@TestConfiguration` dengan bean `@ServiceConnection` (pola Initializr).
  [B] Reuse container antar run (`testcontainers.reuse.enable`).
- **Studi kasus halaman:** alamat `http://localhost:<port>` yang ditulis mati membuat tes bicara
  dengan aplikasi dev yang sedang jalan (404 dari database lain) atau gagal I/O di CI.
- `@Container` di kelas dasar mematikan container sesudah tiap kelas, padahal konteks yang di-cache
  masih menunjuk ke sana. Karena itu kelas dasar memanggil `start()` sendiri.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Satu kelas tes memakai `@SpringBootTest` tanpa `webEnvironment`, lalu meminta
  nomor port lewat `@LocalServerPort`. Apa yang terjadi, dan kenapa?
- **Pertanyaan varian:** Lima kelas mewarisi kelas dasar yang sama. Kelas yang jalan kedua diberi
  `@DirtiesContext`. Berapa kali konteks Spring dirakit dalam satu run?
- **Kriteria tuntas:** Mode bawaan `MOCK` tidak membuka port, jadi `local.server.port` tidak ada
  dan tes gagal saat disiapkan (`Could not resolve placeholder 'local.server.port'`). Perlu
  `RANDOM_PORT`. Varian: dua kali. Kelas pertama merakit, kelas kedua memakai lalu menutupnya
  sesudah selesai, kelas ketiga merakit lagi dan dipakai sampai kelas kelima.
- **Jawaban keliru yang lazim:** "Lima kelas berarti lima container."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua kelas tes, satu kelas dasar. Berapa container
  PostgreSQL yang dibuat? Berapa kali baris `Started K2...` muncul di log?
- **Perintah:**
  ```
  cd ~/labs/spring/5-05
  rm -f src/test/java/lab/idp/toko/K1Test.java
  # kalau barusan menjalankan tes, tunggu 15 detik dulu supaya container run lama hilang
  docker ps -a -q | sort > container-awal.txt
  cat > src/test/java/lab/idp/toko/IntegrationTestBase.java <<'EOF'
  package lab.idp.toko;

  import org.junit.jupiter.api.BeforeEach;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
  import org.springframework.boot.test.context.SpringBootTest;
  import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
  import org.springframework.jdbc.core.JdbcTemplate;
  import org.springframework.test.context.ActiveProfiles;
  import org.springframework.test.web.servlet.client.RestTestClient;
  import org.testcontainers.postgresql.PostgreSQLContainer;

  @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "payment.url=http://localhost:1")
  @AutoConfigureRestTestClient
  @ActiveProfiles("test")
  abstract class IntegrationTestBase {

      @ServiceConnection
      static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

      static {
          PG.start();
      }

      @Autowired RestTestClient http;
      @Autowired JdbcTemplate jdbc;

      @BeforeEach
      void bersihkan() {
          jdbc.execute("TRUNCATE order_items, orders, customers RESTART IDENTITY CASCADE");
      }
  }
  EOF
  ```
  ```
  cat > src/test/java/lab/idp/toko/K2ATest.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;

  import org.junit.jupiter.api.Test;

  class K2ATest extends IntegrationTestBase {

      @Test
      void database_kosong_dan_servernya_hidup() {
          assertThat(jdbc.queryForObject("SELECT count(*) FROM orders", Integer.class)).isZero();
          http.get().uri("/orders/999").exchange().expectStatus().isNotFound();
          System.out.println(">> kelas=" + getClass().getSimpleName() + " container=" + PG.getContainerId().substring(0, 12));
      }
  }
  EOF
  sed 's/K2ATest/K2BTest/' src/test/java/lab/idp/toko/K2ATest.java > src/test/java/lab/idp/toko/K2BTest.java
  ```
  ```
  ./mvnw test -Dtest='K2*Test' > k2.log 2>&1
  grep -E ">> kelas|Tests run:|BUILD" k2.log | cut -c1-120
  echo "container postgres dibuat: $(grep -c 'Creating container for image: postgres' k2.log)"
  echo "konteks Spring naik: $(grep -c ' Started K2' k2.log)"
  sleep 15; docker ps -a -q | sort | diff - container-awal.txt && echo "sama dengan awal"
  ```
- **Hasil diharapkan:** Dua baris `>> kelas=K2...Test container=<12 heksadesimal>` dengan id
  yang **sama**, dua baris `Tests run: 1, Failures: 0` plus ringkasan `Tests run: 2, Failures: 0`,
  `BUILD SUCCESS`. Lalu `container postgres dibuat: 1` dan `konteks Spring naik: 1`. Setelah
  kurang lebih 10 sampai 15 detik (container Ryuk ikut hilang), `sama dengan awal`. Kalau
  `diff` masih menunjukkan beda, ulangi sekali lagi. Urutan kelas A dan B bisa terbalik.
- **Gerbang 2:** Kalau mentee ingin menambahkan `@DirtiesContext` "supaya segar": tanya
  "berapa kali konteks harus naik, dan apa untungnya buat data?" (Data ada di database, bukan di
  konteks. `@DirtiesContext` bukan alat pembersih: di lab ini konteks baru menjalankan ulang
  `schema.sql` (tabel terhapus sebagai efek samping), di project lain datanya bisa tetap ada.)
