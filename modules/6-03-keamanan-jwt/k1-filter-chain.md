# K1. Rantai filter dan `SecurityFilterChain` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Spring Security bekerja sebagai **rantai filter** sebelum request sampai ke controller.
  Satu bean `SecurityFilterChain` menentukan filter apa yang dipasang dan URL mana butuh apa.
- **Mekanisme:** Tiap filter boleh meneruskan atau menghentikan request. Aturan
  `authorizeHttpRequests` dibaca dari atas, yang pertama cocok menang, jadi `anyRequest()` harus
  terakhir. Kalau ada beberapa chain, `@Order` menentukan urutan dan hanya **satu** chain dipakai
  per request. Tanpa bean apa pun, semua URL dikunci.
- **Fakta dari percobaan halaman:** aturan `/api/v1/**` `authenticated()` di atas
  `/api/v1/admin/**` `hasRole` membuat pengguna biasa mendapat `200` di URL admin; ditukar, `403`.
- **Analogi:** Pos pemeriksaan berlapis di gerbang gedung. Analogi ini berhenti di satu titik:
  satpam gedung bisa mengenali wajah, filter hanya tahu apa yang dibawa request.
- **Contoh konkret:** Hands-on: tanpa konfigurasi, lalu satu chain dengan dan tanpa cara login.
- **Salah kaprah umum:** (1) "`permitAll` berarti filter dilewati." Filter tetap jalan; token
  rusak di URL publik tetap ditolak `401`. (2) "Menambah dependency security tidak mengubah apa
  pun." Semua endpoint langsung terkunci. (3) "Cukup aturan URL." Ia tidak tahu data milik siapa.
- **Pendalaman:** [S] `securityMatcher` membatasi chain ke sebagian request.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasimu hanya punya satu chain: `securityMatcher("/api/**")` lalu
  `anyRequest().authenticated()`. Ada controller `GET /internal/reset`. Orang tanpa login
  memanggilnya. Apa yang terjadi, dan kenapa `anyRequest()` tidak menolong?
- **Pertanyaan varian:** Chain A `@Order(1)` tanpa `securityMatcher` (`authenticated()`), chain B
  `@Order(2)` dengan `securityMatcher("/publik/**")` (`permitAll()`). Apa yang salah, dan apa
  perbaikannya?
- **Kriteria tuntas:** `200`, controller jalan: URL itu tidak cocok `securityMatcher`, jadi tidak
  diperiksa chain mana pun; `anyRequest()` hanya berlaku di dalam chain. Perbaikan: ada chain tanpa
  `securityMatcher` yang menutup sisanya. Varian: B tidak pernah terjangkau (Spring menolak start);
  B harus lebih dulu, chain penangkap semua paling akhir.
- **Jawaban keliru yang lazim:** "`anyRequest` berarti semua request di aplikasi." Atau "kedua chain dijalankan berurutan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kalau chain-mu hanya berisi aturan URL tanpa cara login,
  apa status untuk request tanpa token?
- **Perintah:**
  ```
  cd ~/labs/spring/6-03 && L=src/main/java/lab/idp/toko/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-03 tidak ada, ulangi Persiapan"
  nyala; curl -s -i localhost:$APP_PORT/api/v1/katalog | grep -E '^(HTTP|WWW-Auth)'; mati
  cat > $L/K1Config.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.beans.factory.annotation.Value;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.security.config.Customizer;
  import org.springframework.security.config.annotation.web.builders.HttpSecurity;
  import org.springframework.security.web.SecurityFilterChain;

  @Configuration
  class K1Config {
      @Bean
      SecurityFilterChain k1(HttpSecurity http, @Value("${latihan.basic:false}") boolean basic) throws Exception {
          if (basic) http.httpBasic(Customizer.withDefaults());
          return http.authorizeHttpRequests(a -> a
                  .requestMatchers("/api/v1/katalog", "/error").permitAll()
                  .anyRequest().authenticated())
              .build();
      }
  }
  EOF
  nyala --logging.level.org.springframework.security=DEBUG
  api /api/v1/katalog; api /api/v1/orders/101
  grep -o 'Will secure any request with filters:.*' app.log | tr ',' '\n'; mati
  nyala --latihan.basic=true; api /api/v1/orders/101; mati
  rm $L/*.java && rmdir $L
  ```
- **Hasil diharapkan:** Tanpa konfigurasi: `401` bahkan untuk katalog, dengan
  `WWW-Authenticate: Basic`. Dengan chain tanpa cara login: katalog `200`, order `403` (tidak ada yang bisa meminta
  login), dan daftar filter tercetak, di antaranya `CsrfFilter` dan `AuthorizationFilter`. Dengan
  `httpBasic`: order menjadi `401`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjuk filter yang memutuskan aturan URL.
