# K1. Sumber dan prioritas properti: siapa yang menang [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Konfigurasi adalah data yang berubah per lingkungan, jadi ia tidak boleh
  ditulis di kode. Spring mengumpulkannya dari banyak sumber ke satu `Environment`.
  Satu kunci bisa ada di beberapa sumber. **Yang berprioritas tertinggi menang**, tanpa
  error dan tanpa peringatan. Kalau kamu tidak tahu urutannya, kamu tidak tahu nilai
  mana yang sedang dipakai aplikasimu.
- **Mekanisme:** Urutan yang kita buktikan di lab (tinggi ke rendah): (1) argumen baris
  perintah `--app.salam=...`, (2) `SPRING_APPLICATION_JSON`, (3) properti JVM `-Dapp.salam=...`,
  (4) variabel lingkungan OS, (5) berkas `config/application.yml` di folder kerja,
  (6) `application.yml` di dalam jar. Daftar lengkap ada di dokumentasi (TODO(verify): URL).
  Di folder yang sama `application.properties` mengalahkan `application.yml`, jadi
  Initializr dan YAML buatanmu bisa bertabrakan. **Relaxed binding:** kunci
  `app.payment-gateway.base-url` bisa diisi dari variabel lingkungan
  `APP_PAYMENTGATEWAY_BASEURL` (bentuk resmi: titik jadi garis bawah, strip dibuang, huruf
  besar) atau `APP_PAYMENT_GATEWAY_BASE_URL` (strip jadi garis bawah, masih diterima).
  Bentuk campuran seperti `APP_PAYMENT_GATEWAY_BASEURL` diabaikan.
  Aturan ini perlu karena banyak sistem tidak mengizinkan titik atau strip di nama variabel.
  **`@Value` versus binding:** `@Value("${kunci:default}")` membaca satu kunci tunggal,
  tanpa tipe kelompok, tanpa validasi, dan dengan default yang bisa menutupi kesalahan.
  Di `@Value`, tulis kunci dalam bentuk kebab-case (`app.payment-gateway.base-url`):
  bentuk `app.paymentGateway.baseUrl` tidak ketemu walau YAML-nya ada. Kelompok kunci
  yang saling terkait lebih baik diikat ke satu kelas (K3).
- **Analogi:** Tumpukan transparansi di proyektor. Kamu melihat lapisan paling atas
  yang punya tulisan di posisi itu. Analogi ini berhenti di satu titik: lapisan bawah
  tetap terbaca di tempat lapisan atas kosong, itu sebabnya nilai bisa "diwarisi".
- **Contoh konkret:** `application.yml` mengatakan timeout 5 detik. Operator di server
  menyalakan `APP_PAYMENT_GATEWAY_TIMEOUT_MS=1000` tanpa menyentuh jar. Tanpa mengubah
  kode, perilaku berubah. Argumen `--app.payment-gateway.timeout-ms=500` mengalahkan
  keduanya, dan yang terakhir inilah yang tampil di daftar proses server (K4).
- **Salah kaprah umum:** (1) "Yang tertulis di `application.yml` pasti yang dipakai."
  Variabel lingkungan atau argumen bisa menimpanya diam-diam. (2) "`@Value` dan
  `@ConfigurationProperties` sama saja." `@Value` tidak memvalidasi dan default-nya
  menyembunyikan salah ketik. (3) "Nama variabel lingkungan bebas." Ia harus cocok
  dengan kunci lewat aturan relaxed binding, kalau tidak ia diabaikan tanpa suara.
- **Pendalaman:** [S] `spring.config.import` untuk memuat berkas tambahan. [B] Config
  server terpusat (di luar kurikulum ini).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah jar berisi `application.yml` dengan `app.ekspor.batas: 50`. Di folder kerja ada
  `config/application.properties` berisi `app.ekspor.batas=100`, di shell ada
  `APP_EKSPOR_BATAS=300`, dan perintahnya `java -Dapp.ekspor.batas=200 -jar app.jar`. Nilai
  mana yang dipakai? Kalau `-D` dihapus, jadi berapa? Bagaimana kamu membuktikannya?
- **Pertanyaan varian:** Kuncinya `app.ekspor.ukuran-halaman`. Tiga server mengisi variabel berbeda:
  `APP_EKSPOR_UKURAN_HALAMAN`, `APP_EKSPOR_UKURANHALAMAN`, dan `APP_EKSPORUKURAN_HALAMAN`.
  Server mana yang membaca nilainya?
- **Kriteria tuntas:** 200, lalu 300 sesudah `-D` dihapus: properti JVM di atas variabel lingkungan, yang di atas
  berkas. Bukti: cetak nilai beserta nama property source-nya (`systemProperties`,
  `systemEnvironment`). Varian: dua yang pertama terbaca (strip jadi garis bawah, atau strip
  dibuang). Yang ketiga tidak, karena titik antara `ekspor` dan kuncinya hilang.
- **Jawaban keliru yang lazim:** "Berkas di `config/` menang karena paling dekat dengan aplikasi." "Variabel lingkungan
  selalu menang atas apa pun."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kunci `app.salam` ada di YAML, di variabel
  lingkungan, di properti JVM, dan di argumen. Urutkan siapa yang menang satu per satu
  saat sumber di atasnya kamu tambahkan. Variabel `APP_PAYMENT_GATEWAY_BASE_URL`
  ikut terbaca untuk kunci `app.payment-gateway.base-url`, ya atau tidak?
- **Perintah:**
  ```
  mkdir -p src/main/java/lab/idp/latihan/k1 src/main/java/lab/idp/latihan/k1b
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k1/K1.java <<'EOF'
  package lab.idp.latihan.k1;

  import org.springframework.boot.Banner;
  import org.springframework.boot.WebApplicationType;
  import org.springframework.boot.builder.SpringApplicationBuilder;
  import org.springframework.context.ConfigurableApplicationContext;
  import org.springframework.core.env.ConfigurableEnvironment;
  import org.springframework.core.env.PropertySource;

  public class K1 {

      public static void main(String[] args) {
          ConfigurableApplicationContext ctx = new SpringApplicationBuilder(K1.class)
              .web(WebApplicationType.NONE)
              .bannerMode(Banner.Mode.OFF)
              .logStartupInfo(false)
              .run(args);
          ConfigurableEnvironment env = ctx.getEnvironment();
          for (String kunci : new String[] {"app.salam", "app.payment-gateway.base-url"}) {
              String nilai = env.getProperty(kunci);
              String sumber = "-";
              for (PropertySource<?> ps : env.getPropertySources()) {
                  if (ps.getName().startsWith("configurationProperties")) continue;
                  if (ps.containsProperty(kunci)) { sumber = ps.getName().replaceAll(" via location.*", ""); break; }
              }
              System.out.println(kunci + " = " + nilai + "   <- " + sumber);
          }
          ctx.close();
      }
  }
  EOF
  ```
  ```
  cat > src/main/resources/application.yml <<'EOF'
  app:
    salam: dari-yaml
    payment-gateway:
      base-url: https://dev.payment.local
      timeout-ms: 5000
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jl lab.idp.latihan.k1.K1
  APP_SALAM=dari-env jl lab.idp.latihan.k1.K1
  APP_SALAM=dari-env jl lab.idp.latihan.k1.K1 --app.salam=dari-argumen
  APP_SALAM=dari-env java -Dapp.salam=dari-jvm -cp "target/classes:$(cat cp.txt)" lab.idp.latihan.k1.K1
  ```
  Tiga percobaan lain: relaxed binding, berkas di luar jar, dan `@Value`.
  ```
  APP_PAYMENT_GATEWAY_BASE_URL=https://staging-api.payment.id jl lab.idp.latihan.k1.K1
  mkdir config && printf 'app:\n  salam: dari-config-luar\n' > config/application.yml
  jl lab.idp.latihan.k1.K1 | head -1; rm config/application.yml && rmdir config
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k1b/K1b.java <<'EOF'
  package lab.idp.latihan.k1b;

  import org.springframework.beans.factory.annotation.Value;
  import org.springframework.boot.Banner;
  import org.springframework.boot.WebApplicationType;
  import org.springframework.boot.builder.SpringApplicationBuilder;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.stereotype.Component;

  @Configuration
  public class K1b {

      @Component
      static class Pembaca {
          Pembaca(@Value("${app.payment-gateway.base-url:KOSONG}") String kebab,
                  @Value("${app.paymentGateway.baseUrl:KOSONG}") String camel,
                  @Value("${app.payment-gateway.base-ulr:KOSONG}") String salahKetik) {
              System.out.println("@Value kebab-case = " + kebab);
              System.out.println("@Value camelCase  = " + camel);
              System.out.println("@Value salah ketik = " + salahKetik);
          }
      }

      public static void main(String[] args) {
          new SpringApplicationBuilder(K1b.class, Pembaca.class)
              .web(WebApplicationType.NONE).bannerMode(Banner.Mode.OFF).logStartupInfo(false)
              .run(args).close();
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jl lab.idp.latihan.k1b.K1b
  APP_PAYMENT_GATEWAY_BASE_URL=https://staging-api.payment.id jl lab.idp.latihan.k1b.K1b
  ```
- **Hasil diharapkan:** Empat percobaan pertama (dipisah `---`):
  ```
  app.salam = dari-yaml   <- Config resource 'class path resource [application.yml]'
  app.payment-gateway.base-url = https://dev.payment.local   <- Config resource 'class path resource [application.yml]'
  ---
  app.salam = dari-env   <- systemEnvironment
  app.payment-gateway.base-url = https://dev.payment.local   <- Config resource 'class path resource [application.yml]'
  ---
  app.salam = dari-argumen   <- commandLineArgs
  app.payment-gateway.base-url = https://dev.payment.local   <- Config resource 'class path resource [application.yml]'
  ---
  app.salam = dari-jvm   <- systemProperties
  app.payment-gateway.base-url = https://dev.payment.local   <- Config resource 'class path resource [application.yml]'
  ```
  Relaxed binding, lalu berkas luar jar:
  ```
  app.salam = dari-yaml   <- Config resource 'class path resource [application.yml]'
  app.payment-gateway.base-url = https://staging-api.payment.id   <- systemEnvironment
  ```
  ```
  app.salam = dari-config-luar   <- Config resource 'file [config/application.yml]'
  ```
  `K1b` (dipisah `---`, percobaan kedua memakai variabel lingkungan):
  ```
  @Value kebab-case = https://dev.payment.local
  @Value camelCase  = KOSONG
  @Value salah ketik = KOSONG
  ---
  @Value kebab-case = https://staging-api.payment.id
  @Value camelCase  = KOSONG
  @Value salah ketik = KOSONG
  ```
  Kata `KOSONG` adalah default milik `@Value`. Perhatikan: kunci `base-ulr` yang salah
  ketik tidak menimbulkan error, ia diam-diam memakai default. Itu bahan Break-it 2.
- **Gerbang 2:** Kalau mentee mengira variabel lingkungan hanya "tambahan" untuk YAML:
  minta ia membaca kolom kanan (nama property source). Kalau `@Value` camelCase
  mengejutkan: tanya "bentuk kunci mana yang dicari `@Value`, dan apa akibatnya kalau salah?"
