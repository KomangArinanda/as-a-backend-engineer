# K3. ConfigurationProperties bertipe, tervalidasi, dan fail-fast [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `@ConfigurationProperties("app.payment-gateway")` pada sebuah `record` mengikat
  semua kunci berawalan itu ke field bertipe. Dengan `@Validated` dan constraint Bean
  Validation (`@NotBlank`, `@Min`, `@URL`), konfigurasi diperiksa **saat start**. Kalau
  salah, aplikasi menolak start dengan laporan yang menyebut nama properti, nilainya,
  asalnya (`Origin`), dan alasannya. Itu **fail-fast**: salah konfigurasi ketahuan di
  rilis, bukan setelah transaksi pertama gagal. Record membuat objek **immutable**:
  tidak ada setter, nilainya tidak bisa diubah sesudah terikat.
- **Mekanisme:** Tiga syarat supaya jalan. (1) **Pendaftaran:** kelasnya harus dibuat
  menjadi bean properti, lewat `@ConfigurationPropertiesScan` pada kelas aplikasi
  (memindai package ke bawah) atau `@EnableConfigurationProperties(Kelas.class)`. Tanpa
  salah satunya, kelas itu bukan bean, dan yang meminjamnya gagal dengan pesan "required
  a bean of type ... that could not be found" (4-01 K5). (2) **Validasi:** `@Validated`
  pada kelas **dan** starter validation di classpath. Tanpa starter, `@Validated`
  tidak melakukan apa pun, tanpa peringatan. (3) **Constraint yang tepat:** `@URL`
  (Hibernate Validator) menerima `ftp://x.id` karena hanya memeriksa bahwa teksnya URL.
  Tambahkan `@Pattern(regexp = "https?://.+")` kalau hanya http dan https yang sah.
  Field `int` yang tidak diisi menjadi `0`, jadi `@Min(1000)` menolaknya juga.
  **Koreksi tutorial lama:** slide menulis `@Configuration` bersama `@ConfigurationProperties`
  pada kelas dengan setter. Itu jalan (kami jalankan), tetapi tidak lazim:
  `@Configuration` berarti "kelas ini mendefinisikan bean lewat `@Bean`", Spring
  membungkus kelasnya dengan proxy CGLIB tanpa perlu, dan pada `record` ia gagal
  dengan `Cannot subclass final class`. Pakai `@ConfigurationProperties` saja,
  daftarkan lewat scan.
  **Placeholder:** `${NAMA}` tanpa nilai bawaan yang variabelnya tidak ada **tidak**
  menggagalkan binding. Field berisi teks `${NAMA}` dan lolos `@NotBlank`. `${NAMA:}` memberi
  teks kosong yang bisa ditolak.
- **Analogi:** Petugas bea cukai di bandara. Barang (nilai konfigurasi) diperiksa di
  pintu masuk, sebelum penumpang (request) boleh lewat. Analogi ini berhenti di satu
  titik: petugasnya hanya memeriksa aturan yang kamu tuliskan. Aturan yang tidak ada
  berarti barang apa pun lolos.
- **Contoh konkret:** `PaymentGatewayProperties(baseUrl, apiKey, timeoutMs)` di lab.
  `--app.payment-gateway.timeout-ms=500` membuat laporan menyebut `timeoutMs`, nilai
  `500`, `Origin` argumen baris perintah, dan alasan `must be greater than or equal to 1000`.
- **Salah kaprah umum:** (1) "`@Validated` selalu memeriksa." Tanpa starter validation ia
  diam. (2) "Kelas dengan `@ConfigurationProperties` otomatis jadi bean." Tidak, ia harus
  didaftarkan. (3) "Default di kode membuat aplikasi lebih tangguh." Untuk nilai
  spesifik-lingkungan, default menyembunyikan konfigurasi yang hilang (Break-it 2).
- **Pendalaman:** [S] Objek bersarang butuh `@Valid` pada field-nya: tanpa itu constraint di
  dalamnya tidak dijalankan. `@DefaultValue` pada parameter record memberi default yang
  memang aman (TODO(verify): belum dijalankan di modul ini). [B] Binding ke `List` dan `Map`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `record EksporProperties(@NotBlank String tujuan, @NotNull int batas)` sudah `@Validated`,
  terdaftar, dan starter validation ada. YAML berisi `tujuan: sftp://${EKSPOR_HOST:}/masuk`, tanpa kunci
  `batas`, dan variabelnya belum disetel. Aplikasi start atau tidak? Apa isi kedua field, dan
  apa yang kamu ubah supaya salah setel ketahuan saat start?
- **Pertanyaan varian:** Kelas properti dipindah ke package di luar package kelas aplikasi, yang memakai
  `@ConfigurationPropertiesScan` tanpa argumen. Sebuah service memintanya lewat constructor.
  Apa yang terjadi, dan sebutkan dua perbaikan.
- **Kriteria tuntas:** Start berhasil. `tujuan` berisi `sftp:///masuk` (bawaan kosong menempel di teks lain,
  jadi tidak blank), `batas` 0 (`int` tidak pernah `null`). Perbaikan: host jadi field sendiri
  ber-`@NotBlank` (atau `@Pattern` yang mewajibkan host) dan `@Min(1)` pada `batas`.
  Varian: kelas tidak terpindai, start gagal dengan "required a bean of type ... could not be
  found". Perbaikan: `@EnableConfigurationProperties(Kelas.class)`, `basePackages` pada scan, atau pindahkan kelasnya.
- **Jawaban keliru yang lazim:** "`${...:}` selalu membuat field kosong." "`@NotNull` menolak angka yang tidak diisi."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk skenario `daftar` dengan nilai benar, kosong,
  dan `bukan-url`: apa kode keluarnya, dan apa isi laporan? Skenario `lupa` (tanpa
  pendaftaran): pesan apa? Apakah `bukan-url` ditolak kalau starter validation tidak ada?
- **Perintah:**
  ```
  mkdir -p src/main/java/lab/idp/latihan/k3
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k3/K3.java <<'EOF'
  package lab.idp.latihan.k3;

  import jakarta.validation.constraints.Min;
  import jakarta.validation.constraints.NotBlank;
  import org.hibernate.validator.constraints.URL;
  import org.springframework.boot.Banner;
  import org.springframework.boot.WebApplicationType;
  import org.springframework.boot.builder.SpringApplicationBuilder;
  import org.springframework.boot.context.properties.ConfigurationProperties;
  import org.springframework.boot.context.properties.EnableConfigurationProperties;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.context.annotation.Import;
  import org.springframework.validation.annotation.Validated;

  public class K3 {

      public static void main(String[] args) {
          Class<?> konfig = switch (args[0]) {
              case "daftar" -> Daftar.class;
              case "lupa" -> Lupa.class;
              case "keliru" -> Keliru.class;
              case "gaya-slide" -> GayaSlide.class;
              default -> throw new IllegalArgumentException("pilih: daftar | lupa | keliru | gaya-slide");
          };
          new SpringApplicationBuilder(konfig)
              .web(WebApplicationType.NONE)
              .bannerMode(Banner.Mode.OFF)
              .logStartupInfo(false)
              .run(args)
              .close();
          System.out.println("START BERHASIL");
      }
  }

  @ConfigurationProperties("latihan.k3")
  @Validated
  record Kontrak(@NotBlank @URL String url, @Min(1000) int timeoutMs) { }

  @Configuration
  @EnableConfigurationProperties(Kontrak.class)
  class Daftar {
      @Bean String pemakai(Kontrak k) {
          System.out.println("TERIKAT: " + k);
          return "ok";
      }
  }

  @Configuration
  class Lupa {
      @Bean String pemakai(Kontrak k) { return "ok"; }
  }

  @Configuration
  @ConfigurationProperties("latihan.keliru")
  record KontrakKeliru(String url) { }

  @Configuration
  @Import(KontrakKeliru.class)
  class Keliru { }

  @Configuration
  @ConfigurationProperties("latihan.slide")
  @Validated
  class KontrakSlide {
      @NotBlank private String url;
      public String getUrl() { return url; }
      public void setUrl(String url) { this.url = url; }
  }

  @Configuration
  @Import(KontrakSlide.class)
  @EnableConfigurationProperties
  class GayaSlide {
      @Bean String pemakai(KontrakSlide k) {
          System.out.println("TERIKAT: " + k.getUrl() + " kelas=" + k.getClass().getSimpleName());
          return "ok";
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jl lab.idp.latihan.k3.K3 daftar --latihan.k3.url=https://api.contoh.id --latihan.k3.timeout-ms=5000
  jl lab.idp.latihan.k3.K3 daftar > k3.log 2>&1; echo "kode keluar: $?"
  sed -n '/^Description:/,/^Action:/p' k3.log
  jl lab.idp.latihan.k3.K3 daftar --latihan.k3.url=bukan-url --latihan.k3.timeout-ms=5000 2>&1 | sed -n '/^Description:/,/^Action:/p'
  jl lab.idp.latihan.k3.K3 lupa 2>&1 | sed -n '/^Description:/,/^Action:/p'
  jl lab.idp.latihan.k3.K3 keliru --latihan.keliru.url=https://a.id 2>&1 | grep -m1 'Cannot subclass final'
  jl lab.idp.latihan.k3.K3 gaya-slide --latihan.slide.url=https://a.id 2>&1 | grep -E 'TERIKAT|START'
  jl lab.idp.latihan.k3.K3 daftar --latihan.k3.url=ftp://x.id --latihan.k3.timeout-ms=5000 2>&1 | grep -E 'TERIKAT|START'
  CP2=$(tr ':' '\n' < cp.txt | grep -vE 'hibernate-validator|jakarta.validation' | paste -sd: -)
  java -cp "target/classes:$CP2" lab.idp.latihan.k3.K3 daftar --latihan.k3.url=bukan-url --latihan.k3.timeout-ms=10 2>&1 | grep -E 'TERIKAT|START|FAILED'
  ```
- **Hasil diharapkan:** Nilai benar: `TERIKAT: Kontrak[url=https://api.contoh.id, timeoutMs=5000]`
  lalu `START BERHASIL`. Nilai kosong (urutan dua pelanggaran bisa berbeda):
  ```
  kode keluar: 1
  Description:

  Binding to target lab.idp.latihan.k3.Kontrak failed:

      Property: latihan.k3.url
      Value: "null"
      Reason: must not be blank

      Property: latihan.k3.timeoutMs
      Value: "0"
      Reason: must be greater than or equal to 1000


  Action:
  ```
  `bukan-url` memuat `Origin: "latihan.k3.url" from property source "commandLineArgs"` dan
  `Reason: must be a valid URL`. Skenario `lupa`:
  ```
  Description:

  Parameter 0 of method pemakai in lab.idp.latihan.k3.Lupa required a bean of type 'lab.idp.latihan.k3.Kontrak' that could not be found.


  Action:
  ```
  `keliru` mencetak `...Cannot subclass final class lab.idp.latihan.k3.KontrakKeliru`.
  `gaya-slide` jalan, tetapi kelasnya `KontrakSlide$$SpringCGLIB$$0` (diproxy), lalu
  `START BERHASIL`. `ftp://x.id` **lolos** (`START BERHASIL`). Terakhir, tanpa library
  validasi: `TERIKAT: Kontrak[url=bukan-url, timeoutMs=10]` dan `START BERHASIL`. Nilai
  salah lolos tanpa peringatan.
- **Gerbang 2:** Kalau mentee heran `ftp` lolos: tanya "apa yang sebenarnya diperiksa `@URL`?"
  Kalau ia tidak percaya `bukan-url` lolos tanpa library: minta ia membaca baris terakhir
  dan menjawab "siapa yang menjalankan constraint itu?"
