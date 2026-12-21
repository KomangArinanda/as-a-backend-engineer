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
- **Salah kaprah umum:** (1) "Maven dan Spring Boot itu hal yang sama."
  Maven membangun, Boot berjalan saat aplikasi hidup. (2) "`mvn package` selalu
  menghasilkan jar yang bisa dijalankan." Tanpa plugin Boot, jar tidak berisi
  dependency. (3) "Nama artifact starter web itu tetap." Nama bisa berubah antar
  versi Boot, jadi baca `pom.xml` hasil generate.
- **Pendalaman:** [S] menimpa versi library terkelola lewat property
  (`<nama-library.version>`). [B] memakai BOM tanpa parent (`import`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Di `pom.xml` hasil Initializr, dependency Boot tidak punya
  `<version>`. Siapa yang menentukan versinya? Apa yang terjadi bila blok
  `<parent>` dihapus?
- **Pertanyaan varian:** Tanpa `spring-boot-maven-plugin`, `mvn package` tetap
  sukses, tetapi `java -jar` pada hasilnya gagal. Kenapa?
- **Kriteria tuntas:** Versi dikelola dependency management milik parent. Tanpa
  parent, versi harus ditulis manual atau BOM diimpor, dan konfigurasi default
  hilang (build bisa gagal karena versi tidak ditemukan). Varian: jar biasa
  tidak berisi dependency dan tidak dikemas agar bisa dijalankan, plugin Boot
  melakukan `repackage` menjadi fat jar.
- **Jawaban keliru yang lazim:** "Maven mengambil versi terbaru otomatis."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Jika `package` selesai, apakah jar-nya
  hanya berisi kelas milikmu? Seberapa besar menurutmu, dan file apa saja di
  folder `target/`?
- **Perintah:**
  ```
  cd ~/labs/catalog-service
  ./mvnw -q clean package
  ls -lh target/*.jar*
  unzip -l target/catalog-service-*.jar | grep -c 'BOOT-INF/lib/'
  unzip -l target/catalog-service-*.jar | grep 'BOOT-INF/lib/' | head -5
  unzip -p target/catalog-service-*.jar META-INF/MANIFEST.MF | head -10
  ./mvnw -q help:effective-pom -Doutput=/tmp/effective-pom.xml
  grep -c '<dependency>' /tmp/effective-pom.xml
  ./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.address=127.0.0.1
  ```
- **Hasil diharapkan:** TODO(verify): belum dijalankan penuh. Diharapkan ada dua
  file: jar **puluhan MB** dan `*.jar.original` **jauh lebih kecil**. Jumlah
  entri `BOOT-INF/lib/` lebih dari 20. Manifest memuat `Main-Class` berisi
  launcher Spring Boot dan `Start-Class` berisi kelas aplikasimu. `effective-pom` jauh lebih panjang
  dari `pom.xml` aslimu (jumlah `<dependency>` jauh lebih banyak). `spring-boot:run` menjalankan
  aplikasi sampai kamu menekan `Ctrl+C`; log memuat baris server web start di port 8080.
  Build pertama di VPS 1 CPU bisa memakan beberapa menit.
- **Gerbang 2:** Jelaskan kenapa ada dua jar dengan ukuran berbeda, dan mana
  yang kamu kirim ke server.
