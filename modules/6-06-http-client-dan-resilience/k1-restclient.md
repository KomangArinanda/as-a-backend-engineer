# K1. RestClient dan pemetaan error [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Panggil layanan lain dengan `RestClient`, lalu terjemahkan kegagalannya menjadi arti
  bisnis: ditolak, gangguan sementara, atau tidak diketahui.
- **Mekanisme:** `RestClient` adalah client sinkron: thread pemanggil menunggu sampai jawaban datang.
  `retrieve()` melempar `HttpClientErrorException` untuk 4xx, `HttpServerErrorException` untuk 5xx,
  dan `ResourceAccessException` kalau tidak ada jawaban sama sekali (koneksi ditolak, timeout).
  `onStatus` menggantinya dengan exception milikmu. Ambil `RestClient.Builder` dari Spring, jangan
  `RestClient.create()`, supaya setelan `spring.http.clients.*` ikut berlaku. `RestTemplate` sudah
  deprecated di seri referensi; untuk kode baru pakai `RestClient`.
- **Analogi:** Menelepon toko. "Barang habis" (4xx) lain dengan "kami lagi sibuk" (5xx), dan lain lagi
  dengan telepon yang tidak diangkat.
- **Contoh konkret:** Hands-on: empat jenis jawaban dari stub.
- **Salah kaprah umum:** (1) "Semua error tinggal dibalas 500." Pemanggilmu perlu tahu boleh mencoba
  lagi atau tidak. (2) "Tidak ada jawaban berarti gagal." Belum tentu (K2).
- **Pendalaman:** [S] HTTP Service Client (interface beranotasi di atas `RestClient`). [B] `WebClient`
  untuk alur reaktif.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Gateway menjawab `422` "saldo tidak cukup". Status apa yang kamu simpan, dan
  apakah request itu pantas dicoba lagi?
- **Pertanyaan varian:** Bagaimana kalau jawabannya `503`?
- **Kriteria tuntas:** `422` berarti ditolak permanen: simpan ditolak, jangan diulang. Varian: `503`
  gangguan sementara, boleh diulang dengan syarat K3, status belum final.
- **Jawaban keliru yang lazim:** "Dua-duanya gagal, jadi perlakukan sama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Exception apa yang muncul untuk `422`, `503`, dan port yang
  tidak ada pendengarnya?
- **Perintah:**
  ```
  cd ~/labs/spring/6-06 && L=src/main/java/lab/idp/bayar/latihan; mkdir -p $L
  cat > $L/K1Controller.java <<'EOF'
  package lab.idp.bayar.latihan;

  import java.util.Map;
  import org.springframework.http.MediaType;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.client.RestClient;
  import org.springframework.web.client.RestClientException;

  @RestController
  class K1Controller {
      private final RestClient http;

      K1Controller(RestClient.Builder builder) {
          this.http = builder.build();
      }

      @GetMapping("/latihan/k1")
      String k1(@RequestParam(defaultValue = "58662") int port,
              @RequestParam(defaultValue = "100") int amount) {
          try {
              return http.post().uri("http://localhost:" + port + "/charges")
                      .contentType(MediaType.APPLICATION_JSON)
                      .body(Map.of("orderId", "k1", "amount", amount))
                      .retrieve().body(String.class).trim();
          } catch (RestClientException e) {
              return e.getClass().getSimpleName();
          }
      }
  }
  EOF
  stub && nyala
  api /latihan/k1
  api '/latihan/k1?amount=13'
  atur fail=1; api /latihan/k1
  api '/latihan/k1?port=58669'
  mati; stubmati; rm $L/K1Controller.java target/classes/lab/idp/bayar/latihan/K1Controller.class; rmdir $L
  ```
- **Hasil diharapkan:** berurutan: JSON berisi `chargeId`, lalu `UnprocessableContent`,
  `ServiceUnavailable`, `ResourceAccessException`. Semua `status 200` karena latihan menangkap
  exception-nya.
- **Gerbang 2:** Minta mentee memetakan tiap hasil ke status yang akan ia balas ke pelanggan.
