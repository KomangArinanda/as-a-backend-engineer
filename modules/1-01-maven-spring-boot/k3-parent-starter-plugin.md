# K3. Parent, starter, dan plugin Spring Boot [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Spring Boot hadir di project lewat tiga potongan di `pom.xml`.
  (1) **`spring-boot-starter-parent`** sebagai `<parent>`: menyediakan *dependency
  management* (daftar versi library yang sudah teruji cocok) dan konfigurasi
  plugin default. (2) **Starter**: satu dependency yang membawa paket library
  untuk satu kebutuhan (web, actuator, test). (3) **`spring-boot-maven-plugin`**:
  mengubah jar biasa menjadi **executable (fat) jar** yang berisi semua dependency.
- **Mekanisme:** Karena parent mengelola versi, dependency Boot ditulis **tanpa
  `<version>`**. Property `java.version` diteruskan parent ke compiler Maven.
  Pada fase `package`, Maven membuat jar biasa berisi kelas project, lalu
  tujuan `repackage` dari plugin Boot membungkusnya bersama semua dependency
  (di `BOOT-INF/lib`) plus launcher, dan menyimpan jar asli sebagai `*.jar.original`.
  Server web (Tomcat) hanyalah dependency yang dibawa starter web, bukan sihir.
- **Dua cara menjalankan:** `./mvnw spring-boot:run` menjalankan dari kode sumber (untuk
  pengembangan). `java -jar target/<nama>.jar` menjalankan hasil kemasan (seperti di server).
- **Mengintip:** jar adalah file zip biasa. `BOOT-INF/classes/` berisi kodemu dan `BOOT-INF/lib/`
  berisi semua library. `./mvnw help:effective-pom` menampilkan `pom.xml` hasil gabungan setelah
  parent ikut dihitung.
- **Analogi:** parent adalah paket bahan dengan takaran yang sudah diuji
  cocok. Plugin Boot adalah kotak bekal yang mengemas semuanya jadi satu.
- **Contoh konkret:** `java -jar target/<artifact>.jar` langsung menjalankan
  aplikasi tanpa instalasi Tomcat terpisah.
- **Terverifikasi (dipakai halaman):** parent mengelola juga versi transitive (`dependency:tree
  -Dverbose` menampilkan `version managed from ...`). Tanpa blok plugin Boot, `package` tetap
  sukses, hasilnya jar beberapa KB dan `java -jar` berkata `no main manifest attribute`.
  Pengaturan goal `repackage` berasal dari parent. Fat jar memuat `jarmode-tools` yang tidak ada
  di pohon, sedangkan jar starter tidak ikut masuk `BOOT-INF/lib`.
- **Salah kaprah umum:** (1) "Maven dan Spring Boot itu hal yang sama."
  Maven membangun, Boot berjalan saat aplikasi hidup. (2) "`mvn package` selalu
  menghasilkan jar yang bisa dijalankan." Tanpa plugin Boot, jar tidak berisi
  dependency. (3) "Nama artifact starter web itu tetap." Nama bisa berubah antar
  versi Boot, jadi baca `pom.xml` hasil generate.
- **Pendalaman:** [S] menimpa versi library terkelola lewat property
  (`<nama-library.version>`). [B] memakai BOM tanpa parent (`import`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu menyalin dependency dari project lama ke project berparent Spring Boot yang
  lebih baru, lengkap dengan `<version>`-nya. Build sukses. Apa yang kamu khawatirkan, dan apa
  yang kamu ubah?
- **Pertanyaan varian:** Kamu menambah satu starter. Prediksikan perubahan pada `pom.xml`,
  pohon dependency, isi `BOOT-INF/lib`, dan ukuran jar. Kenapa besarnya perubahan berbeda?
- **Kriteria tuntas:** Versi yang ditulis sendiri mengalahkan versi yang dikelola parent, jadi library itu
  tertinggal dan bisa tidak cocok dengan library lain yang ikut naik. Hapus `<version>` supaya
  mengikuti parent, lalu periksa dengan `dependency:tree`. Varian: `pom.xml` bertambah satu
  blok, pohon dan `lib` bertambah beberapa library transitive, jar membesar sebanding isinya.
- **Jawaban keliru yang lazim:** "Maven mengambil versi terbaru otomatis."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di dalam jar, library mana yang menurutmu paling besar,
  dan kenapa?
- **Perintah:**
  ```
  cd ~/labs/catalog-service
  ./mvnw -q clean package
  ls -lh target/*.jar*
  unzip -l target/catalog-service-*.jar | grep -c 'BOOT-INF/lib/'
  unzip -l target/catalog-service-*.jar | grep 'BOOT-INF/lib/.*jar' | sort -rn | head -5
  unzip -p target/catalog-service-*.jar META-INF/MANIFEST.MF | head -10
  ./mvnw -q help:effective-pom -Doutput=/tmp/effective-pom.xml
  grep -c '<dependency>' /tmp/effective-pom.xml
  ./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.address=127.0.0.1
  ```
- **Hasil diharapkan:** (Terverifikasi di mesin uji, kecuali port bawaan 8080.) Dua berkas:
  jar sekitar 22 MB dan `*.jar.original` beberapa KB. `grep -c 'BOOT-INF/lib/'` 43
  di mesin uji: 42 berkas `.jar` ditambah 1 baris foldernya (bertambah kalau kamu menambah
  starter). Urutan ukuran dipimpin `tomcat-embed-core`, lalu `spring-web` dan `spring-core`.
  Saat test jalan, `-q` tetap menampilkan log Spring dan `WARNING` panjang soal Mockito atau
  Java agent: **beri tahu mentee sebelum menjalankan** bahwa itu wajar dan bukan kegagalan. Manifest memuat `Main-Class` berisi `JarLauncher` dan `Start-Class`
  berisi kelas aplikasimu. `effective-pom` ribuan baris. `spring-boot:run` menjalankan aplikasi
  sampai `Ctrl+C`, log memuat `Tomcat started on port`.
  Build pertama di VPS 1 CPU bisa memakan beberapa menit.
- **Gerbang 2:** Bandingkan baris `:compile` dan `:runtime` di pohonmu dengan isi
  `BOOT-INF/lib`. Cari satu nama yang hanya ada di salah satunya, lalu tebak alasannya.
