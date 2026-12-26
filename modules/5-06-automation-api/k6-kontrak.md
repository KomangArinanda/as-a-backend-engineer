# K6. Kontrak: memeriksa bentuk respons, dan sekilas contract testing [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tes alur memeriksa nilai ("status `DIBAYAR`"). **Tes kontrak** memeriksa **bentuk**:
  nama field, tipe, field yang boleh `null`, dan tidak ada field mengejutkan. Klien mengandalkan
  bentuk itu. Mengganti nama `paymentRef` menjadi `payment_ref` tidak merusak satu pun tes
  nilai yang hanya membaca `status`, tetapi merusak semua klien.
- **Mekanisme:** (1) **Bentuk sebagai asersi**: `containsExactlyInAnyOrder` pada daftar nama
  field menangkap field hilang **dan** field baru yang tidak diumumkan. (2) **Tipe**: id bilangan
  bulat, `total` angka (bukan string), `paymentRef` boleh `null` sebelum dibayar. (3) **Skema
  formal**: spesifikasi OpenAPI atau JSON Schema yang dipakai bersama tim klien, dan tes
  memvalidasi respons terhadapnya. Kita memakai asersi tangan supaya tidak menambah library.
  (4) **Contract testing sekilas**: pada model *consumer-driven*, klien menulis kontrak
  yang ia butuhkan, dan service wajib memenuhinya di pipeline-nya. Alatnya Pact atau
  Spring Cloud Contract. Itu menjawab masalah stub WireMock di 5-05 (stub ditulis dari asumsi):
  kontrak yang sama memverifikasi kedua sisi. Tidak kita kerjakan di sini.
- **Analogi:** Formulir cetak dengan kotak bernama dan bertipe tetap: bank hanya mau menerima
  formulir yang kotaknya sama persis. Analogi ini berhenti di satu titik: formulir kertas tidak
  berubah sendiri, sedangkan kontrak API bisa berubah diam-diam lewat refactor.
- **Contoh konkret:** `KontrakTest` membuat order lewat HTTP, lalu memeriksa nama field respons
  (tujuh di level atas, tiga di tiap item), tipe `id` dan `total`, bentuk `orderNo`, dan `paymentRef`
  `null`. Kalau `OrderResponse.paymentRef` diganti namanya, hanya tes ini yang merah.
- **Salah kaprah umum:** (1) "Kontrak sama dengan dokumentasi." Dokumen bisa basi, kontrak
  yang dites tidak. (2) "Tes kontrak menggantikan tes alur." Ia hanya menjaga bentuk. (3) "Menambah
  field selalu aman." Klien yang ketat bisa menolak field tak dikenal.
- **Pendalaman:** [B] Menurunkan skema dari OpenAPI yang dihasilkan service, lalu memvalidasi di tes.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim backend mengganti `total` dari angka menjadi string `"60000.00"` untuk
  "menghindari masalah float". Semua tes alur tetap hijau. Siapa yang kena, dan tes apa yang
  menangkapnya sebelum rilis?
- **Pertanyaan varian:** Kenapa `containsExactlyInAnyOrder` lebih ketat daripada memeriksa
  tiap field yang dibutuhkan satu per satu, dan kapan itu merugikan?
- **Kriteria tuntas:** Klien yang menghitung dengan `total` rusak. Tes kontrak yang memeriksa
  tipe (`isNumber`) menangkapnya. Ketat berarti menangkap field baru yang tidak diumumkan, tetapi
  merugikan bila klien toleran dan tim sering menambah field aman (tes harus diperbarui bersama
  perubahan itu, dan itu disengaja).
- **Jawaban keliru yang lazim:** "Tes alur sudah cukup karena statusnya sama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kalau `paymentRef` dihapus dari daftar yang diharapkan,
  pesan AssertJ menyebut apa?
- **Perintah:**
  ```
  cd ~/labs/spring/5-06/tes-api
  cat > src/test/java/lab/idp/api/KontrakTest.java <<'EOF'
  package lab.idp.api;

  import static org.assertj.core.api.Assertions.assertThat;

  import java.util.ArrayList;
  import java.util.List;
  import org.junit.jupiter.api.Test;
  import tools.jackson.databind.JsonNode;

  class KontrakTest extends ApiTestBase {

      @Test
      void responsOrder_sesuaiKontrak() {
          long pelanggan = buatPelanggan();
          Respons r = post("/orders", bodyOrder(pelanggan, hargaUnik()));

          assertThat(r.status()).isEqualTo(201);
          JsonNode o = r.body();
          assertThat(nama(o)).containsExactlyInAnyOrder("id", "orderNo", "status", "total", "dibuat", "paymentRef", "items");
          assertThat(o.get("id").isIntegralNumber()).isTrue();
          assertThat(o.get("orderNo").asString()).matches("ORD-[0-9A-F]{8}");
          assertThat(o.get("total").isNumber()).isTrue();
          assertThat(o.get("paymentRef").isNull()).isTrue();
          assertThat(nama(o.get("items").get(0))).containsExactlyInAnyOrder("produk", "jumlah", "harga");
      }

      static List<String> nama(JsonNode n) {
          return new ArrayList<>(n.propertyNames());
      }
  }
  EOF
  export BASE_URL=http://127.0.0.1:58560 WM_URL=http://127.0.0.1:56457
  ./mvnw test -Dtest=KontrakTest 2>&1 | grep -E "Tests run:.*[0-9]$"
  cp src/test/java/lab/idp/api/KontrakTest.java KontrakTest.asli
  sed -i.bak 's/"dibuat", "paymentRef", "items"/"dibuat", "items"/' src/test/java/lab/idp/api/KontrakTest.java
  ./mvnw test -Dtest=KontrakTest > mutasi.log 2>&1
  grep -A1 -m1 "were unexpected" mutasi.log; grep -E "BUILD" mutasi.log; rm mutasi.log
  cp KontrakTest.asli src/test/java/lab/idp/api/KontrakTest.java && rm KontrakTest.asli src/test/java/lab/idp/api/KontrakTest.java.bak
  ```
- **Hasil diharapkan:** `Tests run: 1, Failures: 0`, lalu run mutasi gagal dengan
  `but the following elements were unexpected:` diikuti `["paymentRef"]`, lalu `BUILD FAILURE`.
  TODO(verify): kata persis pesan AssertJ bisa berbeda antar versi. Berkas dikembalikan di akhir.
- **Gerbang 2:** [S] Modul ini tidak menuntut mentee menulis tes kontrak sendiri. Cukup
  paham beda nilai dan bentuk, dan tahu nama alat contract testing.
