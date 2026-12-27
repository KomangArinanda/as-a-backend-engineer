# K4. Circuit breaker dan fallback [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kalau dependency jelas sedang rusak, berhenti memanggilnya sebentar dan jawab dengan
  rencana cadangan.
- **Mekanisme:** Tiga keadaan. **Closed:** panggilan diteruskan, hasilnya dicatat. Kalau rasio gagal
  melewati ambang, jadi **open:** panggilan langsung ditolak (`CallNotPermittedException`). Sesudah
  jeda, **half-open:** beberapa panggilan percobaan menentukan kembali closed atau open. Resilience
  bawaan Spring belum punya circuit breaker, jadi modul ini memakai Resilience4j. **Fallback** adalah
  jawaban cadangan yang jujur: untuk bayar, "sedang diproses" (`PENDING`), bukan "berhasil".
- **Analogi:** Sekring listrik. Ia memutus supaya kerusakan tidak menjalar. Bedanya, breaker ini
  mencoba menyambung sendiri.
- **Contoh konkret:** Hands-on: gateway mati, hitung berapa panggilan yang sampai.
- **Salah kaprah umum:** (1) "Circuit breaker pengganti timeout." Ia menghitung kegagalan; tanpa
  timeout kegagalannya tidak pernah datang. (2) "Fallback boleh mengarang data sukses." (3) Menghitung
  penolakan bisnis (`422`) sebagai gangguan.
- **Pendalaman:** [S] Ambang berdasarkan panggilan lambat. [S] Breaker itu per instance. [B] Spring
  Cloud Circuit Breaker.
- **Tambahan untuk halaman:** breaker adalah objek di aplikasimu. Catatan hasil panggilan ada di
  objek itu, dan objek baru mulai dari closed. Saat open, request tidak dikirim sama sekali.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Supaya hemat kode, satu objek breaker dipakai untuk panggilan ke gateway dan ke layanan
  email. Layanan email mati, gateway sehat. Apa yang bisa terjadi pada pembayaran?
- **Pertanyaan varian:** Jeda open 5 detik, half-open meloloskan 1 panggilan. Gateway masih mati selama satu
  menit sesudah breaker open, request masuk terus 100 per detik. Kira-kira berapa yang sampai ke gateway?
- **Kriteria tuntas:** Kegagalan email masuk catatan yang sama; kalau rasionya melewati ambang, breaker
  open dan pembayaran ikut ditolak walau gateway sehat. Pakai satu breaker per dependency. Varian: hanya
  satu percobaan tiap putaran jeda, kurang lebih 12 atau kurang (bukan 6000); percobaan gagal membuka
  lagi, sisanya ditolak seketika.
- **Jawaban keliru yang lazim:** "Gateway sehat, jadi pembayaran tidak terpengaruh."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Jendela 4 panggilan, ambang 50%, gateway mati. Dari 8 request,
  berapa yang sampai ke gateway?
- **Perintah:**
  ```
  cd ~/labs/spring/6-06 && L=src/main/java/lab/idp/bayar/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-06 tidak ada, ulangi Persiapan"
  cat > $L/K4Controller.java <<'EOF'
  package lab.idp.bayar.latihan;

  import io.github.resilience4j.circuitbreaker.CircuitBreaker;
  import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
  import java.time.Duration;
  import java.util.Map;
  import org.springframework.http.MediaType;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.client.RestClient;

  @RestController
  class K4Controller {
      private final RestClient http;
      private final CircuitBreaker breaker = CircuitBreaker.of("k4", CircuitBreakerConfig.custom()
              .slidingWindowSize(4).minimumNumberOfCalls(4).failureRateThreshold(50)
              .waitDurationInOpenState(Duration.ofSeconds(3)).permittedNumberOfCallsInHalfOpenState(1)
              .build());

      K4Controller(RestClient.Builder builder) {
          this.http = builder.build();
      }

      @GetMapping("/latihan/k4")
      String k4() {
          String hasil;
          try {
              hasil = breaker.executeSupplier(() -> http.post().uri("http://localhost:58662/charges")
                      .contentType(MediaType.APPLICATION_JSON)
                      .body(Map.of("orderId", "k4", "amount", 100))
                      .retrieve().body(String.class).trim());
          } catch (RuntimeException e) {
              hasil = e.getClass().getSimpleName();
          }
          return breaker.getState() + " " + hasil + "\n";
      }
  }
  EOF
  stub && nyala
  atur fail=-1
  for i in $(seq 8); do curl -s localhost:58660/latihan/k4; done; hitung
  atur fail=0; sleep 4
  curl -s localhost:58660/latihan/k4; hitung
  mati; stubmati; rm $L/K4Controller.java target/classes/lab/idp/bayar/latihan/K4Controller*.class; rmdir $L
  ```
- **Hasil diharapkan:** Tiga baris `CLOSED ServiceUnavailable`, satu `OPEN ServiceUnavailable`, empat
  `OPEN CallNotPermittedException`, lalu `panggilan=4`. Sesudah jeda: `CLOSED` dengan JSON tagihan,
  `panggilan=5`.
- **Gerbang 2:** Minta mentee merancang kalimat fallback yang akan dibaca pelanggan.
