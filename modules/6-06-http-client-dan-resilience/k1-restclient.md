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
- **Tambahan untuk halaman:** `4xx` berarti request dari aplikasimu yang ditolak, belum tentu
  pelanggannya. Tanyakan: apa yang harus berubah supaya request yang sama bisa berhasil? Menangkap
  `RestClientException` menampung 4xx, 5xx, dan tidak ada jawaban sekaligus.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Gateway menjawab `401` karena API key milik aplikasimu kedaluwarsa. Apa yang kamu lakukan
  pada status order pelanggan, dan apakah pantas diulang otomatis?
- **Pertanyaan varian:** Bagaimana kalau jawabannya `429` "terlalu banyak request"?
- **Kriteria tuntas:** Ini salah konfigurasi kita, bukan penolakan pelanggan: jangan simpan ditolak,
  biarkan belum selesai, beri tahu tim; mengulang dengan API key yang sama percuma. Varian: `429`
  memang 4xx tetapi sementara (yang harus berubah hanya waktu): bukan ditolak, boleh dicoba lagi
  sesudah jeda.
- **Jawaban keliru yang lazim:** "Semua 4xx berarti order ditolak."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Exception apa yang muncul untuk `422`, `503`, dan port yang
  tidak ada pendengarnya?
- **Perintah:**
  ```
  cd ~/labs/spring/6-06 && L=src/main/java/lab/idp/bayar/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-06 tidak ada, ulangi Persiapan"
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
