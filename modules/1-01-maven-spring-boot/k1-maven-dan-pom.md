# K1. Maven, pom.xml, dan Maven Wrapper [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Maven adalah alat build yang membaca `pom.xml` (deskripsi project)
  lalu mengunduh dependency, mengompilasi, menguji, dan mengemas kode menjadi
  artifact. `pom.xml` adalah **sumber** yang dikelola Git. `target/` dan
  `~/.m2` adalah **hasil** dan **cache** yang bisa dibuat ulang. Identitas project
  adalah koordinat GAV: `groupId`, `artifactId`, `version`. Arti angka versi dan
  `-SNAPSHOT` dibahas di K2.
- **Mekanisme:** Maven memakai *convention over configuration*: kode di
  `src/main/java`, resource di `src/main/resources`, test di `src/test/java`,
  hasil build di `target/`. Karena konvensi ini, `pom.xml` cukup menulis
  yang berbeda dari default. **Maven Wrapper** (`mvnw`, folder `.mvn/`) menyimpan
  versi Maven yang dipakai project dan mengunduhnya sendiri saat pertama dijalankan.
- **Analogi:** `pom.xml` adalah resep, Maven adalah koki yang hafal urutan
  memasak. Wrapper adalah catatan "pakai kompor merek ini", supaya hasil masakan
  sama di dapur siapa pun.
- **Contoh konkret:** `./mvnw -v` di mesin yang belum punya Maven tetap jalan,
  karena wrapper mengunduh Maven yang diminta project.
- **Salah kaprah umum:** (1) "Maven itu tempat menyimpan library." Itu hanya
  sebagian tugasnya. (2) "Maven dari package manager OS (`apt`, `brew`) dan `mvnw` sama saja."
  Versi dari package manager ditentukan OS, versi `mvnw` ditentukan project.
  (3) "`target/` perlu di-commit." Itu hasil build, bukan sumber.
- **Pendalaman:** [S] isi `.mvn/wrapper/maven-wrapper.properties`.
  [B] `settings.xml` dan mirror repository.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu menghapus folder `target/` dan `~/.m2`. Yang tersisa
  hanya kode dan `pom.xml`. Apakah project masih bisa dibangun? Apa yang
  Maven butuhkan untuk itu, dan kenapa dua folder itu boleh dihapus?
- **Pertanyaan varian:** Dua developer memakai versi Maven berbeda dan hasil
  build mereka berbeda. Apa yang menyebabkannya, dan fitur apa yang mencegahnya?
- **Kriteria tuntas:** Menyebut bahwa `pom.xml` mendeskripsikan project dan
  dependency, Maven mengunduh ulang dari repository dan membuat ulang `target/`
  (butuh akses internet), serta `target/` dan `.m2` adalah hasil atau cache.
  Untuk varian: versi alat build ikut menentukan hasil, wrapper mengunci versinya.
- **Jawaban keliru yang lazim:** "Tidak bisa, library-nya hilang dari komputer"
  (lupa bahwa library diunduh dari repository, bukan milik project).

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Project Spring Boot baru akan punya file
  dan folder apa saja? Mana yang berisi kode, mana yang berisi konfigurasi build?
  Dan komputermu belum punya Maven: apakah `./mvnw -v` akan gagal?
- **Perintah:**
  Pasang JDK sesuai README bila `java -version` belum sesuai:
  - Linux/VPS: `sudo apt update && sudo apt install -y <paket JDK headless sesuai README> unzip curl`
  - macOS: `brew install --cask temurin@<versi Java README>` (TODO(verify): nama cask)
  - Windows: pakai WSL2, lalu ikuti langkah Linux.
  ```
  java -version
  mkdir -p ~/labs && cd ~/labs
  curl -s https://start.spring.io/starter.zip \
    -d type=maven-project -d language=java -d javaVersion=<versi Java README> \
    -d groupId=id.lab -d artifactId=catalog-service -d name=catalog-service \
    -d dependencies=web,actuator -o catalog-service.zip
  unzip -q catalog-service.zip -d catalog-service && cd catalog-service
  ls -a
  find src -type f
  ./mvnw -v
  ```
- **Hasil diharapkan:** `ls -a` memuat `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn`,
  `src`, `.gitignore`, `.gitattributes`, `HELP.md`. `find src` menampilkan kelas
  utama, satu kelas test, dan `application.properties`. `./mvnw -v` **berhasil**:
  mengunduh Maven (beberapa detik) lalu mencetak baris `Apache Maven …` dan
  `Java version: …` yang sesuai README. (Terverifikasi di mesin uji.)
- **Gerbang 2:** Maven tidak dipasang terpisah, tetapi `./mvnw` berjalan
  karena wrapper mengunduh Maven yang ditentukan project. Jelaskan kenapa
  itu membuat build lebih bisa direproduksi.
