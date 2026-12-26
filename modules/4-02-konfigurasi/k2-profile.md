# K2. Profile: konfigurasi per lingkungan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Profile** adalah nama lingkungan (`staging`, `prod`). Saat profile aktif,
  Spring memuat `application-<profile>.yml` **sesudah** `application.yml`, dan nilai di
  berkas profile menimpa nilai dasar. Kunci yang tidak ditulis di berkas profile
  **diwarisi** dari berkas dasar. Satu jar yang sama bisa berjalan di semua lingkungan,
  hanya profile aktifnya yang berbeda. Profile juga bisa memasang atau melepas bean
  lewat `@Profile`.
- **Mekanisme:** Tiga cara mengaktifkan, dari yang menang: argumen
  `--spring.profiles.active=prod`, variabel lingkungan `SPRING_PROFILES_ACTIVE=prod`,
  lalu `spring.profiles.active` di `application.yml`. Boleh lebih dari satu
  (`staging,prod`): yang terakhir menang untuk kunci yang sama. Berkas profile tidak
  boleh memuat `spring.profiles.active` sendiri (Spring menolaknya dengan
  `InvalidConfigDataPropertyException`). `@Profile("prod")` pada kelas membuat bean
  hanya ada di prod. `@Profile("!prod")` berarti semua profile kecuali prod.
  **Jebakan: profile yang salah aktif.** Nama profile yang tidak punya berkasnya, seperti
  `prd`, **tidak error**. Spring mencatat bahwa profile `prd` aktif lalu memakai nilai
  dasar. Kalau nilai dasarmu adalah alamat laptop atau staging, aplikasi produksi
  berjalan memakai alamat itu. Dua penangkal: jangan taruh nilai spesifik-lingkungan di
  berkas dasar (biarkan kosong dan wajibkan lewat validasi, K3), dan baca baris log
  `The following 1 profile is active` setiap rilis.
- **Analogi:** Seragam kerja dengan lapisan: seragam dasar yang sama untuk semua,
  lalu rompi lokasi (staging, prod) yang menimpa bagian tertentu. Analogi ini berhenti
  di satu titik: kalau kamu salah menulis nama rompi, tidak ada rompi yang dipasang, dan
  tidak ada yang menegur.
- **Contoh konkret:** `application.yml` menetapkan `timeout-ms: 5000`. `application-prod.yml`
  hanya menimpa `timeout-ms: 3000` dan `base-url`. Di staging, timeout tetap 5000
  karena diwarisi, dan hanya `base-url` yang diganti.
- **Salah kaprah umum:** (1) "Berkas profile menggantikan berkas dasar." Ia hanya
  menimpa kunci yang ia tulis. (2) "Salah nama profile akan error." Tidak, ia diam.
  (3) "Profile itu untuk menyimpan secret per lingkungan." Berkas profile ikut di jar dan di
  Git. Secret tidak boleh di sana (K4). (4) "Profile default aman untuk produksi."
  Tanpa profile aktif, Spring memakai profile bernama `default`: berkas dasar, ditambah `application-default.yml` kalau ada. Berkas itu tidak dimuat lagi saat profile lain aktif.
- **Pendalaman:** [S] `spring.profiles.group` untuk menggabungkan beberapa profile.
  TODO(verify): belum dijalankan di modul ini.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `application.yml` berisi `app.ekspor.batas: 50` dan `app.ekspor.folder: /tmp/ekspor`.
  `application-uat.yml` hanya berisi `batas: 500`. `application-malam.yml` berisi `batas: 2000`
  dan `folder: /data/malam`. Server menyetel `SPRING_PROFILES_ACTIVE=malam`, dan perintahnya
  memakai `--spring.profiles.active=uat,malam`. Berapa `batas` dan `folder`? Bagaimana kalau
  urutannya `malam,uat`?
- **Pertanyaan varian:** `application.yml` berisi alamat penyedia asli, `application-default.yml` alamat tiruan.
  Di laptop, rekanmu menambah `--spring.profiles.active=rinci` (tidak ada `application-rinci.yml`)
  hanya untuk menyalakan sebuah bean ber-`@Profile`. Ke alamat mana request laptopnya sekarang pergi?
- **Kriteria tuntas:** Argumen menang atas variabel lingkungan, jadi daftar profile diambil dari argumen.
  `uat,malam`: `batas` 2000, `folder` `/data/malam`. `malam,uat`: `batas` 500 (uat terakhir),
  `folder` tetap `/data/malam` karena uat tidak menulisnya. Varian: ke alamat asli. Profile
  `rinci` aktif walau tanpa berkas, jadi `application-default.yml` tidak dimuat dan yang tersisa
  nilai dasar. Laptop itu kini memanggil layanan sungguhan.
- **Jawaban keliru yang lazim:** "Variabel lingkungan dan argumen digabung." "Hanya berkas profile terakhir yang dimuat."
  "Berkas default selalu dimuat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk tanpa profile, `staging`, `prod`, dan `prd`:
  nilai `app.salam`, `base-url`, dan `timeout-ms` yang mana? Dari mana `timeout-ms`
  milik staging? Bean mana yang dibuat? Mana yang menang: variabel lingkungan atau argumen?
- **Perintah:**
  ```
  mkdir -p src/main/java/lab/idp/latihan/k2
  ```
  ```
  cat > src/main/resources/application-staging.yml <<'EOF'
  app:
    salam: dari-staging
    payment-gateway:
      base-url: https://staging-api.payment.id
  EOF
  ```
  ```
  cat > src/main/resources/application-prod.yml <<'EOF'
  app:
    salam: dari-prod
    payment-gateway:
      base-url: https://api.payment.id
      timeout-ms: 3000
  EOF
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k2/K2.java <<'EOF'
  package lab.idp.latihan.k2;

  import java.util.Arrays;
  import org.springframework.boot.Banner;
  import org.springframework.boot.WebApplicationType;
  import org.springframework.boot.builder.SpringApplicationBuilder;
  import org.springframework.context.ConfigurableApplicationContext;
  import org.springframework.context.annotation.Profile;
  import org.springframework.core.env.Environment;
  import org.springframework.stereotype.Component;

  public class K2 {

      @Component
      @Profile("prod")
      static class PeringatanProd {
          PeringatanProd() { System.out.println("BEAN: PeringatanProd dibuat (hanya di profile prod)"); }
      }

      @Component
      @Profile("!prod")
      static class SantaiNonProd {
          SantaiNonProd() { System.out.println("BEAN: SantaiNonProd dibuat (semua profile kecuali prod)"); }
      }

      public static void main(String[] args) {
          ConfigurableApplicationContext ctx = new SpringApplicationBuilder(K2.class, PeringatanProd.class, SantaiNonProd.class)
              .web(WebApplicationType.NONE)
              .bannerMode(Banner.Mode.OFF)
              .logStartupInfo(false)
              .run(args);
          Environment env = ctx.getEnvironment();
          System.out.println("profile aktif = " + Arrays.toString(env.getActiveProfiles()));
          for (String kunci : new String[] {"app.salam", "app.payment-gateway.base-url", "app.payment-gateway.timeout-ms"}) {
              System.out.println(kunci + " = " + env.getProperty(kunci));
          }
          ctx.close();
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jl lab.idp.latihan.k2.K2
  jl lab.idp.latihan.k2.K2 --spring.profiles.active=staging
  jl lab.idp.latihan.k2.K2 --spring.profiles.active=prod
  jl lab.idp.latihan.k2.K2 --spring.profiles.active=prd
  SPRING_PROFILES_ACTIVE=staging jl lab.idp.latihan.k2.K2 | sed -n 2p
  SPRING_PROFILES_ACTIVE=staging jl lab.idp.latihan.k2.K2 --spring.profiles.active=prod | sed -n 2p
  ```
- **Hasil diharapkan:** Empat percobaan pertama:
  ```
  == tanpa profile
  BEAN: SantaiNonProd dibuat (semua profile kecuali prod)
  profile aktif = []
  app.salam = dari-yaml
  app.payment-gateway.base-url = https://dev.payment.local
  app.payment-gateway.timeout-ms = 5000
  == staging
  BEAN: SantaiNonProd dibuat (semua profile kecuali prod)
  profile aktif = [staging]
  app.salam = dari-staging
  app.payment-gateway.base-url = https://staging-api.payment.id
  app.payment-gateway.timeout-ms = 5000
  == prod
  BEAN: PeringatanProd dibuat (hanya di profile prod)
  profile aktif = [prod]
  app.salam = dari-prod
  app.payment-gateway.base-url = https://api.payment.id
  app.payment-gateway.timeout-ms = 3000
  == prd (salah ketik)
  BEAN: SantaiNonProd dibuat (semua profile kecuali prod)
  profile aktif = [prd]
  app.salam = dari-yaml
  app.payment-gateway.base-url = https://dev.payment.local
  app.payment-gateway.timeout-ms = 5000
  ```
  Dua percobaan terakhir: `profile aktif = [staging]`, lalu `profile aktif = [prod]`
  (argumen mengalahkan variabel lingkungan, sama seperti di K1). Perhatikan kasus `prd`:
  `profile aktif = [prd]`, tetapi semua nilai kembali ke berkas dasar. Tidak ada error.
- **Gerbang 2:** Kalau mentee heran `prd` tidak ditolak: minta ia menjawab "berkas apa yang
  dimuat untuk `prd`?" Kalau ia mengira berkas profile menggantikan yang dasar: tunjuk
  `timeout-ms` di staging (5000, diwarisi).
