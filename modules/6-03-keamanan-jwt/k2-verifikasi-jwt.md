# K2. Struktur dan verifikasi JWT [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** JWT bertanda tangan berisi tiga bagian dipisah titik: header, payload, signature.
  Payload hanya di-encode, **bukan dienkripsi**. Token boleh dipercaya hanya sesudah signature
  **dan** klaimnya diperiksa.
- **Mekanisme:** Server menentukan sendiri algoritma dan kunci yang diterima, bukan mengikuti
  header `alg`. Lalu klaim: `exp` (belum kedaluwarsa), `iss` (penerbit yang dipercaya), `aud`
  (token ini memang untuk layanan ini), `sub` (siapa). Di lab dipakai HMAC: penerbit dan
  pemeriksa berbagi satu rahasia minimal 32 byte. Antar layanan yang berbeda lebih baik RSA atau
  EC: pemeriksa hanya memegang kunci publik. TODO(verify): contoh RSA tidak dijalankan di modul ini.
- **Fakta tambahan:** `setJwtValidator` mengganti daftar validator decoder, termasuk bawaannya.
  Dua lingkungan berbagi rahasia tanpa cek `iss`: token staging diterima `200`.
- **Analogi:** Surat jalan bersegel. Analogi ini berhenti di satu titik: segel asli tidak
  menjamin suratnya masih berlaku atau ditujukan ke gudangmu.
- **Contoh konkret:** Hands-on: decoder longgar dan ketat diberi token yang sama.
- **Salah kaprah umum:** (1) "Payload base64 itu rahasia." Siapa pun bisa membacanya. (2) "Kalau
  signature benar, sudah aman." Token untuk layanan lain juga bertanda tangan benar. (3) "Lewat
  `exp` satu detik langsung ditolak." Ada toleransi jam bawaan.
- **Pendalaman:** [S] Toleransi jam bawaan 60 detik. Token pendek umurnya tetap bisa dipakai
  selama belum lewat toleransi itu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu memasang satu baris saja: `d.setJwtValidator(new
  JwtClaimValidator<List<String>>("aud", a -> a != null && a.contains("toko-api")))`. Token bertanda
  tangan benar, `aud` benar, tetapi kedaluwarsa kemarin. Diterima atau tidak? Kenapa?
- **Pertanyaan varian:** Auth server mengganti rahasia HS256 pukul 12.00; API-mu (satu kunci) baru
  di-deploy dengan rahasia baru pukul 12.10. Token berumur 1 jam dibuat pukul 11.55 dan 12.05.
  Bagaimana nasib masing-masing sebelum dan sesudah 12.10?
- **Kriteria tuntas:** Diterima: `setJwtValidator` mengganti validator bawaan, jadi pemeriksaan waktu
  hilang; gabungkan dengan `JwtValidators` lewat `DelegatingOAuth2TokenValidator`. Varian: token
  11.55 diterima sebelum 12.10 lalu `401`; token 12.05 `401` sebelum 12.10 lalu diterima, karena
  signature dihitung dengan kunci yang dipegang pemeriksa.
- **Jawaban keliru yang lazim:** "`exp` selalu diperiksa otomatis, apa pun yang dipasang."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Decoder hanya diberi kunci. Token mana dari daftar ini yang
  masih diterima: kedaluwarsa, tanpa `exp`, `iss` salah, `aud` salah, `alg` none, payload diubah?
- **Perintah:**
  ```
  cd ~/labs/spring/6-03 && L=src/main/java/lab/idp/toko/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-03 tidak ada, ulangi Persiapan"
  T=$(token 1); echo "$T" | cut -d. -f2 | tr '_-' '/+' | awk '{while (length($0) % 4) $0 = $0 "="; print}' | openssl base64 -d -A; echo
  cat > $L/K2Config.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.nio.charset.StandardCharsets;
  import java.util.List;
  import javax.crypto.spec.SecretKeySpec;
  import org.springframework.beans.factory.annotation.Value;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
  import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
  import org.springframework.security.oauth2.jwt.*;

  @Configuration
  class K2Config {
      @Bean
      JwtDecoder decoder(@Value("${app.jwt.secret}") String rahasia,
              @Value("${latihan.ketat:false}") boolean ketat) {
          var kunci = new SecretKeySpec(rahasia.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
          var d = NimbusJwtDecoder.withSecretKey(kunci).macAlgorithm(MacAlgorithm.HS256).build();
          if (ketat) {
              d.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                      JwtValidators.createDefaultWithIssuer("https://auth.lab.idp"),
                      new JwtClaimValidator<List<String>>("aud", a -> a != null && a.contains("toko-api")),
                      new JwtClaimValidator<Object>("exp", e -> e != null)));
          }
          return d;
      }
  }
  EOF
  cat > $L/K2Chain.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.security.config.Customizer;
  import org.springframework.security.config.annotation.web.builders.HttpSecurity;
  import org.springframework.security.web.SecurityFilterChain;

  @Configuration
  class K2Chain {
      @Bean
      SecurityFilterChain k2(HttpSecurity http) throws Exception {
          return http.authorizeHttpRequests(a -> a.anyRequest().authenticated())
              .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
              .build();
      }
  }
  EOF
  UBAH=$(token 2 | cut -d. -f2); UBAH=$(echo "$T" | cut -d. -f1).$UBAH.$(echo "$T" | cut -d. -f3)
  coba() { printf '%-12s %s\n' "$1" "$(curl -s -o /dev/null -w '%{http_code}' -H "$(pakai $2)" localhost:$APP_PORT/api/v1/orders/101)"; }
  semua() {
    coba sah $(token 1); coba lewat-30dtk $(UMUR=-30 token 1); coba lewat-5mnt $(UMUR=-300 token 1)
    coba tanpa-exp $(TANPA_EXP=1 token 1); coba iss-salah $(ISS=https://jahat.example token 1)
    coba aud-salah $(AUD=gudang-api token 1); coba alg-none $(ALG=none token 1); coba diubah $UBAH
  }
  nyala; semua; mati
  nyala --latihan.ketat=true; semua; mati
  rm $L/*.java && rmdir $L
  ```
- **Hasil diharapkan:** Payload terbaca sebagai JSON tanpa kunci apa pun. Longgar: `200` untuk
  `sah`, `lewat-30dtk`, `tanpa-exp`, `iss-salah`, `aud-salah`; `401` untuk `lewat-5mnt`,
  `alg-none`, `diubah`. Ketat: hanya `sah` dan `lewat-30dtk` yang `200`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjuk baris yang menolak `tanpa-exp`.
