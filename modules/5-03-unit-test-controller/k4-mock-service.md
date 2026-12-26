# K4. Mock service dengan MockitoBean: uji pemetaan, bukan bisnis [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di slice web, service diganti **mock** lewat `@MockitoBean`. Mock ini
  menggantikan bean `OrderService` di konteks Spring. Tes controller tidak menguji
  apakah total dihitung benar. Ia menyuruh mock **mengembalikan** sesuatu atau
  **melempar** exception domain, lalu memastikan controller dan error handler
  menerjemahkannya ke HTTP dengan benar.
- **Mekanisme:** `@MockitoBean OrderService service;` ada di paket
  `org.springframework.test.context.bean.override.mockito`. Ini pengganti `@MockBean` yang
  sudah hilang di versi referensi. Atur perilakunya dengan gaya BDD: `given(service.cari(101L)).willReturn(order)`
  atau `.willThrow(new OrderTidakDitemukanException(999L))`. Setelah request,
  `verify(service).bayar(101L)` memastikan controller meneruskan argumen yang benar.
  `ArgumentCaptor<BuatOrderRequest>` menangkap objek yang diterima service, sehingga kamu
  bisa membuktikan JSON diurai menjadi objek dengan isi yang benar. Dua jebakan: mock
  yang **tidak di-stub** mengembalikan `null` (controller lalu melempar
  `NullPointerException` dan error handler mengubahnya menjadi `500`), dan stub dengan
  argumen berbeda (`cari(1L)` padahal request `cari(2L)`) juga tidak cocok dan
  mengembalikan `null`. Keduanya tampil sebagai `500`, bukan sebagai kesalahan stub.
- **Analogi:** Aktor pengganti di latihan menghafal adegan: ia hanya membacakan baris
  yang sudah ditulis, supaya kamu bisa menilai apakah panggung dan lampu bekerja. Analogi
  ini berhenti di sini: aktor pengganti tidak ikut berpikir, sedangkan mock tidak akan
  pernah menemukan bug logika service.
- **Contoh konkret:** Tes "`409` untuk order yang sudah dibayar" tidak membuat order
  dan membayarnya dua kali. Ia cukup: `given(service.bayar(101L)).willThrow(new
  StatusTidakValidException(...))`, lalu `post("/orders/101/bayar")`, lalu
  `status().isConflict()`. Aturan "tidak boleh bayar dua kali" diuji di unit test
  service (5-02), bukan di sini.
- **Salah kaprah umum:** (1) "Mock service harus meniru logika aslinya." Tidak: mock
  hanya mengembalikan data tetap untuk satu skenario. Kalau mock mulai punya
  `if`, kamu menguji mock. (2) "`500` di tes berarti aplikasi rusak." Bisa juga stub
  yang tidak cocok. Cetak dengan `print()` dan baca "Resolved Exception". (3) "`verify`
  di semua tes." Pakai `verify` bila efek ke service adalah bagian dari kontrak (mis.
  request tidak sah tidak boleh menyentuh service).
- **Fakta tambahan (ada di halaman):** stub cocok kalau argumennya sama menurut `equals`
  atau lewat matcher. Tanpa stub yang cocok, mock memberi nilai kosong sesuai tipe
  (`null`, `0`, `false`, koleksi kosong) tanpa peringatan. `any()` pada dua argumen setipe
  menyembunyikan urutan yang tertukar.
- **Pendalaman:** [S] `@MockitoSpyBean`, `reset` otomatis antar tes. [B] `@TestConfiguration`
  dengan service palsu tulisan sendiri.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Ada endpoint baru `DELETE /orders/{id}` yang menjawab `204` setelah
  memanggil `service.batal(id)`, method `void`. Kamu menulis tes tanpa stub apa pun dan
  hanya menegaskan `204`. Hijau atau merah? Kalau seorang rekan menghapus baris pemanggilan
  service di controller, apa hasil tesnya, dan apa yang kamu tambahkan?
- **Pertanyaan varian:** Tes `POST /orders` memakai
  `given(service.buat(new BuatOrderRequest(7L, List.of(new ItemRequest("A1", 2, new BigDecimal("25000.5"))))))`,
  sedangkan body JSON berisi `"harga":25000.50`. Status apa yang muncul, kenapa, dan
  bagaimana kamu memperbaiki tesnya tanpa kehilangan pemeriksaan harga?
- **Kriteria tuntas:** Hijau: method `void` pada mock tidak melakukan apa-apa dan status
  datang dari controller. Tetap hijau walau pemanggilan dihapus. Tambahkan
  `verify(service).batal(101L)`. Varian: `500`. `BigDecimal.equals` membedakan `25000.5`
  dan `25000.50` (skala), jadi stub tidak cocok, mock memberi `null`, lalu NPE saat
  dipetakan ke DTO. Perbaikan: stub dengan `any()`, lalu tangkap argumen dan bandingkan
  dengan `isEqualByComparingTo("25000.50")`.
- **Jawaban keliru yang lazim:** "Merah, karena belum di-stub." "Angkanya sama, jadi pasti
  cocok." "`any()` saja, tidak perlu diperiksa."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua tes sengaja gagal (`-Dgagal=ya`), keduanya
  dengan status `500`. Dari keluaran `print()`, bagaimana kamu membedakan "lupa stub" dari
  "argumen tidak cocok"?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/toko/K4Test.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.mockito.ArgumentMatchers.any;
  import static org.mockito.BDDMockito.given;
  import static org.mockito.Mockito.verify;
  import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
  import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
  import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

  import java.math.BigDecimal;
  import java.time.Instant;
  import java.util.List;
  import org.junit.jupiter.api.Test;
  import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
  import org.mockito.ArgumentCaptor;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
  import org.springframework.http.MediaType;
  import org.springframework.test.context.bean.override.mockito.MockitoBean;
  import org.springframework.test.web.servlet.MockMvc;

  @WebMvcTest(OrderController.class)
  class K4Test {

      @Autowired
      MockMvc mvc;

      @MockitoBean
      OrderService service;

      private Order order() {
          return new Order(101L, 7L, StatusOrder.BARU, List.of(), new BigDecimal("50001.00"),
                  Instant.parse("2026-01-02T03:04:05Z"), "RAHASIA");
      }

      @Test
      void jsonSampaiKeServiceDenganIsiBenar() throws Exception {
          given(service.buat(any())).willReturn(order());

          mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                  .content("{\"customerId\":7,\"items\":[{\"sku\":\"A1\",\"jumlah\":2,\"harga\":25000.50}]}"));

          ArgumentCaptor<BuatOrderRequest> tangkap = ArgumentCaptor.forClass(BuatOrderRequest.class);
          verify(service).buat(tangkap.capture());
          assertThat(tangkap.getValue().customerId()).isEqualTo(7L);
          assertThat(tangkap.getValue().items()).hasSize(1);
          assertThat(tangkap.getValue().items().get(0).harga()).isEqualByComparingTo("25000.50");
      }

      @Test
      void konflik_409_dipetakanDariExceptionDomain() throws Exception {
          given(service.bayar(101L)).willThrow(new StatusTidakValidException(StatusOrder.DIBAYAR, StatusOrder.DIBAYAR));

          mvc.perform(post("/orders/101/bayar")).andExpect(status().isConflict());
      }

      @Test
      @EnabledIfSystemProperty(named = "gagal", matches = "ya")
      void sengajaGagal_lupaStub() throws Exception {
          mvc.perform(get("/orders/101")).andExpect(status().isOk());
      }

      @Test
      @EnabledIfSystemProperty(named = "gagal", matches = "ya")
      void sengajaGagal_argumenTidakCocok() throws Exception {
          given(service.cari(1L)).willReturn(order());

          mvc.perform(get("/orders/2")).andExpect(status().isOk());
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K4Test 2>&1 | grep -E "Tests run:|BUILD"
  ./mvnw test -Dtest=K4Test -Dgagal=ya 2>&1 | grep -E "^java.lang.AssertionError|Type = java.lang"
  ```
- **Hasil diharapkan:** Perintah pertama: `Tests run: 4 ... Skipped: 2` dan `BUILD SUCCESS`.
  Perintah kedua: dua kali `Status expected:<200> but was:<500>` dan dua kali
  `Type = java.lang.NullPointerException` (dari "Resolved Exception"). Log `ERROR ...
  kesalahan tak terduga` dengan stack trace juga muncul: itu catatan `GlobalExceptionHandler`
  untuk `500`, wajar. Dua kegagalan terlihat sama. Bedanya hanya pada stub yang kamu tulis.
- **Gerbang 2:** Kalau mentee ingin "memperbaiki" lewat `any()` di semua stub, tanya
  apakah tes masih membuktikan bahwa `GET /orders/2` memanggil service dengan id `2`.
  Gunakan `verify(service).cari(2L)` bila itu bagian dari kontrak.
