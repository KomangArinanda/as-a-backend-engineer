# K4. `@PreAuthorize` dan kepemilikan data [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Otentikasi menjawab "kamu siapa". Otorisasi menjawab "boleh melakukan ini?" (peran)
  **dan** "data ini milikmu?" (kepemilikan). Keduanya terpisah.
- **Mekanisme:** `@EnableMethodSecurity` menyalakan `@PreAuthorize("hasRole('ADMIN')")`, yang
  bekerja lewat proxy (seperti 4-08). `hasRole('ADMIN')` mencari authority `ROLE_ADMIN`, jadi klaim
  `roles` harus dipetakan lewat `JwtAuthenticationConverter`. Kepemilikan dicek pada query:
  cari berdasarkan id **dan** pemilik (dari `sub` di token, bukan dari body atau URL). Order orang
  lain dijawab `404` supaya keberadaannya tidak bocor.
- **Analogi:** Kartu karyawan membuka pintu kantor, tetapi tidak membuka loker orang lain.
  Analogi ini berhenti di satu titik: API tidak punya kunci loker kecuali kamu menulisnya.
- **Contoh konkret:** Hands-on: anotasi yang diabaikan, lalu penolakan yang berubah jadi `500`.
- **Salah kaprah umum:** (1) "Sudah login berarti boleh baca order mana pun." Ini celah paling
  umum (IDOR). (2) "`@PreAuthorize` jalan otomatis." Tanpa `@EnableMethodSecurity` ia diabaikan
  diam-diam. (3) "Penolakannya pasti `403`." Handler `Exception` serba-tangkap bisa menelannya.
- **Pendalaman:** [S] `@PreAuthorize` juga bisa memanggil bean untuk aturan kepemilikan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `GET /orders/{id}` sudah `authenticated()`. Kenapa pelanggan A masih bisa membaca
  order B?
- **Pertanyaan varian:** Endpoint ekspor baru memakai `findById` yang sama. Bagaimana mencegah
  lupa di tempat berikutnya?
- **Kriteria tuntas:** Tidak ada yang membandingkan pemilik order dengan `sub`. Varian: cek pemilik
  di satu tempat (service atau repository) yang dipakai semua jalur, dan uji dua pengguna.
- **Jawaban keliru yang lazim:** "Id-nya dibuat acak saja." Itu hanya mempersulit tebakan.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Method diberi `@PreAuthorize("hasRole('ADMIN')")`, tanpa
  `@EnableMethodSecurity`. Pengguna biasa memanggilnya. Status berapa?
- **Perintah:**
  ```
  cd ~/labs/spring/6-03 && L=src/main/java/lab/idp/toko/latihan; mkdir -p $L; cp $A/latihan/DasarJwt.java $L/
  cat > $L/K4.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.security.access.prepost.PreAuthorize;
  import org.springframework.security.config.Customizer;
  import org.springframework.security.config.annotation.web.builders.HttpSecurity;
  import org.springframework.security.web.SecurityFilterChain;
  import org.springframework.web.bind.annotation.*;

  @Configuration
  class K4Chain {
      @Bean
      SecurityFilterChain k4(HttpSecurity http) throws Exception {
          return http.authorizeHttpRequests(a -> a.anyRequest().authenticated())
              .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
              .build();
      }
  }

  @RestController
  class K4Controller {
      @PreAuthorize("hasRole('ADMIN')")
      @GetMapping("/latihan/laporan")
      String laporan() { return "omzet"; }
  }
  EOF
  cek() { api /latihan/laporan -H "$(pakai $(token 1))" | tail -1; api /latihan/laporan -H "$(pakai $(token 9 ADMIN))" | tail -1; }
  nyala; cek; api /api/v1/orders/102 -H "$(pakai $(token 1))"; mati
  cat > $L/K4Method.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.context.annotation.Configuration;
  import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

  @Configuration
  @EnableMethodSecurity
  class K4Method {}
  EOF
  nyala; cek; grep -m1 -o 'AuthorizationDeniedException: Access Denied' app.log; mati
  rm $L/*.java && rmdir $L
  ```
- **Hasil diharapkan:** Tanpa `@EnableMethodSecurity`: `200` untuk keduanya, dan pelanggan 1 bisa
  membaca order `102` milik pelanggan 2. Dengan anotasi itu: pengguna biasa `500`, admin `200`, dan
  log memuat `AuthorizationDeniedException`. Penolakan ditelan handler serba-tangkap; perbaikannya
  di K5.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan asal `500` itu.
