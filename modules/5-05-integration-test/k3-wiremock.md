# K3. WireMock: menggantikan payment gateway dengan server HTTP palsu yang bisa diperiksa [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `PaymentClient` memanggil gateway lewat HTTP sungguhan. Di tes, kita menjalankan
  **WireMock**, server HTTP di port acak yang menjawab sesuai stub, dan kita arahkan base URL klien
  ke sana lewat properti. Klien kita tidak tahu bedanya. Kita juga bisa memeriksa **request
  apa yang dikirim**.
- **Mekanisme:** (1) **Server.** `new WireMockServer(options().dynamicPort())`, dinyalakan sekali di
  blok `static` kelas dasar (sama seperti container, K2). Dependency: artefak
  `wiremock-standalone` (Persiapan), kelas di paket `com.github.tomakehurst.wiremock`.
  TODO(verify): paket berubah di rilis mayor berikutnya. (2) **Mengarahkan klien.** `@DynamicPropertySource`
  mendaftarkan `payment.url` dengan `WM::baseUrl`, dievaluasi saat konteks dibuat, setelah WireMock
  jalan. Properti ini mengalahkan yang ada di `application.properties`. (3) **Stub.**
  `WM.stubFor(post(urlEqualTo("/payments")).willReturn(aResponse().withStatus(200)...))`:
  jika request cocok, kembalikan respons ini. Sukses, 500, `withFixedDelay(ms)` untuk lambat, atau body
  sembarang untuk respons rusak. (4) **Verifikasi.** `WM.verify(n, postRequestedFor(...)
  .withHeader(...).withRequestBody(equalToJson(...)))` memastikan request yang **keluar** dari aplikasi
  benar: jalur, header (`Idempotency-Key`), body, dan jumlah panggilan. Stub saja hanya
  membuktikan klien bisa membaca jawaban. (5) **Bersih.** `WM.resetAll()` di `@BeforeEach`
  membuang stub dan jurnal request tes sebelumnya. Request tanpa stub yang cocok dijawab
  **404**, dan tercatat di `WM.findAllUnmatchedRequests()`.
- **Analogi:** Aktor pengganti di latihan: ia membaca naskah (stub) dan kamu mencatat apa yang
  kamu ucapkan kepadanya (verify). Analogi ini berhenti di satu titik: naskahnya kamu tulis sendiri,
  jadi kalau gateway asli berubah, stub tetap lulus dan produksi gagal. Kontrak perlu dijaga
  terpisah.
- **Contoh konkret:** `K3Test` menstub gateway sukses, memanggil `POST /orders/checkout`,
  dan memverifikasi satu request `POST /payments` dengan `Content-Type` JSON. Tes kedua tidak
  menstub apa pun: WireMock menjawab 404, `PaymentClient` menganggapnya penolakan, dan aplikasi
  menjawab 502.
- **Salah kaprah umum:** (1) "WireMock menguji gateway." Ia menguji **klien kita**. (2) "Stub
  cukup, verify tidak perlu." Tanpa verify, header yang hilang tidak ketahuan. (3) "Pakai
  gateway sandbox sungguhan saja." Lambat, bisa mati, tidak bisa memaksa error 500 atau
  timeout sesuai permintaan, dan tes jadi bergantung jaringan.
- **Pendalaman:** [S] Scenarios (stub berubah menurut status), dipakai di K5. [S] Mapping dari
  berkas JSON. [B] Rekam dan putar ulang (record and playback).
- **Studi kasus halaman:** klien menambah `?channel=web`, stub `urlEqualTo("/payments")` tidak
  cocok, aplikasi menjawab 502; `findAllUnmatchedRequests()` menunjukkannya. Perbaikan:
  `urlPathEqualTo` + `withQueryParam`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** "Supaya tidak ditulis ulang", rekan memasang stub sukses sekali saja di
  `@BeforeAll`. Kelas dasar tetap memanggil `WM.resetAll()` di `@BeforeEach`. Apa yang dijawab
  aplikasi di tes checkout, dan kenapa?
- **Pertanyaan varian:** Kamu mau membuktikan bahwa `bayar` untuk order yang sudah `DIBAYAR` tidak
  menagih lagi. Apa saja yang kamu tegaskan?
- **Kriteria tuntas:** `resetAll` di `@BeforeEach` jalan sesudah `@BeforeAll`, jadi stub sudah
  terhapus. WireMock menjawab 404, klien menganggapnya penolakan, aplikasi menjawab 502. Pasang
  stub di tes (atau `@BeforeEach` sesudah reset). Varian: panggilan kedua dijawab 409, dan jurnal
  WireMock tetap berisi satu request saja dari panggilan pertama (`verify(1, ...)`), atau reset
  jurnal lalu `verify(0, ...)` (juga `verify(0, ...)` bila order ditanam langsung sebagai `DIBAYAR`); status di database tetap `DIBAYAR`.
- **Jawaban keliru yang lazim:** "Kalau stub salah, tes gagal."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tes kedua tidak punya stub. Status HTTP apa dari
  aplikasi kita, dan berapa request tak cocok yang dicatat WireMock?
- **Perintah:** Ganti kelas dasar dengan versi yang memuat WireMock, lalu tulis tesnya.
  ```
  cd ~/labs/spring/5-05
  # berkas ini menggantikan IntegrationTestBase dari K2. K2ATest dan K2BTest tetap jalan.
  cat > src/test/java/lab/idp/toko/IntegrationTestBase.java <<'EOF'
  package lab.idp.toko;

  import com.github.tomakehurst.wiremock.WireMockServer;
  import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
  import org.junit.jupiter.api.BeforeEach;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
  import org.springframework.boot.test.context.SpringBootTest;
  import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
  import org.springframework.jdbc.core.JdbcTemplate;
  import org.springframework.test.context.ActiveProfiles;
  import org.springframework.test.context.DynamicPropertyRegistry;
  import org.springframework.test.context.DynamicPropertySource;
  import org.springframework.test.context.transaction.TestTransaction;
  import org.springframework.test.web.servlet.client.RestTestClient;
  import org.testcontainers.postgresql.PostgreSQLContainer;

  @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
  @AutoConfigureRestTestClient
  @ActiveProfiles("test")
  abstract class IntegrationTestBase {

      @ServiceConnection
      static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

      static final WireMockServer WM = new WireMockServer(WireMockConfiguration.options().dynamicPort());

      static {
          PG.start();
          WM.start();
      }

      @DynamicPropertySource
      static void properti(DynamicPropertyRegistry r) {
          r.add("payment.url", WM::baseUrl);
      }

      @Autowired RestTestClient http;
      @Autowired JdbcTemplate jdbc;

      @BeforeEach
      void bersihkan() {
          WM.resetAll();
          if (!TestTransaction.isActive()) { // TRUNCATE di dalam transaksi tes menahan kunci tabel (K4)
              jdbc.execute("TRUNCATE order_items, orders, customers RESTART IDENTITY CASCADE");
          }
      }
  }
  EOF
  ```
  ```
  cat > src/test/java/lab/idp/toko/K3Test.java <<'EOF'
  package lab.idp.toko;

  import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
  import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
  import static com.github.tomakehurst.wiremock.client.WireMock.post;
  import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
  import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

  import org.junit.jupiter.api.Test;
  import org.springframework.http.MediaType;

  class K3Test extends IntegrationTestBase {

      static final String BODY = "{\"customerId\":1,\"items\":[{\"produk\":\"Kopi\",\"jumlah\":2,\"harga\":25000.00}]}";

      @Test
      void stubSukses_requestKeGatewayDiverifikasi() {
          jdbc.update("INSERT INTO customers(email, full_name) VALUES ('a@mail.test', 'A')");
          WM.stubFor(post(urlEqualTo("/payments")).willReturn(aResponse().withStatus(200)
                  .withHeader("Content-Type", "application/json")
                  .withBody("{\"status\":\"APPROVED\",\"ref\":\"PAY-1\"}")));

          http.post().uri("/orders/checkout").contentType(MediaType.APPLICATION_JSON).body(BODY)
                  .exchange().expectStatus().isCreated();

          WM.verify(1, postRequestedFor(urlEqualTo("/payments")).withHeader("Content-Type", equalTo("application/json")));
          System.out.println(">> request diterima: " + WM.getAllServeEvents().size());
      }

      @Test
      void tanpaStub_wiremockMenjawab404() {
          jdbc.update("INSERT INTO customers(email, full_name) VALUES ('a@mail.test', 'A')");

          http.post().uri("/orders/checkout").contentType(MediaType.APPLICATION_JSON).body(BODY)
                  .exchange().expectStatus().isEqualTo(502);

          System.out.println(">> tidak cocok: " + WM.findAllUnmatchedRequests().size());
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K3Test > k3.log 2>&1
  grep -E ">> |Tests run:|BUILD" k3.log | cut -c1-120
  ```
- **Hasil diharapkan:** `>> request diterima: 1`, `>> tidak cocok: 1` (urutan dua baris ini bisa
  terbalik), `Tests run: 2, Failures: 0`, dan `BUILD SUCCESS`. Kalau `K2*Test` masih ada,
  ia ikut dikompilasi tetapi tidak dijalankan karena `-Dtest=K3Test`.
- **Gerbang 2:** Baris `if (!TestTransaction.isActive())` di kelas dasar belum perlu dipahami.
  Kalau mentee bertanya, bilang "kita bahas di K4".
