# K4. Spring Boot: dari satu anotasi ke aplikasi yang jalan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Spring (framework) hanya container. **Spring Boot** menyusunnya jadi
  aplikasi siap jalan. Satu anotasi, `@SpringBootApplication`, adalah gabungan tiga:
  `@SpringBootConfiguration` (kelas ini sendiri sebuah `@Configuration`),
  `@ComponentScan` (pindai package kelas ini ke bawah, K2), dan
  `@EnableAutoConfiguration` (pasang bean bawaan yang kamu butuhkan, menurut
  isi classpath). **Starter** (1-01) adalah satu dependency yang menarik banyak
  dependency lain: `spring-boot-starter-webmvc` menarik Spring MVC, Jackson untuk JSON,
  dan Tomcat sebagai **server tertanam**, jadi `java -jar` saja cukup, tanpa server
  terpisah.
- **Mekanisme:** **Auto-configuration** adalah kumpulan kelas `@Configuration` milik
  Boot, terdaftar di berkas `META-INF/spring/org.springframework.boot.autoconfigure.
  AutoConfiguration.imports` di dalam jar. Tiap bean bawaan dijaga **kondisi**:
  `@ConditionalOnClass` (library ada di classpath?), `@ConditionalOnProperty`, dan
  yang terpenting `@ConditionalOnMissingBean`: "pasang ini **kalau kamu belum
  punya**". Karena itu bean bawaan bisa digantikan: definisikan bean bertipe sama,
  dan versi Boot mundur. Keputusan itu bisa dilihat. Jalankan dengan `--debug`
  (setara properti `debug=true`) dan Boot mencetak **conditions evaluation report**:
  `Positive matches` (dipasang, beserta alasannya), `Negative matches` (tidak
  dipasang, beserta alasannya). Di seri Boot yang dipakai modul ini, auto-configuration
  tersebar per teknologi (`spring-boot-jackson`, `spring-boot-tomcat`, dan seterusnya),
  dan starter webnya bernama `spring-boot-starter-webmvc`. Nama lama
  `spring-boot-starter-web` masih ada tetapi ditandai usang. Jackson-nya
  versi 3, jadi paketnya `tools.jackson`, bukan `com.fasterxml.jackson` seperti di
  banyak tutorial.
- **Analogi:** Starter itu paket bahan dari toko meal-kit, auto-configuration chef
  yang memasak otomatis dari bahan yang ada di lemari (classpath), tetapi mundur kalau
  kamu sudah menyiapkan hidangannya sendiri. Analogi ini berhenti di satu titik: chef
  tidak memberi tahu apa yang ia pasang kecuali kamu memintanya (`--debug`).
- **Contoh konkret:** Menyalakan `--debug` lalu mencari `jacksonJsonMapper`. Kamu melihat
  Boot memasangnya karena tidak menemukan bean `JsonMapper`. Setelah kamu membuat
  bean `JsonMapper` sendiri, laporan menunjukkan Boot **tidak** memasangnya, dengan
  nama beanmu disebut.
- **Salah kaprah umum:** (1) "Boot itu sihir." Ia kumpulan `@Configuration` bersyarat
  yang bisa dibaca. (2) "Bean sendiri akan bentrok dengan bawaan." Biasanya
  bawaan mundur. (3) "Mengganti bean bawaan itu hal kecil." Bean pengganti
  membawa semua konfigurasi Boot ke dirimu: membuat `JsonMapper` polos berarti
  kehilangan pengaturan bawaan Boot. Lebih sering lebih aman mengubah lewat
  properti atau customizer. (4) "Server perlu dipasang terpisah." Tomcat ada di dalam jar.
- **Pendalaman:** [S] `@SpringBootApplication(exclude = ...)`, `spring.autoconfigure.
  exclude`. [B] Membuat starter sendiri.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasimu tiba-tiba mengembalikan JSON dengan format yang berbeda
  dari rekanmu, padahal kodenya sama. Rekan itu menambah satu `@Bean` bertipe
  `JsonMapper`. Jelaskan apa yang terjadi di dalam Boot, dan bagaimana kamu
  membuktikannya tanpa membaca kode rekanmu.
- **Pertanyaan varian:** Kamu menghapus starter `webmvc` dari `pom.xml`. Apa yang
  terjadi pada `@RestController` dan servernya, dan kenapa aplikasinya tidak
  "rusak" dengan error?
- **Kriteria tuntas:** Auto-configuration Jackson bersyarat `@ConditionalOnMissingBean`
  untuk `JsonMapper`: begitu ada bean buatan sendiri, bawaan Boot mundur. Bukti: jalankan
  dengan `--debug`, baca Negative matches (`found beans ... <nama bean>`). Varian: tanpa
  starter, kelas Tomcat dan MVC hilang dari classpath, jadi `@ConditionalOnClass`
  gagal dan auto-configuration terkait tidak dipasang. Aplikasi hanya jadi proses
  biasa yang start lalu selesai, tanpa server.
- **Jawaban keliru yang lazim:** "Boot menimpa beanku." (Terbalik: ia mundur.) "Cek
  `application.properties`." (Properti tidak menjelaskan keputusan bean.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di log, mana yang lebih dulu: "Tomcat started"
  atau "Started NotifikasiApplication"? Apa yang Boot katakan tentang `jacksonJsonMapper`
  di laporan kondisi? Setelah kamu mendefinisikan `JsonMapper` sendiri, apa yang berubah
  di laporan itu?
- **Perintah:**
  ```
  cat > src/main/java/lab/idp/notifikasi/HaloController.java <<'EOF'
  package lab.idp.notifikasi;

  import org.springframework.web.bind.annotation.GetMapping;
  import org.springframework.web.bind.annotation.RestController;

  @RestController
  public class HaloController {

      @GetMapping("/halo")
      public String halo() {
          return "halo dari Spring";
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests package
  java -jar target/notifikasi-*-SNAPSHOT.jar --server.port=58010 --debug > run.log 2>&1 &
  echo $! > run.pid
  sleep 6
  curl -s localhost:58010/halo; echo
  grep -E 'Tomcat (initialized|started)|Started ' run.log | cut -c1-200
  grep -A1 'JacksonAutoConfiguration#jacksonJsonMapper' run.log
  kill $(cat run.pid); sleep 3
  grep -iE 'graceful' run.log | cut -c1-200
  javap -v -cp "$(cat cp.txt)" org.springframework.boot.autoconfigure.SpringBootApplication | grep -E '^ +org\.springframework\.(boot|context)\.'
  ./mvnw dependency:tree | grep -E 'starter|tomcat-embed-core'
  ```
  Sekarang ganti bean bawaan dengan beanmu sendiri, lalu ulangi pembacaan laporan:
  ```
  cat > src/main/java/lab/idp/notifikasi/KonfigurasiJson.java <<'EOF'
  package lab.idp.notifikasi;

  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import tools.jackson.databind.json.JsonMapper;

  @Configuration
  public class KonfigurasiJson {

      @Bean
      public JsonMapper jsonMapperSaya() {
          return JsonMapper.builder().build();
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests package
  java -jar target/notifikasi-*-SNAPSHOT.jar --server.port=58010 --debug > run.log 2>&1 &
  echo $! > run.pid
  sleep 6
  grep -A2 'JacksonAutoConfiguration#jacksonJsonMapper' run.log | cut -c1-230
  kill $(cat run.pid); sleep 3
  rm src/main/java/lab/idp/notifikasi/KonfigurasiJson.java
  ```
- **Hasil diharapkan:** `halo dari Spring`. Baris `Tomcat initialized with port 58010`,
  `Tomcat started on port 58010`, lalu `Started NotifikasiApplication in ... seconds`
  (angka detik berbeda di tiap mesin). Laporan:
  `jacksonJsonMapper matched` dengan alasan `@ConditionalOnMissingBean ... did not find any
  beans`. Dua baris `graceful` (`Commencing graceful shutdown`, `Graceful shutdown complete`).
  `javap` mencetak tiga baris: `SpringBootConfiguration`, `EnableAutoConfiguration`, dan
  `ComponentScan`. `dependency:tree` memuat `spring-boot-starter-webmvc`,
  `spring-boot-starter-tomcat`, dan `tomcat-embed-core` (starter bertanda `test` di bawahnya
  boleh diabaikan, itu bawaan Initializr). Setelah `JsonMapper` buatanmu
  ada, entri `jacksonJsonMapper` berubah jadi `Did not match` dengan `found beans of type
  ... jsonMapperSaya`. Hapus `KonfigurasiJson` di akhir (perintah `rm` terakhir) supaya
  lab tidak membawa pengganti ini.
- **Gerbang 2:** Kalau mentee menyangka bean bawaan "bentrok": tunjukkan bahwa tidak
  ada error, hanya satu bean `JsonMapper` di konteks. Ingatkan bahwa ini hanya
  contoh membaca keputusan Boot, bukan anjuran mengganti `JsonMapper`.
