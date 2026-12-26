# K1. Library adalah project Maven biasa [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Library adalah project Maven yang hasilnya **jar biasa** untuk dipakai project
  lain. Ia punya GAV sendiri dan tidak punya `main` atau plugin pengemas aplikasi. Library
  hanya membawa kodenya sendiri. Dependency-nya dicatat di `pom` dan dibawa konsumen lewat
  transitive.
- **Mekanisme:** `./mvnw package` pada packaging `jar` (default) menghasilkan jar yang berisi
  kelas di path paket, misalnya `id/lab/greeting/Greeter.class`. Plugin Spring Boot
  (`repackage`) justru memindahkan kelas ke `BOOT-INF/classes`, jadi jar hasilnya tidak bisa
  dipakai sebagai dependency. Karena itu library **tidak memakai** plugin Boot.
- **Urutan:** compile, lalu jar. Aplikasi Boot menambah satu langkah, `repackage`: jar
  awal disimpan sebagai `*.jar.original`. `java -jar` pada jar library menjawab
  `no main manifest attribute`, dan itu wajar.
- **Kalau plugin Boot terbawa:** tanpa `main`, build gagal dengan `Unable to find main
  class`. Dengan `main`, build sukses tetapi konsumen gagal compile
  (`package ... does not exist`).
- **Analogi:** library itu komponen (mur dan baut) yang dijual terpisah. Aplikasi itu
  produk jadi. Produk jadi tidak bisa dipasang sebagai komponen di produk lain.
- **Contoh konkret:** `greeting-lib` dengan satu kelas `Greeter` dan satu method `greet`.
- **Salah kaprah umum:** (1) "Semua project Maven punya `main`." Library tidak. (2) "Fat jar
  lebih praktis dipakai sebagai library." Justru kelasnya tidak terbaca dan dependency
  bisa ganda. (3) "Wrapper hanya untuk aplikasi." Library juga memakainya.
- **Pendalaman:** [S] packaging lain (`pom`, `war`). [B] `maven.compiler.release` dibanding
  `source` dan `target`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `greeting-lib` mulai memakai sebuah library pengolah teks. Rekanmu
  menulis dependency itu di pom library dengan scope `provided`. Build library dan build
  `catalog-service` sukses, tetapi program gagal saat memanggil `greet`. Kenapa?
- **Pertanyaan varian:** `greeting-lib` mau dipakai program Java biasa yang tidak memakai
  Spring Boot sama sekali. Bisa atau tidak, dan apa yang membuatmu yakin?
- **Kriteria tuntas:** Scope `provided` berarti "dipakai saat compile, disediakan oleh
  lingkungan jalan", sehingga tidak diwariskan secara transitive. Jar library tidak membawa
  library itu, jadi konsumen tidak mendapatkannya (`NoClassDefFoundError`). Perbaikannya
  scope `compile` (bawaan). Varian: bisa, karena hasilnya jar biasa berisi kelas di akar
  dan pom-nya tidak meminta Spring Boot.
- **Jawaban keliru yang lazim:** "Jar library seharusnya membawa library itu di dalamnya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kamu menaruh berkas `src/main/resources/salam.txt` di
  library lalu `package`. Di path mana berkas itu berada di dalam jar?
- **Perintah:**
  ```
  mkdir -p ~/labs/greeting-lib/src/main/java/id/lab/greeting && cd ~/labs/greeting-lib
  cp -R ~/labs/catalog-service/.mvn ~/labs/catalog-service/mvnw .
  ```
  Buat `pom.xml` (ganti `<versi Java README>` dengan versi Java dari README):
  ```
  <project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>
    <groupId>id.lab</groupId>
    <artifactId>greeting-lib</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <properties>
      <maven.compiler.release><versi Java README></maven.compiler.release>
      <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>
  </project>
  ```
  Buat `src/main/java/id/lab/greeting/Greeter.java`:
  ```
  package id.lab.greeting;
  public final class Greeter {
      private Greeter() {}
      public static String greet(String name) { return "Halo, " + name + "!"; }
  }
  ```
  Lalu:
  ```
  mkdir -p src/main/resources && echo halo > src/main/resources/salam.txt
  ./mvnw -q clean package
  ls -l target/*.jar
  unzip -l target/greeting-lib-1.0.0-SNAPSHOT.jar | grep -E 'Greeter|salam'
  ```
- **Hasil diharapkan:** Satu jar kecil (kurang lebih 2 KB) di `target/`. `Greeter.class` berada di `id/lab/greeting/` langsung di akar jar, **bukan**
  di `BOOT-INF/classes`. `salam.txt` ada di akar jar: nama folder `src/main/resources` tidak ikut.
- **Gerbang 2:** Jelaskan kenapa jar ini jauh lebih kecil dari jar `catalog-service`, dan
  kenapa letak `Greeter.class` berbeda.
