# K1. Apa yang ditangkap integration test, dan berapa banyak yang cukup [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Integration test menjalankan aplikasi **utuh**: controller, service, repository,
  transaksi, mapping, konfigurasi, dan PostgreSQL asli. Hanya pihak luar (di sini payment
  gateway HTTP) yang diganti. Ia menangkap bug **di sambungan** antar layer, yang tidak bisa
  dilihat tes yang memegang satu layer saja.
- **Mekanisme:** Tiga kelompok bug yang lolos dari unit test. (1) **Transaksi**: `@Transactional`
  hanya bekerja lewat proxy Spring. Tes service dengan mock memanggil objek langsung, jadi
  anotasi itu tidak pernah aktif. Rollback, commit, dan lazy loading baru terlihat bila ada
  transaksi sungguhan (2-02 K7 untuk proxy, 4-08 untuk transaksi di Spring). (2) **Konfigurasi**:
  properti yang hilang, bean yang tidak terpasang, skema yang tidak cocok dengan entity.
  Slice dan mock tidak memuat konteks utuh, jadi tidak menyentuhnya. (3) **Serialisasi lintas
  batas**: JSON masuk, entity, JSON keluar, dan request ke pihak luar. Tiap potongan bisa benar
  sendiri-sendiri dan salah bila disambung. Harganya: tiap tes memuat konteks Spring dan
  container, jadi kurang lebih detik per kelas (konteks yang sama dipakai ulang, K2).
  Karena mahal, jumlahnya **sedikit**: jalur sukses utama, tiap jalur kegagalan yang berarti
  (terutama outbound), dan efek ke database. Bukan tiap kombinasi validasi: itu tugas slice web.
- **Analogi:** Uji coba mesin yang sudah dirakit: tiap komponen sudah lolos uji bangku, tetapi
  baut yang lupa dipasang baru ketahuan saat mesin dinyalakan. Analogi ini berhenti di satu
  titik: menyalakan mesin itu lambat dan mahal, jadi kamu tidak mengulanginya untuk tiap
  variasi kecil.
- **Contoh konkret:** `K1Test` memanggil `POST /orders` lewat HTTP sungguhan, dan menegaskan
  respons serta isi tabel `orders` dan `order_items`. Run pertama gagal sebelum tes jalan
  karena properti `payment.url` tidak ada: bug konfigurasi yang hanya terlihat saat konteks
  utuh naik. Setelah properti diberikan, tes hijau.
- **Salah kaprah umum:** (1) "Coverage tinggi di unit test berarti aplikasi benar." Coverage
  mengukur baris yang dijalankan, bukan sambungan antar layer. (2) "Integration test
  menggantikan unit test." Tidak: ia lambat dan sulit menunjuk penyebab. Unit test untuk
  aturan bisnis, integrasi untuk sambungan. (3) "Semua dependensi di-mock supaya cepat."
  Itu unit test dengan nama lain. Di integrasi hanya yang **di luar proses kita** yang diganti.
  (4) "Outbound selalu di-mock seperti HTTP." Tidak: modul ini memalsukan HTTP dengan WireMock,
  tetapi outbound Kafka diuji dengan broker nyata (Testcontainers), karena yang berisiko ada di
  serializer, key, dan error handler yang ikut dilewati bila brokernya dipalsukan. Praktiknya di 7-07.
- **Pendalaman:** [S] Piramida lawan "trophy" (lebih banyak integrasi). [B] Contract test
  untuk outbound (bukan WireMock tulisan tangan).
- **Studi kasus halaman:** `spring.jackson.property-naming-strategy=SNAKE_CASE` mengubah JSON
  masuk, keluar, dan request `RestClient` ke gateway (`order_no`), sementara tes service tetap hijau.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan menambah field `catatan` di entity `Order` tetapi lupa mengubah skema
  (`ddl-auto=validate`). Semua tes service (mock) hijau. Level tes mana yang paling murah
  menangkapnya, pada tahap apa ia gagal, dan apa bedanya dengan kegagalan asersi?
- **Pertanyaan varian:** Dua bug baru: (a) kupon `HEMAT10` memotong 10 rupiah, bukan 10 persen;
  (b) pelanggan tidak dikenal kini dijawab 500, bukan 404, karena satu `@ExceptionHandler`
  terhapus. Level paling murah untuk masing-masing, dan kenapa bukan integrasi?
- **Kriteria tuntas:** Slice data (5-04) dengan skema nyata sudah cukup; integration test juga
  menangkapnya tetapi lebih mahal. Gagal saat konteks dirakit (`Schema validation: missing column`),
  sebelum method tes jalan: tercatat `Errors`, bukan `Failures`, dan semua tes yang memakai konteks
  itu ikut merah. Varian: (a) unit test service (aturan hitung murni); (b) slice web (5-03),
  pemetaan error ada di lapisan web dan tidak butuh database.
- **Jawaban keliru yang lazim:** "Satu integration test besar untuk semuanya cukup."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Run pertama `K1Test` tanpa `payment.url`: gagal di mana,
  dan sebelum atau sesudah tes dijalankan? Setelah properti diberikan, apa saja yang nyata di
  tes ini?
- **Perintah:**
  ```
  cd ~/labs/spring/5-05
  cat > src/test/java/lab/idp/toko/K1Test.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;

  import org.junit.jupiter.api.Test;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
  import org.springframework.boot.test.context.SpringBootTest;
  import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
  import org.springframework.http.MediaType;
  import org.springframework.jdbc.core.JdbcTemplate;
  import org.springframework.test.context.ActiveProfiles;
  import org.springframework.test.web.servlet.client.RestTestClient;
  import org.testcontainers.junit.jupiter.Container;
  import org.testcontainers.junit.jupiter.Testcontainers;
  import org.testcontainers.postgresql.PostgreSQLContainer;

  @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
  @AutoConfigureRestTestClient
  @ActiveProfiles("test")
  @Testcontainers
  class K1Test {

      @Container
      @ServiceConnection
      static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

      @Autowired RestTestClient http;
      @Autowired JdbcTemplate jdbc;

      @Test
      void buatOrder_melewatiSemuaLayerSampaiDatabase() {
          jdbc.update("INSERT INTO customers(email, full_name) VALUES ('a@mail.test', 'A')");

          http.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                  .body("{\"customerId\":1,\"items\":[{\"produk\":\"Kopi\",\"jumlah\":2,\"harga\":25000.00}]}")
                  .exchange()
                  .expectStatus().isCreated()
                  .expectBody()
                  .jsonPath("$.status").isEqualTo("BARU")
                  .jsonPath("$.total").isEqualTo(50000.00);

          assertThat(jdbc.queryForObject("SELECT count(*) FROM orders WHERE status = 'BARU'", Integer.class)).isEqualTo(1);
          assertThat(jdbc.queryForObject("SELECT count(*) FROM order_items", Integer.class)).isEqualTo(1);
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K1Test > k1.log 2>&1
  grep -m1 -o "Could not resolve placeholder '[A-Z_]*'" k1.log
  grep -E "Tests run:|BUILD" k1.log | tail -2
  ```
  Beri properti lewat atribut anotasi, lalu jalankan lagi:
  ```
  sed -i.bak 's|RANDOM_PORT)|RANDOM_PORT, properties = "payment.url=http://localhost:1")|' src/test/java/lab/idp/toko/K1Test.java && rm src/test/java/lab/idp/toko/K1Test.java.bak
  ./mvnw test -Dtest=K1Test 2>&1 | grep -E "Tests run:|BUILD"
  ```
- **Hasil diharapkan:** Run pertama: `Could not resolve placeholder 'PAYMENT_URL'`, lalu
  `Tests run: 1, Failures: 0, Errors: 1` dan `BUILD FAILURE`. Tes tidak sempat jalan:
  konteks gagal naik. Run kedua: `Tests run: 1, Failures: 0, Errors: 0` dan `BUILD SUCCESS`,
  kurang lebih beberapa detik (start container dan konteks). URL `localhost:1` tidak pernah
  dipanggil karena `POST /orders` tidak membayar.
- **Gerbang 2:** Kalau mentee menyimpulkan "berarti semua tes sebaiknya begini": tanya
  "berapa lama 200 tes seperti ini, dan siapa yang menunjuk penyebabnya saat satu merah?"
