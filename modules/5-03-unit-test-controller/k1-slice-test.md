# K1. Slice test: yang dimuat dan yang tidak [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tes **slice** menyalakan Spring, tetapi hanya satu irisan aplikasi. Untuk
  controller, irisannya adalah **slice web**: `@WebMvcTest(OrderController.class)`. Konteks
  hanya memuat controller itu, `@RestControllerAdvice`, filter, converter JSON, dan
  validator. Bean `@Service`, `@Repository`, dan `@Component` biasa **tidak** dimuat.
  Hasilnya lebih cepat dan lebih fokus daripada `@SpringBootTest`, yang memuat semuanya.
- **Mekanisme:** Di versi referensi, anotasinya ada di paket baru:
  `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`. Paket lama
  (`org.springframework.boot.test.autoconfigure.web.servlet`) tidak ada lagi, dan
  tutorial lama gagal compile. Anotasi itu datang dari starter
  `spring-boot-starter-webmvc-test`, bukan dari starter test dasar. Karena `OrderService`
  tidak dimuat, controller yang membutuhkannya gagal dibuat kecuali kamu menyediakannya
  (K4). Slice memakai konfigurasi yang sama dengan `@SpringBootApplication`, jadi
  properti dan `application.properties` ikut terbaca. `PaymentClient` (yang menolak start
  tanpa `PAYMENT_URL`) tidak pernah dibuat di slice web.
- **Analogi:** Menguji lampu rem mobil dengan mobil yang dinaikkan di dongkrak, bukan
  dengan menjalankannya di tol. Analogi ini berhenti di sini: dongkrak tidak bisa gagal
  karena mesin lain, sedangkan konteks Spring bisa gagal karena satu bean yang salah.
- **Contoh konkret:** Aplikasi contoh punya `PaymentClient` yang butuh variabel lingkungan
  `PAYMENT_URL`. `@SpringBootTest` gagal start kalau variabel itu tidak ada. `@WebMvcTest`
  tidak peduli, karena `PaymentClient` bukan bagian dari slice web.
- **Salah kaprah umum:** (1) "`@SpringBootTest` selalu lebih benar karena lebih nyata."
  Lebih nyata, ya. Tetapi lebih lambat dan gagal karena sebab yang tidak ada hubungannya
  dengan kontrak HTTP. (2) "`@WebMvcTest` memuat seluruh aplikasi tanpa server." Tidak:
  hanya irisan web. (3) "Pakai `@MockBean`, itu yang ada di tutorial." Di versi
  referensi namanya `@MockitoBean` (K4).
- **Fakta tambahan (ada di halaman):** slice web juga memuat `Filter` dan `WebMvcConfigurer`
  walau ditandai `@Component`. `@Import(X.class)` menaruh class asli ke konteks, cocok untuk
  class kecil tanpa data. `@MockitoBean` menaruh tiruan.
- **Pendalaman:** [S] `@WebMvcTest` tanpa argumen memuat semua controller. [B] slice
  lain (`@DataJpaTest` di 5-04, `@JsonTest` sekilas di K5).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Ada dua class `@Component`: `SetelanCors implements WebMvcConfigurer`, dan
  `AuditPesanan` yang dipanggil controller setiap `POST` berhasil. Di
  `@WebMvcTest(OrderController.class)`, mana yang ikut dimuat? Apa yang kamu lakukan supaya
  tes `POST` bisa jalan, dan apa yang bisa serta tidak bisa dibuktikan tentang audit?
- **Pertanyaan varian:** Tes order ditulis dengan `@WebMvcTest` tanpa argumen dan hanya
  me-mock `OrderService`. Rekan menambah `LaporanController` yang butuh `LaporanService`.
  Apa yang terjadi pada tes order, dan perbaikan mana yang kamu pilih?
- **Kriteria tuntas:** `SetelanCors` dimuat karena jenisnya konfigurasi web. `AuditPesanan`
  tidak, sehingga konteks gagal sampai tes menyediakannya (`@MockitoBean`, karena audit
  biasanya menulis ke luar). `verify` bisa membuktikan controller memanggilnya dengan
  argumen yang benar. Ia tidak membuktikan audit benar-benar tersimpan. Varian: semua
  controller ikut dimuat, `LaporanService` tidak ada, konteks gagal dan semua tes order
  merah. Pilih menyebut `OrderController.class` di anotasi. Me-mock `LaporanService` juga
  jalan, tetapi tes order jadi bergantung pada urusan laporan.
- **Jawaban keliru yang lazim:** "`@Component` tidak pernah dimuat slice." "Ganti ke
  `@SpringBootTest`." "Mock lulus `verify`, berarti audit tersimpan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apakah `PaymentClient` ada di konteks slice web?
  Test kedua tidak punya `@MockitoBean`. Apa yang terjadi, dan di baris pesan mana kamu
  melihat sebabnya?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/toko/K1Test.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;

  import org.junit.jupiter.api.Test;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
  import org.springframework.context.ApplicationContext;
  import org.springframework.test.context.bean.override.mockito.MockitoBean;

  @WebMvcTest(OrderController.class)
  class K1Test {

      @Autowired
      ApplicationContext ctx;

      @MockitoBean
      OrderService service;

      @Test
      void yangDimuatDanTidak() {
          assertThat(ctx.getBeanNamesForType(OrderController.class)).isNotEmpty();
          assertThat(ctx.getBeanNamesForType(GlobalExceptionHandler.class)).isNotEmpty();
          assertThat(ctx.getBeanNamesForType(PaymentClient.class)).isEmpty();
          System.out.println("JUMLAH BEAN = " + ctx.getBeanDefinitionCount());
      }
  }
  EOF
  cat > src/test/java/lab/idp/toko/K1TanpaMockTest.java <<'EOF'
  package lab.idp.toko;

  import org.junit.jupiter.api.Test;
  import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
  import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

  @WebMvcTest(OrderController.class)
  @EnabledIfSystemProperty(named = "gagal", matches = "ya")
  class K1TanpaMockTest {

      @Test
      void kontrollerButuhService() {
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K1Test 2>&1 | grep -E "JUMLAH|Tests run:|BUILD"
  ./mvnw test -Dtest=K1TanpaMockTest -Dgagal=ya 2>&1 | grep -E "Tests run:|No qualifying" | cut -c1-220
  ```
- **Hasil diharapkan:** Perintah pertama: `JUMLAH BEAN = ` sekitar seratus lebih (kurang
  lebih; angkamu bisa berbeda), `Tests run: 1, Failures: 0`, `BUILD SUCCESS`. Perintah
  kedua: `Tests run: 1, Failures: 0, Errors: 1` dan pesan `No qualifying bean of type
  'lab.idp.toko.OrderService' available`. Test gagal karena konteks tidak bisa dibuat,
  bukan karena assert.
- **Gerbang 2:** Kalau mentee ingin "memperbaiki" dengan mengganti ke `@SpringBootTest`,
  tanya: pertanyaan apa yang sedang kamu jawab dengan tes ini? Arahkan ke
  `@MockitoBean` (K4).
