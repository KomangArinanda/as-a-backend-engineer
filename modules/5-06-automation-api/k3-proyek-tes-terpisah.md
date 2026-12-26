# K3. Proyek tes terpisah yang memanggil service lewat URL dari env [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tes automation hidup di **proyek Maven sendiri**, di samping service, tanpa
  satu pun kelas service di classpath. Ia hanya tahu alamat (`BASE_URL`) dan kontrak HTTP. Itu yang
  membuatnya black-box: kalau tes bisa mengimpor kelas service, ia sudah bukan black-box.
- **Mekanisme:** (1) **Proyek terpisah**: `pom.xml` sendiri, dependency hanya JUnit 5, AssertJ,
  dan satu library JSON. Parent Spring Boot dipakai hanya supaya versi library tes dikelola
  BOM, tanpa Spring di classpath. (2) **Klien HTTP**: `java.net.http.HttpClient` dari JDK cukup
  dan tanpa dependency. Alternatif yang sering dipakai tim: REST Assured (sintaks fasih
  `given().when().then()`). Kita tidak memakainya supaya kamu melihat apa yang sebenarnya
  terjadi: request, status, body. (3) **Alamat dari lingkungan**: `BASE_URL` dan `WM_URL` dibaca
  dari variabel lingkungan dan **wajib** ada. Tanpa nilai, tes berhenti dengan pesan jelas
  (bukan memakai bawaan yang bisa salah sasaran). Satu kelas dasar memegang klien, parsing
  JSON, dan penjaga host (K4). (4) **Skenario alur**: satu tes menjalankan rangkaian langkah
  seperti pengguna: buat order, bayar, ambil, batalkan. Tiap langkah menegaskan status HTTP
  dan satu hal di body. Alur boleh panjang, karena yang diuji adalah rangkaiannya. Beri
  `.as("POST /orders: %s", body)` di tiap asersi; tanpa asersi per langkah, id `0` berujung `404`
  yang menyesatkan. Nilai harapan datang dari kontrak. Dua batas waktu: sambungan dan jawaban. (5) **Asersi
  di respons, bukan di database**: tes ini tidak punya akses ke database dan tidak boleh
  mencarinya. Efek ke database dibaca lewat `GET`.
- **Analogi:** Penguji yang membeli produk di toko seperti pelanggan: hanya punya pintu toko
  (URL) dan struk (respons), bukan akses ke gudang. Analogi ini berhenti di satu titik:
  pelanggan tidak bisa menyiapkan stok, sedangkan tes kita membuat datanya lewat endpoint klien.
- **Contoh konkret:** Kelas dasar di bawah, plus `SmokeTest` yang memanggil
  `GET /actuator/health`. Tanpa `BASE_URL`, tes berhenti sebelum memanggil apa pun.
- **Salah kaprah umum:** (1) "Boleh langsung baca database untuk memeriksa hasil." Itu
  mengikat tes ke skema dan mematikan sifat black-box, dan di staging kamu sering tidak punya
  aksesnya. (2) "Memakai `@SpringBootTest` untuk memanggil URL." Itu integration test dengan
  langkah ekstra. (3) "REST Assured wajib." Hanya alat. Konsepnya sama.
- **Pendalaman:** [B] REST Assured, Karate, Postman/Newman.
## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Untuk menegaskan `total`, rekan menyalin rumus dari `OrderService` ke proyek tes,
  lalu membandingkan hasil salinan itu dengan respons. Bug apa yang tetap lolos, dan apa gantinya?
- **Pertanyaan varian:** Klien tes hanya diberi `connectTimeout`. Service menerima sambungan, lalu
  tidak pernah menjawab. Apa yang terjadi pada suite, dan apa yang kurang?
- **Kriteria tuntas:** Rumus yang salah tersalin juga salahnya, jadi dua sisi sepakat dan tes hijau.
  Nilai harapan ditulis dari kontrak atau aturan bisnis sebagai angka pasti (2 x 15000 = 30000.00).
  Varian: `connectTimeout` hanya membatasi pembuatan sambungan. Menunggu jawaban tidak berbatas,
  suite menggantung sampai pipeline dipotong. Tambah `timeout` di request.
- **Jawaban keliru yang lazim:** "Impor saja kelas service supaya rumusnya selalu sama."
## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kalau `BASE_URL` tidak diisi, tes gagal sebelum atau
  sesudah mengirim request? Kalau port salah, pesan gagal menyebut apa?
- **Perintah:** Buat proyek tes (versi diisi dari `README.MD`, Boot parent dipakai hanya untuk
  mengelola versi), lalu tulis kelas dasar dan satu tes.
  ```
  mkdir -p ~/labs/spring/5-06/tes-api && cd ~/labs/spring/5-06/tes-api
  cp $REPO/modules/5-06-automation-api/aset/tes-api/pom.xml .
  sed -i.bak "s/BOOT_VERSION/$BOOT_VERSION/;s/JAVA_VERSION/$JAVA_VERSION/" pom.xml && rm pom.xml.bak
  cp -R ../toko/mvnw ../toko/.mvn .
  mkdir -p src/test/java/lab/idp/api
  cat > src/test/java/lab/idp/api/ApiTestBase.java <<'EOF'
  package lab.idp.api;

  import java.io.IOException;
  import java.math.BigDecimal;
  import java.net.URI;
  import java.net.http.HttpClient;
  import java.net.http.HttpRequest;
  import java.net.http.HttpResponse;
  import java.time.Duration;
  import java.util.List;
  import java.util.Set;
  import java.util.UUID;
  import tools.jackson.databind.JsonNode;
  import tools.jackson.databind.json.JsonMapper;

  abstract class ApiTestBase {

      static final String BASE = wajib("BASE_URL");
      static final String WM = wajib("WM_URL");

      static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
      static final JsonMapper JSON = new JsonMapper();

      static {
          pastikanBolehDitembak(BASE);
          pastikanBolehDitembak(WM);
      }

      record Respons(int status, JsonNode body) {
      }

      static String wajib(String nama) {
          String v = System.getenv(nama);
          if (v == null || v.isBlank()) {
              throw new IllegalStateException("variabel lingkungan " + nama + " wajib diisi");
          }
          return v;
      }

      /** Penjaga: hanya host lokal, kecuali host itu ditulis eksplisit di HOST_DIIZINKAN. */
      static void pastikanBolehDitembak(String url) {
          String host = URI.create(url).getHost();
          Set<String> lokal = Set.of("localhost", "127.0.0.1", "[::1]");
          String izin = System.getenv().getOrDefault("HOST_DIIZINKAN", "");
          if (host == null || !lokal.contains(host) && !List.of(izin.split(",")).contains(host)) {
              throw new IllegalStateException("menolak menembak host non-lokal: " + host);
          }
      }

      static Respons kirim(String metode, String base, String path, String json) {
          try {
              HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(10));
              if (json == null) {
                  b.method(metode, HttpRequest.BodyPublishers.noBody());
              } else {
                  b.header("Content-Type", "application/json").method(metode, HttpRequest.BodyPublishers.ofString(json));
              }
              HttpResponse<String> r = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
              return new Respons(r.statusCode(), r.body().isBlank() ? null : JSON.readTree(r.body()));
          } catch (IOException e) {
              throw new IllegalStateException("gagal memanggil " + base + path, e);
          } catch (InterruptedException e) {
              Thread.currentThread().interrupt();
              throw new IllegalStateException(e);
          }
      }

      static Respons get(String path) {
          return kirim("GET", BASE, path, null);
      }

      static Respons post(String path, String json) {
          return kirim("POST", BASE, path, json);
      }

      static String unik() {
          return UUID.randomUUID().toString().substring(0, 8);
      }

      /** Tiap tes membuat pelanggannya sendiri, dengan email unik. */
      static long buatPelanggan() {
          Respons r = post("/customers", "{\"email\":\"" + unik() + "@tes.local\",\"nama\":\"Tes\"}");
          if (r.status() != 201) {
              throw new IllegalStateException("gagal membuat pelanggan: " + r.status());
          }
          return r.body().path("id").asLong();
      }

      static String bodyOrder(long pelangganId, BigDecimal harga) {
          return "{\"customerId\":" + pelangganId + ",\"items\":[{\"produk\":\"Kopi\",\"jumlah\":1,\"harga\":" + harga + "}]}";
      }

      /** Harga unik per tes, supaya stub gateway untuk satu tes tidak mengenai tes lain. */
      static BigDecimal hargaUnik() {
          return BigDecimal.valueOf(100_000 + (long) (Math.random() * 900_000), 2).add(BigDecimal.valueOf(1000));
      }

      /** Stub gateway yang hanya cocok untuk jumlah tagihan tertentu. Mengembalikan id stub. */
      static String stubGateway(BigDecimal jumlah, String responJson) {
          String stub = "{\"priority\":1,\"request\":{\"method\":\"POST\",\"url\":\"/payments\","
                  + "\"bodyPatterns\":[{\"matchesJsonPath\":\"$[?(@.amount == " + jumlah + ")]\"}]},\"response\":" + responJson + "}";
          return kirim("POST", WM, "/__admin/mappings", stub).body().path("id").asString();
      }

      static void hapusStub(String id) {
          kirim("DELETE", WM, "/__admin/mappings/" + id, null);
      }

      static int jumlahPanggilanGateway(BigDecimal jumlah) {
          String q = "{\"method\":\"POST\",\"url\":\"/payments\",\"bodyPatterns\":[{\"matchesJsonPath\":\"$[?(@.amount == " + jumlah + ")]\"}]}";
          return kirim("POST", WM, "/__admin/requests/count", q).body().path("count").asInt();
      }
  }
  EOF
  cat > src/test/java/lab/idp/api/SmokeTest.java <<'EOF'
  package lab.idp.api;

  import static org.assertj.core.api.Assertions.assertThat;

  import org.junit.jupiter.api.Test;

  class SmokeTest extends ApiTestBase {

      @Test
      void healthUp() {
          Respons r = get("/actuator/health");
          assertThat(r.status()).isEqualTo(200);
          assertThat(r.body().path("status").asString()).isEqualTo("UP");
      }
  }
  EOF
  ```
  Jalankan tiga kali: tanpa env, dengan port salah, dan benar.
  ```
  ./mvnw -q test > a.log 2>&1; echo "tanpa env: $?"; grep -ho "variabel lingkungan [A-Z_]* wajib diisi" a.log | head -1
  BASE_URL=http://127.0.0.1:1 WM_URL=http://127.0.0.1:56457 ./mvnw -q test > b.log 2>&1; echo "port salah: $?"; grep -ho "gagal memanggil [^ ]*" b.log | head -1
  export BASE_URL=http://127.0.0.1:58560 WM_URL=http://127.0.0.1:56457
  ./mvnw test > c.log 2>&1; echo "benar: $?"; grep -E "Tests run:.*[0-9]$|BUILD" c.log
  rm a.log b.log c.log
  ```
- **Hasil diharapkan:** `tanpa env: 1` dan `variabel lingkungan BASE_URL wajib diisi`; `port salah: 1`
  dan `gagal memanggil http://127.0.0.1:1/actuator/health`; `benar: 0`, `Tests run: 1, Failures: 0,
  Errors: 0, Skipped: 0`, `BUILD SUCCESS`. Unduhan pertama bisa beberapa menit. Compose dari K2
  harus masih menyala. `export` di atas dipakai di semua konsep berikutnya: ketik ulang di
  terminal baru.
- **Gerbang 2:** `pastikanBolehDitembak`, `hargaUnik`, dan `stubGateway` belum perlu dipahami:
  "kita bahas di K4".
