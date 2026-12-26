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
- **Pendalaman:** [S] `MockMvcTester`, `content().json(...)` (perbandingan JSON
  longgar), `RequestPostProcessor`. [B] `andReturn()` untuk membaca respons manual.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Request `POST /orders` tanpa `contentType(...)` dan dengan body JSON
  yang benar. Menurutmu status apa yang kembali, dan kenapa, padahal controller-nya
  benar? Lalu: kapan `andDo(print())` berguna, dan di bagian mana dari keluarannya kamu
  melihat exception yang ditelan error handler?
- **Pertanyaan varian:** Tes `jsonPath("$.total").value("50001.00")` (pakai string) gagal
  dengan `expected:<50001.00> but was:<50001.0>`, padahal JSON di jaringan berisi
  `50001.00`. Apa yang terjadi, dan bagaimana kamu membandingkan angkanya dengan benar?
- **Kriteria tuntas:** Tanpa `Content-Type`, `@RequestBody` tidak tahu cara membaca body
  dan jawabannya `415 Unsupported Media Type`. Controller tidak salah. `print()` berguna
  saat status tidak seperti dugaan. Bagian "Resolved Exception" menunjukkan tipe exception
  yang ditangani handler. Varian: `jsonPath` membaca JSON sebagai nilai, jadi angka
  menjadi angka (`50001.0`) dan tidak cocok dengan string. Bandingkan dengan angka:
  `.value(50001.00)`. Kalau kontrak mensyaratkan teks persis dua desimal, periksa teks
  mentah dengan `content().string(containsString("50001.00"))`.
- **Jawaban keliru yang lazim:** "400, karena body tidak valid." (Body valid, medianya
  yang tidak dikenali.) "Tambahkan `@Consumes` di controller."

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
