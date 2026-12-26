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
- **Konfigurasi juga mengubah bentuk:** `SPRING_JACKSON_DEFAULTPROPERTYINCLUSION=non_null` membuat
  `paymentRef` hilang dari respons order baru tanpa satu baris kode berubah.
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
- **Pertanyaan:** Tim mengganti bentuk body `404` dari `ProblemDetail` menjadi `{"error":"..."}`.
  Semua tes alur dan `KontrakTest` hijau. Kenapa, dan apa yang kamu tambahkan?
- **Pertanyaan varian:** Tim menambah nilai baru `DIKIRIM` pada field `status`. `KontrakTest` tetap
  hijau. Apakah perubahan ini pasti aman untuk klien, dan apa yang kamu lakukan sebelum rilis?
- **Kriteria tuntas:** Tes hanya memeriksa bentuk respons sukses (dan status error), padahal body
  error juga diandalkan klien. Tambah tes yang memanggil id yang tidak ada dan memeriksa nama field,
  tipe, serta `Content-Type` `application/problem+json`. Varian: tidak pasti. Nama dan tipe tidak
  berubah, tetapi klien yang bercabang per nilai status bisa salah tampil atau gagal pada nilai tak
  dikenal. Daftar nilai adalah bagian kontrak: sepakati dengan klien, tulis daftarnya (skema atau
  asersi), dan pastikan klien sudah menangani nilai baru sebelum service mengirimnya.
- **Jawaban keliru yang lazim:** "Tes kontrak hijau, jadi perubahannya aman."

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
