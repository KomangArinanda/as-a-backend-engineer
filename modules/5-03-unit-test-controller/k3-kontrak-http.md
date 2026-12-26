# K3. Menguji kontrak HTTP: status, error seragam, tanpa bocor [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Kontrak HTTP** adalah janji ke klien: untuk request tertentu, status
  code, header, dan bentuk JSON-nya begini. Tes controller mengunci janji itu per kasus.
  Satu kasus, satu tes: sukses `201` dengan `Location`, validasi gagal `400` dengan
  daftar field, tidak ditemukan `404`, konflik status `409`, dan kesalahan tak terduga `500`.
  Bentuk error harus seragam (`ProblemDetail`, lihat 4-07) dan **tidak boleh** memuat
  pesan internal.
- **Mekanisme:** Aplikasi contoh memetakan exception ke status di
  `GlobalExceptionHandler`: `OrderTidakDitemukanException` ke `404`,
  `StatusTidakValidException` ke `409`, validasi ke `400` dengan properti `errors`
  (daftar `field` dan `message`), dan `Exception` lain ke `500` dengan pesan umum. Tes
  memeriksa tiga hal per kasus: status, `Content-Type` (`application/problem+json` untuk
  error), dan isi (`title`, `status`, `errors`). Untuk `400`, periksa **field mana yang
  salah**, bukan hanya statusnya. Pesan validasi dari library mengikuti bahasa
  default dan bisa berubah, jadi tegaskan nama field dan jumlah error, bukan kalimatnya.
  Untuk `500`, picu exception yang pesannya rahasia, lalu pastikan body **tidak**
  memuat rahasia itu (`content().string(not(containsString(...)))`). Pada request tak
  sah, `verifyNoInteractions(service)` membuktikan validasi menolak sebelum service
  disentuh.
- **Analogi:** Petugas pos mencocokkan setiap paket dengan daftar jenis paket dan tarif
  yang dijanjikan: jenis A, resi harus berbentuk X. Analogi ini berhenti di sini: petugas
  tidak peduli isi paket, tes kontrak juga tidak peduli rumus di dalam service.
- **Contoh konkret:** Body `{"customerId":7,"items":[{"sku":"A1","jumlah":0,"harga":10}]}`
  harus `400` dengan tepat satu error pada `items[0].jumlah`. Kalau suatu hari validasi
  `@Min(1)` terhapus, test ini merah. Service yang di-mock tidak akan memberi tahu apa
  pun.
- **Salah kaprah umum:** (1) "Cukup tes jalur sukses." Jalur error adalah bagian besar
  dari kontrak dan paling sering rusak. (2) "Periksa status `400` saja." Klien butuh tahu
  field mana yang salah. (3) "Pesan exception asli boleh diteruskan ke klien, lebih
  informatif." Itu membocorkan detail internal (nama tabel, jalur file, kredensial).
- **Fakta tambahan (ada di halaman):** `ProblemDetail` punya `type` (URI pengenal jenis
  masalah) dan `instance`. Advice yang tidak mewarisi `ResponseEntityExceptionHandler` dan
  tidak menangani validasi menghasilkan `400` berbody kosong di MockMvc. `$.errors[*].field`
  menunjuk semua nama field.
- **Pendalaman:** [S] `400` untuk body rusak dan path variable bukan angka, `415` untuk
  media type salah. [B] kontrak berbasis skema (OpenAPI).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Klien mengirim `POST /orders` dengan `"customerId":"tujuh"`. Field itu di
  server bertipe angka, dan advice aplikasi mewarisi `ResponseEntityExceptionHandler`. Status
  apa yang kamu harapkan, apakah body-nya memuat daftar `errors`, apakah service tersentuh,
  dan assert apa yang kamu tulis?
- **Pertanyaan varian:** Handler validasi tidak lagi mengurutkan `errors`. Tes yang
  menegaskan `$.errors[0].field` dan `$.errors[1].field` kadang hijau, kadang merah. Kenapa,
  dan bagaimana assert yang tetap ketat tetapi tidak bergantung urutan?
- **Kriteria tuntas:** `400` dengan `application/problem+json`, **tanpa** `errors`: body gagal
  diubah menjadi objek, jadi validasi tidak pernah jalan. Service tidak tersentuh. Assert:
  `status().isBadRequest()`, jenis konten, `jsonPath("$.errors").doesNotExist()`, dan
  `verifyNoInteractions(service)`.
  Varian: urutan pelanggaran dari validator tidak dijamin. Tegaskan jumlahnya
  (`$.errors.length()`) dan himpunan namanya
  (`jsonPath("$.errors[*].field").value(containsInAnyOrder(...))`).
- **Jawaban keliru yang lazim:** "`400`, berarti pasti ada `errors` per field." "Tes yang
  kadang merah cukup dijalankan ulang." "Cukup periksa jumlahnya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua tes di bawah sengaja gagal bila `-Dgagal=ya`.
  Di pesan gagal, bagian mana yang langsung memberi tahu kamu apa yang salah?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/toko/K3Test.java <<'EOF'
  package lab.idp.toko;

  import static org.mockito.ArgumentMatchers.any;
  import static org.mockito.BDDMockito.given;
  import static org.mockito.Mockito.verifyNoInteractions;
  import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
  import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
  import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
  import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
  import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

  import java.math.BigDecimal;
  import java.time.Instant;
  import java.util.List;
  import org.junit.jupiter.api.Test;
  import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
  import org.springframework.http.MediaType;
  import org.springframework.test.context.bean.override.mockito.MockitoBean;
  import org.springframework.test.web.servlet.MockMvc;

  @WebMvcTest(OrderController.class)
  class K3Test {

      @Autowired
      MockMvc mvc;

      @MockitoBean
      OrderService service;

      @Test
      void buatSah_201_denganLocation() throws Exception {
          given(service.buat(any())).willReturn(new Order(101L, 7L, StatusOrder.BARU, List.of(),
                  new BigDecimal("50001.00"), Instant.parse("2026-01-02T03:04:05Z"), "RAHASIA"));

          mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                          .content("{\"customerId\":7,\"items\":[{\"sku\":\"A1\",\"jumlah\":2,\"harga\":25000.50}]}"))
                  .andExpect(status().isCreated())
                  .andExpect(header().string("Location", "/orders/101"));
      }

      @Test
      void buatTakSah_400_menyebutFieldYangSalah() throws Exception {
          mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                          .content("{\"customerId\":7,\"items\":[{\"sku\":\"A1\",\"jumlah\":0,\"harga\":10}]}"))
                  .andExpect(status().isBadRequest())
                  .andExpect(jsonPath("$.title").value("Validasi gagal"))
                  .andExpect(jsonPath("$.errors.length()").value(1))
                  .andExpect(jsonPath("$.errors[0].field").value("items[0].jumlah"));

          verifyNoInteractions(service);
      }

      @Test
      void ambilTidakAda_404_problemDetail() throws Exception {
          given(service.cari(999L)).willThrow(new OrderTidakDitemukanException(999L));

          mvc.perform(get("/orders/999"))
                  .andExpect(status().isNotFound())
                  .andExpect(jsonPath("$.title").value("Order tidak ditemukan"));
      }

      @Test
      @EnabledIfSystemProperty(named = "gagal", matches = "ya")
      void sengajaGagal_salahMenebakStatus() throws Exception {
          mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                          .content("{\"customerId\":7,\"items\":[{\"sku\":\"A1\",\"jumlah\":0,\"harga\":10}]}"))
                  .andExpect(status().isOk());
      }

      @Test
      @EnabledIfSystemProperty(named = "gagal", matches = "ya")
      void sengajaGagal_salahNamaField() throws Exception {
          given(service.cari(999L)).willThrow(new OrderTidakDitemukanException(999L));

          mvc.perform(get("/orders/999"))
                  .andExpect(jsonPath("$.judul").value("Order tidak ditemukan"));
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K3Test 2>&1 | grep -E "Tests run:|BUILD"
  ./mvnw test -Dtest=K3Test -Dgagal=ya 2>&1 | grep -E "^java.lang.AssertionError"
  ```
- **Hasil diharapkan:** Perintah pertama: `Tests run: 5 ... Skipped: 2` dan `BUILD SUCCESS`.
  Perintah kedua memuat dua baris: `Status expected:<200> but was:<400>` dan `No value at
  JSON path "$.judul"`. Urutannya bisa berbeda. Log `ERROR` lain pada keluaran penuh
  tidak berarti tesmu gagal (lihat K4 untuk `500`).
- **Gerbang 2:** Kalau mentee heran kenapa pesan gagal tidak menyebut isi body, minta ia
  menambah `.andDo(print())` sebelum `andExpect`. Body error ikut tercetak.
