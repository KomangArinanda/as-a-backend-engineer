# K2. MockMvc: request palsu, respons nyata [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **MockMvc** memanggil `DispatcherServlet` langsung dari dalam JVM tes, tanpa
  membuka port dan tanpa HTTP sungguhan. Kamu menyusun request (method, path, header,
  body), mengirimnya, lalu memeriksa respons: status, header, dan body JSON. Karena
  dispatcher-nya sungguhan, routing, konversi JSON, validasi, dan `@RestControllerAdvice`
  ikut berjalan.
- **Mekanisme:** `@Autowired MockMvc mvc` tersedia otomatis di `@WebMvcTest`. Pola
  dasarnya `mvc.perform(request).andExpect(...)`. Request dibangun dengan
  `get("/orders/101")`, `post("/orders").contentType(MediaType.APPLICATION_JSON).content("{...}")`,
  dan `.accept(...)`. Hasil diperiksa dengan `status()`, `header()`, `content()`, dan
  `jsonPath("$.status").value("BARU")`. `jsonPath` memakai notasi `$` untuk akar dan
  `[0]` untuk elemen array. Kalau tes gagal dan kamu bingung, tambah `.andDo(print())`:
  ia mencetak request, handler yang terpilih, exception yang terselesaikan, dan respons
  lengkap. Alternatif bergaya AssertJ, `MockMvcTester`, tersedia di versi referensi:
  `assertThat(mvc.get().uri("/orders/999")).hasStatus(404)`. Modul ini memakai `MockMvc`
  karena paling banyak ditemui di kode nyata, dan bentuk keduanya setara.
- **Analogi:** Menelepon nomor internal kantor dari meja operator: sambungannya sungguhan
  sampai ke ruangan tujuan, tetapi tidak lewat jaringan telepon umum. Analogi ini
  berhenti di sini: tidak ada soket, TLS, atau server HTTP, jadi bug di lapisan itu tidak
  terlihat.
- **Contoh konkret:** `mvc.perform(get("/orders/101")).andExpect(jsonPath("$.status").value("BARU"))`
  membuktikan bahwa path `/orders/{id}` terpasang ke method yang benar, `101` dikonversi
  ke `Long`, dan objek hasil diubah menjadi JSON dengan field `status`.
- **Salah kaprah umum:** (1) "MockMvc menguji server sungguhan." Tidak ada server dan
  tidak ada port. (2) "Cukup periksa status, body tidak perlu." Status 200 dengan body
  salah itu bug kontrak. (3) "Request body ditulis lewat `toString` objek." Tulis JSON
  eksplisit supaya tes menguji kontrak, bukan kebetulan serialisasi.
- **Fakta tambahan (ada di halaman):** body respons ditulis sesudah method controller
  selesai, mengikuti `Accept`. `.param(nama, nilai)` mengisi parameter query, dan
  `defaultValue` berlaku kalau parameternya tidak datang. MockMvc tidak memakai
  `server.servlet.context-path`: tulis path milik controller.
- **Pendalaman:** [S] `MockMvcTester`, `content().json(...)` (perbandingan JSON
  longgar), `RequestPostProcessor`. [B] `andReturn()` untuk membaca respons manual.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `POST /orders` dengan body sah dan `contentType` JSON, tetapi
  `accept(MediaType.APPLICATION_XML)`. Aplikasi tidak bisa menulis XML. Status apa yang
  kembali, dan menurutmu apakah `service.buat` sempat dipanggil? Bagaimana kamu
  membuktikannya, dan apa artinya untuk endpoint yang menulis data?
- **Pertanyaan varian:** Controller membaca `@RequestParam(name = "page", defaultValue = "1")`.
  Tes mengirim `.param("halaman", "2")` dan hanya menegaskan `status().isOk()`. Hasil
  tesnya apa, halaman berapa yang diminta ke aplikasi, dan assert apa yang akan menangkapnya?
- **Kriteria tuntas:** `406 Not Acceptable`. Service **sudah** dipanggil, karena penulisan
  respons terjadi sesudah method selesai. Bukti: `verify(service).buat(any())` lulus
  walau statusnya `406`. Artinya data bisa tersimpan padahal klien melihat gagal (dan
  mungkin mengulang). Bonus: `produces` pada mapping membuat request ditolak sebelum
  method. Varian: hijau, parameter tak dikenal diabaikan, yang dipakai halaman `1`.
  Tegaskan isi yang bergantung pada halaman, atau `verify` argumen yang diterima service.
- **Jawaban keliru yang lazim:** "`406` berarti controller tidak dipanggil." "Parameter
  salah nama pasti `400`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di keluaran `print()`, baris mana yang memberi tahu
  method controller mana yang terpilih? Berapa `Status` dan `Content type` responsnya?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/toko/K2Test.java <<'EOF'
  package lab.idp.toko;

  import static org.mockito.ArgumentMatchers.any;
  import static org.mockito.BDDMockito.given;
  import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
  import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
  import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
  import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
  import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
  import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

  import java.math.BigDecimal;
  import java.time.Instant;
  import java.util.List;
  import org.junit.jupiter.api.Test;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
  import org.springframework.http.MediaType;
  import org.springframework.test.context.bean.override.mockito.MockitoBean;
  import org.springframework.test.web.servlet.MockMvc;

  @WebMvcTest(OrderController.class)
  class K2Test {

      @Autowired
      MockMvc mvc;

      @MockitoBean
      OrderService service;

      private Order order() {
          return new Order(101L, 7L, StatusOrder.BARU, List.of(), new BigDecimal("50001.00"),
                  Instant.parse("2026-01-02T03:04:05Z"), "RAHASIA");
      }

      @Test
      void getMengembalikanJson() throws Exception {
          given(service.cari(101L)).willReturn(order());

          mvc.perform(get("/orders/101").accept(MediaType.APPLICATION_JSON))
                  .andDo(print())
                  .andExpect(status().isOk())
                  .andExpect(header().string("Content-Type", "application/json"))
                  .andExpect(jsonPath("$.status").value("BARU"));
      }

      @Test
      void postMengirimBodyJson() throws Exception {
          given(service.buat(any())).willReturn(order());

          mvc.perform(post("/orders")
                          .contentType(MediaType.APPLICATION_JSON)
                          .content("{\"customerId\":7,\"items\":[{\"sku\":\"A1\",\"jumlah\":2,\"harga\":25000.50}]}"))
                  .andExpect(status().isCreated())
                  .andExpect(header().string("Location", "/orders/101"));
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K2Test 2>&1 | grep -E "Request URI|Method =|Status =|Tests run:|BUILD"
  ```
- **Hasil diharapkan:** Baris `Request URI = /orders/101`, `Method = lab.idp.toko.OrderController#ambil(Long)`,
  `Status = 200`, lalu `Tests run: 2, Failures: 0` dan `BUILD SUCCESS`. Cetakan `print()`
  lengkap juga memuat `Body = {"id":101,...}` (kurang lebih, urutan field mengikuti DTO).
- **Gerbang 2:** Kalau mentee menulis `jsonPath("$.status", "BARU")`, compile gagal
  (`JsonPathResultMatchers cannot be converted to ResultMatcher`). Argumen kedua
  dipakai untuk memformat ekspresi, bukan membandingkan nilai. Yang benar
  `jsonPath("$.status").value("BARU")`.
