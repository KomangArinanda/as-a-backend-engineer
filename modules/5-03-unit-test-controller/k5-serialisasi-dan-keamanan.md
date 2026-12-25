# K5. Serialisasi dan keamanan respons [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Yang dikirim ke klien adalah JSON dari DTO respons, bukan objek domain.
  Tes controller membuktikan dua hal: field yang **tidak boleh** keluar memang tidak
  keluar, dan field yang keluar punya format yang dijanjikan (uang sebagai angka dua
  desimal, tanggal sebagai teks ISO-8601).
- **Mekanisme:** `Order` punya `catatanInternal`. `OrderResponse` tidak. Tes memeriksa
  `jsonPath("$.catatanInternal").doesNotExist()` dan, lebih kuat, bahwa **teks rahasia
  tidak muncul di mana pun** di body (`content().string(not(containsString("RAHASIA")))`).
  Pemeriksaan kedua menangkap kebocoran lewat field lain. Uang: `jsonPath("$.total").value(50001.00)`.
  Tanggal: `$.dibuat` bernilai `"2026-01-02T03:04:05Z"` karena aplikasi tidak menulis tanggal
  sebagai angka. Untuk memeriksa bentuk JSON sebuah DTO **tanpa** controller, ada slice
  `@JsonTest` (paket `org.springframework.boot.test.autoconfigure.json`): ia hanya memuat
  Jackson, dan `JacksonTester<OrderResponse>` menulis objek ke JSON untuk diperiksa.
  Di versi referensi, anotasi ini tidak pindah paket seperti `@WebMvcTest`.
- **Analogi:** Pemeriksaan bagasi sebelum naik pesawat: yang dilarang tidak boleh lolos,
  dan yang lolos harus sesuai label. Analogi ini berhenti di sini: bagasi diperiksa sekali,
  sedangkan DTO bisa berubah di setiap commit.
- **Contoh konkret:** Seorang developer mengganti `OrderResponse` menjadi mengembalikan
  `Order` langsung supaya "lebih singkat". `catatanInternal` ikut keluar, dan tidak ada
  tes service yang gagal. Tes `doesNotExist()` di slice web merah.
- **Salah kaprah umum:** (1) "`@JsonIgnore` di domain cukup." Satu lupa dan bocor, dan
  tidak ada yang memeriksa. (2) "Format tanggal ikut default, tidak perlu diuji." Default
  bisa berubah antar versi library, dan klien bergantung padanya. (3) "`@JsonTest`
  menggantikan tes controller." Ia hanya melihat serialisasi, bukan routing dan status.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tulis dua assert yang membuktikan `catatanInternal` tidak bocor, dan
  jelaskan kenapa assert kedua lebih kuat dari yang pertama.
- **Pertanyaan varian:** Kapan `@JsonTest` lebih tepat dari `@WebMvcTest` untuk
  memeriksa format tanggal?
- **Kriteria tuntas:** `doesNotExist()` pada path tertentu, dan `content().string(not(containsString(...)))`
  untuk teks rahasia. Yang kedua menangkap kebocoran lewat field mana pun (termasuk nama
  field yang berbeda). Varian: bila hanya bentuk JSON satu DTO yang ingin dikunci dan tidak
  ada routing atau error handling terlibat, `@JsonTest` lebih kecil dan lebih cepat.
- **Jawaban keliru yang lazim:** "Cukup baca kode DTO." (Tes mengunci perilaku saat
  refactor.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di keluaran `@JsonTest`, bagaimana `Instant` dan
  `BigDecimal` tertulis di JSON?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/toko/K5JsonTest.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;

  import java.math.BigDecimal;
  import java.time.Instant;
  import org.junit.jupiter.api.Test;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.test.autoconfigure.json.JsonTest;
  import org.springframework.boot.test.json.JacksonTester;

  @JsonTest
  class K5JsonTest {

      @Autowired
      JacksonTester<OrderResponse> json;

      @Test
      void bentukJsonRespons() throws Exception {
          var r = new OrderResponse(101L, 7L, "BARU", new BigDecimal("50001.00"), Instant.parse("2026-01-02T03:04:05Z"));

          var hasil = json.write(r);

          System.out.println("JSON = " + hasil.getJson());
          assertThat(hasil).extractingJsonPathStringValue("$.dibuat").isEqualTo("2026-01-02T03:04:05Z");
          assertThat(hasil).extractingJsonPathNumberValue("$.total").isEqualTo(50001.00);
          assertThat(hasil).doesNotHaveJsonPath("$.catatanInternal");
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K5JsonTest 2>&1 | grep -E "JSON =|Tests run:|BUILD"
  ```
- **Hasil diharapkan:** `JSON = {"id":101,"customerId":7,"status":"BARU","total":50001.00,"dibuat":"2026-01-02T03:04:05Z"}`,
  `Tests run: 1, Failures: 0`, `BUILD SUCCESS`.
- **Gerbang 2:** Minta mentee menambahkan assert serupa di `OrderControllerTest` (lab)
  untuk `GET /orders/{id}` dan membedakan apa yang ia tangkap di sana.
