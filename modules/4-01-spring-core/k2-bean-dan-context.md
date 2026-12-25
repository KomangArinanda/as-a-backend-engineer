# K2. Bean dan ApplicationContext: apa yang didaftarkan, dari mana, dan dipilih bagaimana [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Bean** adalah objek yang dibuat dan dipegang container. Wadah
  pemegangnya, `ApplicationContext`, bisa kamu bayangkan sebagai `Map` besar dari
  nama bean ke objeknya. Ada dua cara mendaftarkan bean. (1) Beri label
  stereotype di kelasmu: `@Component`, atau variannya `@Service`, `@Repository`,
  `@Controller`. Varian itu sama-sama `@Component`, bedanya hanya makna (dan
  `@Repository` menerjemahkan error database, bahan 4-03). (2) Untuk kelas yang
  bukan milikmu (tidak bisa diberi label), tulis **factory method** berlabel `@Bean`
  di kelas `@Configuration`: nama method jadi nama bean, nilai kembaliannya jadi
  bean.
- **Mekanisme:** **Component scan** memindai package dari kelas yang berlabel
  `@ComponentScan` (atau `@SpringBootApplication`) **ke bawah**. Kelas berlabel di
  luar package itu tidak ditemukan, tanpa error apa pun. Nama bean bawaan adalah nama
  kelas dengan huruf pertama kecil (`PengirimEmail` jadi `pengirimEmail`), atau
  nilai di anotasi (`@Component("email")`). Penyuntikan dicari **berdasar tipe**,
  bukan nama. Kalau ada dua kandidat untuk satu tipe, kamu harus memilih:
  `@Primary` menandai pilihan bawaan, `@Qualifier("sms")` memilih lewat nama di titik
  suntik. Atau minta semuanya: parameter `List<Pengirim>` berisi semua
  implementasi, dan `Map<String, Pengirim>` berisi semua dengan **nama bean sebagai
  kunci**. Itu Strategy dari 2-05 K1: tidak ada `if/else` untuk memilih
  implementasi, kuncinya diberi container.
- **Analogi:** `ApplicationContext` itu buku telepon kantor. Setiap bean punya
  nama dan tipe. Scan adalah petugas yang mencatat semua orang di gedung yang
  memakai tanda pengenal, tetapi hanya di lantai yang ia ditugaskan (package).
  Orang di gedung sebelah tidak tercatat, walau berseragam. Analogi ini berhenti
  di satu titik: buku telepon biasa tidak membuatkan orangnya.
- **Contoh konkret:** `Map<String, PengirimPesan>` di `LayananNotifikasi`: kunci
  `email` dan `sms` adalah nama bean. Menambah `PengirimWhatsapp` berlabel
  `@Component("whatsapp")` menambah satu kanal tanpa mengubah satu baris pun di
  layanan: terbuka untuk tambahan, tertutup untuk perubahan.
- **Salah kaprah umum:** (1) "Anotasi `@Component` saja cukup di mana pun." Hanya di
  bawah package scan. (2) "Penyuntikan berdasar nama variabel." Dasarnya tipe;
  nama hanya menjadi penengah terakhir saat kandidatnya lebih dari satu.
  (3) "`@Primary` dan `@Qualifier` sama saja." `@Primary` memutuskan di sisi
  pemasok, `@Qualifier` di sisi pemakai, dan yang terakhir menang.
- **Pendalaman:** [S] `@Bean` dengan parameter (dependensi antar `@Bean`), `@Profile`
  (4-02). [B] `@Lazy` dan `ObjectProvider`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu menambah `@RestController class LaporanController` di package
  `lab.idp.laporan`, sedangkan kelas utama aplikasi ada di `lab.idp.notifikasi`.
  Aplikasi start normal tanpa satu pun peringatan, tetapi `GET /laporan` menjawab 404.
  Apa penyebabnya, dan apa perbaikan yang tepat? Lalu: ada dua kelas yang
  mengimplementasikan `Pengirim`, dan satu kelas lain meminta satu `Pengirim`.
  Sebutkan tiga cara menyelesaikannya dan kapan memakai tiap cara.
- **Pertanyaan varian:** Kamu butuh memilih implementasi berdasarkan teks `"sms"`
  dari request. Kenapa `@Qualifier` tidak cocok, dan apa gantinya?
- **Kriteria tuntas:** Kelas berada di luar package scan jadi tidak terdaftar.
  Perbaikan: pindahkan ke bawah package kelas utama (bukan menambah `scanBasePackages`
  sebagai tambal sulam). Tiga cara: `@Primary` (ada pilihan bawaan yang masuk akal),
  `@Qualifier` (pemakai tertentu butuh yang spesifik), `Map` atau `List` (butuh
  semuanya atau memilih saat jalan). Varian: pilihan ditentukan data saat jalan, jadi
  pakai `Map<String, Pengirim>` dan cari berdasar kunci, bukan anotasi yang tetap
  saat kompilasi.
- **Jawaban keliru yang lazim:** "Tambahkan `@ComponentScan` di kelas itu." (Sering
  malah menduplikasi bean.) "Hapus salah satu implementasi." (Mengorbankan fitur.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Nama bean apa saja yang terdaftar? Apakah
  `KelasJauh` (berlabel `@Component`, tetapi di package lain) akan ada? Apa isi
  `Map` hasil suntikan, dan siapa yang menjadi `bawaan` saat tidak ada
  `@Qualifier`?
- **Perintah:**
  ```
  mkdir -p src/main/java/lab/idp/latihan/k2 src/main/java/lab/idp/latihan/k2luar
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k2luar/KelasJauh.java <<'EOF'
  package lab.idp.latihan.k2luar;

  import org.springframework.stereotype.Component;

  @Component
  public class KelasJauh {
  }
  EOF
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k2/K2.java <<'EOF'
  package lab.idp.latihan.k2;

  import java.util.List;
  import java.util.Map;
  import java.util.Arrays;
  import org.springframework.beans.factory.annotation.Qualifier;
  import org.springframework.context.annotation.AnnotationConfigApplicationContext;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.ComponentScan;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.context.annotation.Primary;
  import org.springframework.stereotype.Component;
  import org.springframework.stereotype.Service;

  @Configuration
  @ComponentScan
  public class K2 {

      @Bean
      String salam() { return "halo dari @Bean"; }

      public static void main(String[] args) {
          try (var ctx = new AnnotationConfigApplicationContext(K2.class)) {
              System.out.println("--- nama bean milik kita");
              Arrays.stream(ctx.getBeanDefinitionNames())
                  .filter(n -> !n.startsWith("org.springframework"))
                  .sorted().forEach(System.out::println);
              System.out.println("--- di luar package scan");
              System.out.println("KelasJauh terdaftar? " + ctx.containsBean("kelasJauh"));
              var s = ctx.getBean(Pemakai.class);
              System.out.println(s.info());
          }
      }
  }

  interface Pengirim { String nama(); }

  @Component
  @Primary
  class Email implements Pengirim { public String nama() { return "email"; } }

  @Component
  class Sms implements Pengirim { public String nama() { return "sms"; } }

  @Service
  class Pemakai {
      private final Pengirim bawaan;
      private final Pengirim khusus;
      private final Map<String, Pengirim> semua;
      private final List<Pengirim> daftar;

      Pemakai(Pengirim bawaan, @Qualifier("sms") Pengirim khusus,
              Map<String, Pengirim> semua, List<Pengirim> daftar) {
          this.bawaan = bawaan;
          this.khusus = khusus;
          this.semua = semua;
          this.daftar = daftar;
      }

      String info() {
          return "bawaan=" + bawaan.nama() + " khusus=" + khusus.nama()
              + " map=" + semua.keySet() + " list=" + daftar.size();
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jl lab.idp.latihan.k2.K2
  ```
- **Hasil diharapkan:**
  ```
  --- nama bean milik kita
  email
  k2
  pemakai
  salam
  sms
  --- di luar package scan
  KelasJauh terdaftar? false
  bawaan=email khusus=sms map=[email, sms] list=2
  ```
  Nama `email` dan `sms` berasal dari nama kelas `Email` dan `Sms` yang huruf
  pertamanya dikecilkan, dan `k2` adalah kelas konfigurasinya sendiri (ia juga bean).
  Kunci `Map` adalah nama bean. `KelasJauh` tidak terdaftar.
- **Gerbang 2:** Kalau mentee heran kenapa `KelasJauh` hilang tanpa error: itu
  pelajarannya. Minta ia memindahkan `KelasJauh` ke package `lab.idp.latihan.k2.dalam`
  (pindahkan berkasnya dan ubah baris `package`), kompilasi, lalu jalankan lagi. Hasilnya `true` dan nama `kelasJauh` muncul.
