# K3. Resource server bawaan atau `OncePerRequestFilter` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Untuk token JWT, pakai **resource server** bawaan (`oauth2ResourceServer`). Kamu hanya
  memberi `JwtDecoder`. Filter sendiri (`OncePerRequestFilter`, seperti di tutorial lama) berarti kamu
  memikul semua kasus gagalnya.
- **Mekanisme:** Resource server memasang `BearerTokenAuthenticationFilter`: mengambil token dari
  header, memanggil decoder, mengisi `SecurityContextHolder`, dan menjawab `401` berheader
  `WWW-Authenticate` saat gagal. `OncePerRequestFilter` hanya class dasar yang menjamin sekali
  jalan per request; isinya kosong.
- **Fakta tambahan (diuji):** bean bertipe filter juga terdaftar sebagai filter servlet untuk
  semua URL. Di percobaan, filter API key ber-`@Component` yang dipasang di chain mitra membuat
  katalog publik `401`; `new FilterMitra()` di chain menyembuhkannya.
- **Analogi:** Kunci pintu buatan pabrik lawan kunci rakitan sendiri. Analogi ini berhenti di satu
  titik: kunci rakitan yang rusak biasanya macet, filter yang rusak biasanya **membiarkan masuk**.
- **Contoh konkret:** Hands-on: token rusak pada dua cara.
- **Salah kaprah umum:** (1) "Filter manual lebih fleksibel, jadi lebih baik." Pemetaan klaim bisa
  diatur lewat `JwtAuthenticationConverter`. (2) "Tangkap exception lalu lanjutkan itu aman."
  Penolakannya jadi kabur. (3) Menandai filter `@Component`
  membuatnya terdaftar juga sebagai filter servlet biasa.
- **Pendalaman:** [S] Filter sendiri tetap masuk akal untuk hal di luar standar, misalnya API key
  mitra. Pasang di dalam chain dengan `addFilterBefore`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Filter JWT buatanmu benar isinya, tetapi dipasang dengan
  `addFilterAfter(filter, AuthorizationFilter.class)`. Pengguna bertoken sah memanggil URL yang
  `authenticated()`. Apa hasilnya, dan kenapa?
- **Pertanyaan varian:** Filter API key tidak menemukan header `X-Api-Key`, lalu `return` tanpa
  `doFilter` dan tanpa menulis apa pun. Filter itu ada di chain yang juga melayani katalog ber-
  `permitAll`. Apa yang diterima pengunjung katalog tanpa kunci?
- **Kriteria tuntas:** Ditolak (`403` di percobaan): keputusan diambil sebelum filter mengisi
  `SecurityContext`; pasang sebelum `AuthorizationFilter`. Varian: `200` dengan body kosong:
  controller tidak pernah jalan dan `permitAll` tidak sempat diperiksa; status bawaan respons
  memang `200`. Tanpa kunci, teruskan saja (biar aturan URL memutuskan) atau tulis penolakan.
- **Jawaban keliru yang lazim:** "Status `401` sudah dipasang, berarti request berhenti."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Token rusak dikirim ke filter manual di bawah. Status dan
  header apa yang kamu dapat, dibanding resource server?
- **Perintah:**
  ```
  cd ~/labs/spring/6-03 && L=src/main/java/lab/idp/toko/latihan && mkdir -p $L && cp $A/latihan/DasarJwt.java $L/ || echo "STOP: folder ~/labs/spring/6-03 tidak ada, ulangi Persiapan"
  cat > $L/K3Config.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.io.IOException;
  import jakarta.servlet.*;
  import jakarta.servlet.http.*;
  import org.springframework.beans.factory.annotation.Value;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.security.config.Customizer;
  import org.springframework.security.config.annotation.web.builders.HttpSecurity;
  import org.springframework.security.core.context.SecurityContextHolder;
  import org.springframework.security.oauth2.jwt.JwtDecoder;
  import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
  import org.springframework.security.web.SecurityFilterChain;
  import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
  import org.springframework.web.filter.OncePerRequestFilter;

  @Configuration
  class K3Config {
      static class FilterManual extends OncePerRequestFilter {
          private final JwtDecoder decoder;
          FilterManual(JwtDecoder decoder) { this.decoder = decoder; }

          @Override
          protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                  throws ServletException, IOException {
              String h = req.getHeader("Authorization");
              if (h != null && h.startsWith("Bearer ")) {
                  try {
                      var jwt = decoder.decode(h.substring(7));
                      SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
                  } catch (Exception e) {
                      logger.warn("token ditolak: " + e.getMessage());
                  }
              }
              chain.doFilter(req, res);
          }
      }

      @Bean
      SecurityFilterChain k3(HttpSecurity http, JwtDecoder d,
              @Value("${latihan.manual:false}") boolean manual) throws Exception {
          if (manual) http.addFilterBefore(new FilterManual(d), UsernamePasswordAuthenticationFilter.class);
          else http.oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()));
          return http.authorizeHttpRequests(a -> a
                  .requestMatchers("/api/v1/katalog", "/error").permitAll()
                  .anyRequest().authenticated())
              .build();
      }
  }
  EOF
  cek() { for p in /api/v1/orders/101 /api/v1/katalog; do echo "== $p"; curl -s -i -H 'Authorization: Bearer rusak' localhost:$APP_PORT$p | grep -E '^(HTTP|WWW-Auth)'; done; }
  nyala; cek; mati
  nyala --latihan.manual=true; cek; mati
  rm $L/*.java && rmdir $L
  ```
- **Hasil diharapkan:** Bawaan: kedua URL `401` dengan `WWW-Authenticate: Bearer error="invalid_token"`.
  Manual: order `403` tanpa header itu, katalog `200`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menyebut dua hal yang harus ditambahkan
  supaya filter manual setara.
