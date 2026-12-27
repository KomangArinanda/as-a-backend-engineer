# K6. Logout, refresh, pencabutan, CORS, dan CSRF [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** JWT stateless tetap sah sampai `exp`, walau pengguna sudah logout. Mencabutnya butuh
  state di server. CORS dan CSRF adalah dua hal berbeda dan sama-sama urusan **browser**.
- **Mekanisme:** Umur access token dibuat pendek. Refresh token berumur panjang disimpan server,
  diganti tiap dipakai, dan bisa dicabut (konsep; tidak dibuat di lab). Untuk mencabut access token,
  validator menolak `jti` yang ada di daftar cabut. **CORS:** browser bertanya lewat `OPTIONS` apakah
  origin lain boleh membaca respons. **CSRF:** situs jahat memanfaatkan kredensial yang dikirim
  otomatis (cookie). Token di header `Authorization` tidak dikirim otomatis, jadi API bearer murni
  boleh mematikan CSRF. Token di cookie: jangan.
- **Fakta tambahan (diuji):** preflight yang meminta header di luar `allowedHeaders` tetap
  `200`, tetapi `Access-Control-Allow-Headers` tidak memuatnya, jadi browser membatalkan.
  TODO(verify): pesan console browser tidak diuji (hanya preflight lewat `curl`).
- **Analogi:** Tiket konser tetap sah walau kamu pulang; panitia perlu daftar tiket batal. Analogi
  ini berhenti di satu titik: daftar itu harus dibagi antar server, di memori satu proses tidak cukup.
- **Contoh konkret:** Hands-on: pencabutan `jti`, preflight, dan `POST` tanpa token.
- **Salah kaprah umum:** (1) "Logout cukup hapus token di klien." Salinannya tetap sah. (2) "CORS
  melindungi API." `curl` tidak peduli CORS. (3) "`allowedOrigins` bintang aman karena pakai token."
  Batasi ke origin yang kamu kenal.
- **Pendalaman:** [B] Daftar cabut di lab hilang saat restart. TODO(mentor): penyimpanan bersama
  yang dipakai tim.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Akun seorang karyawan dibobol. Penyerang sudah login berkali-kali dan memegang
  beberapa token yang `jti`-nya tidak pernah kamu catat. Bagaimana validator menolak semuanya
  tanpa mengganti kunci, dan data apa yang disimpan?
- **Pertanyaan varian:** API bearer-mu mematikan CSRF. Lalu di chain yang sama ditambah endpoint admin
  dengan login HTTP Basic (browser mengingat sandinya dan mengirimnya sendiri). Masih aman?
- **Kriteria tuntas:** Simpan waktu pencabutan per `sub` di penyimpanan bersama; tolak token `sub` itu yang
  `iat`-nya lebih lama; cabut juga refresh token. Daftar `jti` tidak cukup. Varian: tidak; kredensial
  dikirim otomatis, jadi jalur itu butuh perlindungan CSRF.
- **Jawaban keliru yang lazim:** "Masukkan semua `jti`-nya ke daftar cabut." Jti itu tidak diketahui.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** CSRF tidak dimatikan. `POST` dengan bearer token, apakah
  ditolak `403`?
- **Perintah:**
  ```
  cd ~/labs/spring/6-03 && L=src/main/java/lab/idp/toko/latihan && mkdir -p $L && cp $A/latihan/DasarJwt.java $L/ || echo "STOP: folder ~/labs/spring/6-03 tidak ada, ulangi Persiapan"
  cat > $L/K6.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.util.List;
  import java.util.Set;
  import java.util.concurrent.ConcurrentHashMap;
  import org.springframework.beans.factory.annotation.Value;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.security.config.annotation.web.builders.HttpSecurity;
  import org.springframework.security.core.annotation.AuthenticationPrincipal;
  import org.springframework.security.oauth2.core.*;
  import org.springframework.security.oauth2.jwt.*;
  import org.springframework.security.web.SecurityFilterChain;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.cors.*;

  @Configuration
  class K6Chain {
      static final Set<String> DICABUT = ConcurrentHashMap.newKeySet();

      @Bean
      SecurityFilterChain k6(HttpSecurity http, JwtDecoder dasar,
              @Value("${latihan.cors:false}") boolean cors) throws Exception {
          JwtDecoder cekCabut = token -> {
              Jwt jwt = dasar.decode(token);
              if (DICABUT.contains(jwt.getId())) {
                  throw new JwtValidationException("dicabut", List.of(new OAuth2Error("invalid_token")));
              }
              return jwt;
          };
          if (cors) {
              var c = new CorsConfiguration();
              c.setAllowedOrigins(List.of("https://toko.example"));
              c.setAllowedMethods(List.of("GET", "POST"));
              c.setAllowedHeaders(List.of("Authorization", "Content-Type"));
              var sumber = new UrlBasedCorsConfigurationSource();
              sumber.registerCorsConfiguration("/**", c);
              http.cors(x -> x.configurationSource(sumber));
          }
          return http.authorizeHttpRequests(a -> a
                  .requestMatchers("/latihan/umpan", "/error").permitAll()
                  .anyRequest().authenticated())
              .oauth2ResourceServer(o -> o.jwt(j -> j.decoder(cekCabut)))
              .build();
      }
  }

  @RestController
  class K6Controller {
      @PostMapping("/latihan/logout")
      String logout(@AuthenticationPrincipal Jwt jwt) {
          K6Chain.DICABUT.add(jwt.getId());
          return "keluar";
      }

      @PostMapping("/latihan/umpan")
      String umpan() { return "diterima"; }
  }
  EOF
  awalan() { curl -s -i -X OPTIONS -H "Origin: $1" -H 'Access-Control-Request-Method: GET' -H 'Access-Control-Request-Headers: authorization' localhost:$APP_PORT/api/v1/orders/101 | grep -E '^(HTTP|Access-Control-Allow-Origin)'; }
  nyala
  T=$(token 1)
  api /api/v1/orders/101 -H "$(pakai $T)" | tail -1
  api /latihan/logout -X POST -H "$(pakai $T)"
  api /api/v1/orders/101 -H "$(pakai $T)" | tail -1
  api /latihan/umpan -X POST | tail -1
  awalan https://toko.example; mati
  nyala --latihan.cors=true; awalan https://toko.example; awalan https://jahat.example; mati
  rm $L/*.java && rmdir $L
  ```
- **Hasil diharapkan:** `200`, lalu `keluar` `200` (bearer bebas dari cek CSRF), lalu token yang sama
  `401`. `POST` tanpa token ke URL publik: `403` dari CSRF, bukan `200`. Preflight tanpa
  konfigurasi CORS: `401`. Dengan CORS: origin dikenal `200` berheader
  `Access-Control-Allow-Origin`, origin asing `403`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan apa yang hilang saat restart.
