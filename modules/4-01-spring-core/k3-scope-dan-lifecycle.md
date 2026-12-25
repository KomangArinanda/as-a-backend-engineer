# K3. Scope dan lifecycle: berapa objek, sampai kapan hidup, dan siapa yang membungkusnya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Scope** menjawab "berapa objek dibuat". Bawaannya **singleton**: satu
  objek per bean untuk seluruh aplikasi, dipakai semua request, termasuk yang jalan
  bersamaan (2-05 K4). Artinya **field di bean singleton adalah memori bersama**.
  Menyimpan data per request di field (mis. "pengguna aktif") membuat data tertukar
  antar request, bug yang tidak muncul di tes satu pengguna. Scope **prototype**
  membuat objek baru setiap kali diminta. **Lifecycle** menjawab "kapan lahir dan
  mati": container membuat bean saat start, memanggil method berlabel
  `@PostConstruct` sesudah dependensinya terisi (tempat inisialisasi), dan
  `@PreDestroy` sebelum bean dibuang saat aplikasi berhenti (tempat membersihkan).
- **Mekanisme:** Saat start: konstruktor, lalu `@PostConstruct`, dari bean yang
  paling dalam dulu (yang dibutuhkan harus siap lebih dulu). Saat berhenti: kebalikannya,
  `@PreDestroy` bean yang tergantung dibuang lebih dulu. Di Spring Boot, saat menerima
  sinyal berhenti (`SIGTERM`, `kill` biasa), **graceful shutdown** bawaan menutup
  server agar tidak menerima request baru, menunggu request yang sedang jalan selesai
  (ada batas waktu, TODO(verify): nilai bawaan), baru konteks ditutup dan
  `@PreDestroy` jalan. `kill -9` melewati semuanya. Satu jebakan prototype:
  kalau bean prototype disuntik ke singleton, suntikan terjadi **sekali** saat
  singleton dibuat, jadi singleton itu tetap memegang satu salinan selamanya.
  Kamu juga akan menemukan bahwa kelas `@Configuration` yang punya method `@Bean`
  **tidak berjalan sebagai kelas aslinya**: Spring membuat subkelas
  yang membungkusnya (CGLIB) supaya memanggil method `@Bean` dua kali tetap
  menghasilkan satu bean. Itu proxy dari 2-02 K7, bukan pengecualian.
- **Analogi:** Singleton itu papan tulis di ruang rapat: semua orang menulis di
  papan yang sama. Aman untuk aturan yang tidak berubah, berbahaya kalau dipakai
  sebagai catatan pribadi. Lifecycle seperti buka dan tutup toko: `@PostConstruct`
  menyalakan lampu dan kasir sebelum pembeli masuk, `@PreDestroy` mematikan
  setelah pembeli terakhir keluar. Analogi ini berhenti di satu titik: papan tulis
  kantor bisa dihapus kapan saja, state bean singleton hidup sampai aplikasi mati.
- **Contoh konkret:** Hands-on: `Penghitung` dipanggil lewat satu referensi, dilihat
  lewat referensi lain, dan hasilnya sama. Dua bean `Gudang` dan `Kasir`: urutan
  nyala dan matinya terbalik.
- **Salah kaprah umum:** (1) "Satu request, satu objek service." Singleton: satu
  objek untuk semua request. (2) "`synchronized` memperbaiki state bersama." Ia
  membuat request mengantre dan tetap menaruh data di tempat yang salah.
  (3) "`@PreDestroy` selalu jalan." Tidak di `kill -9` atau crash.
  (4) "Prototype menyelesaikan masalah state." Prototype yang disuntik ke singleton
  tetap satu salinan (Break-it membuktikannya).
- **Pendalaman:** [S] `@RequestScope` dan scope web lain, `spring.lifecycle.
  timeout-per-shutdown-phase`. [B] `InitializingBean`, `SmartLifecycle`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah `@Service` punya field `String penggunaAktif` yang diisi di
  awal method dan dibaca di akhir method. Di laptop tes berhasil, di produksi
  kadang pengguna A menerima data pengguna B. Jelaskan mekanismenya, dan sebut
  dua perbaikan yang tampak benar tetapi salah, beserta alasannya.
- **Pertanyaan varian:** Kamu perlu menyimpan "waktu mulai" yang berbeda per request.
  Di mana menaruhnya, dan kalau memang butuh objek baru tiap request, bagaimana
  caranya tanpa merusak singleton?
- **Kriteria tuntas:** Bean singleton dipakai banyak thread, jadi field itu satu
  tempat bersama, ditulis dan dibaca bergantian oleh request berbeda (race
  condition). Salah: `synchronized` (request mengantre, performa jatuh, state masih
  di tempat salah) dan scope prototype (disuntik sekali ke singleton, tetap satu
  objek). Benar: pindahkan state ke parameter dan variabel lokal. Varian: variabel
  lokal, atau kalau perlu objek per request pakai `ObjectProvider` atau scope web
  (`@RequestScope`), bukan field di singleton.
- **Jawaban keliru yang lazim:** "Tambahkan `volatile`." (Tidak membuat dua nilai
  menjadi satu per request.) "Pakai `ThreadLocal`." (Bisa, tetapi memakai alat berat
  untuk masalah yang selesai dengan variabel lokal.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Mana yang lebih dulu, `@PostConstruct` `Gudang`
  atau konstruktor `Kasir`, dan kenapa? Saat konteks ditutup, siapa yang dibuang
  duluan? `s2` tidak pernah dipanggil, jadi berapa nilai `n` yang ia lihat? Dan
  nama kelas apa yang dipegang bean `@Configuration`, dibandingkan bean `@Component`?
- **Perintah:**
  ```
  mkdir -p src/main/java/lab/idp/latihan/k3
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k3/K3.java <<'EOF'
  package lab.idp.latihan.k3;

  import jakarta.annotation.PostConstruct;
  import jakarta.annotation.PreDestroy;
  import org.springframework.beans.factory.config.ConfigurableBeanFactory;
  import org.springframework.context.annotation.AnnotationConfigApplicationContext;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.ComponentScan;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.context.annotation.Scope;
  import org.springframework.stereotype.Component;

  @Configuration
  @ComponentScan
  public class K3 {

      @Bean
      String salam() { return "halo"; }

      public static void main(String[] args) throws Exception {
          var ctx = new AnnotationConfigApplicationContext(K3.class);
          System.out.println("--- konteks siap");
          var s1 = ctx.getBean(Penghitung.class);
          var s2 = ctx.getBean(Penghitung.class);
          System.out.println("singleton sama? " + (s1 == s2));
          s1.tambah();
          s1.tambah();
          System.out.println("s2 melihat n = " + s2.n + " (s2 tidak pernah dipanggil)");
          var p1 = ctx.getBean(Sekali.class);
          var p2 = ctx.getBean(Sekali.class);
          System.out.println("prototype sama? " + (p1 == p2));
          System.out.println("kelas @Configuration: " + ctx.getBean(K3.class).getClass().getName());
          System.out.println("kelas @Component   : " + s1.getClass().getName());
          System.out.println("--- tutup konteks");
          ctx.close();
      }
  }

  @Component
  class Penghitung {
      int n;
      void tambah() { n++; }
  }

  @Component
  @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
  class Sekali {
      Sekali() { System.out.println("dibuat: Sekali"); }
  }

  @Component
  class Gudang {
      Gudang() { System.out.println("1 konstruktor Gudang"); }
      @PostConstruct void buka() { System.out.println("2 @PostConstruct Gudang"); }
      @PreDestroy void tutup() { System.out.println("@PreDestroy Gudang"); }
  }

  @Component
  class Kasir {
      private final Gudang gudang;
      Kasir(Gudang gudang) { this.gudang = gudang; System.out.println("3 konstruktor Kasir"); }
      @PostConstruct void buka() { System.out.println("4 @PostConstruct Kasir"); }
      @PreDestroy void tutup() { System.out.println("@PreDestroy Kasir"); }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jl lab.idp.latihan.k3.K3
  ```
- **Hasil diharapkan:**
  ```
  1 konstruktor Gudang
  2 @PostConstruct Gudang
  3 konstruktor Kasir
  4 @PostConstruct Kasir
  --- konteks siap
  singleton sama? true
  s2 melihat n = 2 (s2 tidak pernah dipanggil)
  dibuat: Sekali
  dibuat: Sekali
  prototype sama? false
  kelas @Configuration: lab.idp.latihan.k3.K3$$SpringCGLIB$$0
  kelas @Component   : lab.idp.latihan.k3.Penghitung
  --- tutup konteks
  @PreDestroy Kasir
  @PreDestroy Gudang
  ```
  `Gudang` selesai disiapkan sebelum `Kasir` karena `Kasir` memintanya, dan dibuang
  sesudah `Kasir`. `s2` melihat `n = 2` walau tidak dipanggil: satu objek, satu
  memori. Dua panggilan `getBean(Sekali)` membuat dua objek. Bean `@Configuration`
  bernama `K3$$SpringCGLIB$$0`: subkelas buatan Spring, **bukan** `K3` (kelas `Penghitung`
  tidak dibungkus). Coba hapus method `salam()` lalu jalankan lagi: nama berubah
  menjadi `K3` polos, karena tanpa method `@Bean` tidak ada yang perlu dijaga.
- **Gerbang 2:** Kalau mentee mengira konfigurasi kelasnya di-`new` biasa:
  minta ia membaca nama kelas lagi dan menghubungkannya ke proxy 2-02 K7 (subkelas
  karena tidak ada interface). Jangan membahas self-invocation sekarang, itu 4-08.
