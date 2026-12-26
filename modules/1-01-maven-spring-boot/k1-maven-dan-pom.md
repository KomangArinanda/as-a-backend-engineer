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
- **Terverifikasi (dipakai halaman):** `distributionUrl` di `.mvn/wrapper/maven-wrapper.properties`
  menentukan versi Maven. Skrip mengunduhnya ke `~/.m2/wrapper/dists`. JDK tetap harus terpasang.
  Build offline (`-o`) berhasil bila cache terisi, gagal pada parent POM bila kosong. Pola `.*`
  di `.gitignore` ikut menyingkirkan `.mvn/`, lalu `./mvnw` di hasil clone gagal membaca properties.
- **Salah kaprah umum:** (1) "Maven itu tempat menyimpan library." Itu hanya
  sebagian tugasnya. (2) "Maven dari package manager OS (`apt`, `brew`) dan `mvnw` sama saja."
  Versi dari package manager ditentukan OS, versi `mvnw` ditentukan project.
  (3) "`target/` perlu di-commit." Itu hasil build, bukan sumber.
- **Pendalaman:** [S] isi `.mvn/wrapper/maven-wrapper.properties`.
  [B] `settings.xml` dan mirror repository.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Server CI menghapus seluruh home directory sehabis tiap build. Build jadi lama dan
  kadang gagal saat jaringan lambat. Folder apa yang kamu minta dipertahankan, dan apa yang
  masih diunduh ulang kalau hanya `~/.m2/repository` yang disimpan?
- **Pertanyaan varian:** Dua laptop menjalankan `./mvnw -v` pada project yang sama: versi Maven sama, versi
  Java berbeda. Apa yang menentukan versi Java, dan apakah wrapper ikut berperan?
- **Kriteria tuntas:** `~/.m2/repository` (dependency dan plugin) dan `~/.m2/wrapper` (Maven yang diminta
  wrapper). Kalau hanya `repository` yang disimpan, Maven-nya diunduh lagi. Varian: versi Java
  datang dari JDK di mesin itu (`JAVA_HOME` atau `PATH`); wrapper hanya mengunci versi Maven.
- **Jawaban keliru yang lazim:** "Cukup salin `pom.xml`, Maven sudah tahu library-nya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Komputermu belum punya Maven. Saat `./mvnw -v` pertama
  kali jalan, apakah library project (Spring dan kawan-kawan) ikut diunduh? Folder apa di
  `~/.m2` yang akan membuktikan jawabanmu?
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
  `Java version: …` yang sesuai README. Di `~/.m2` baru, hanya `wrapper/` yang terisi; library
  project belum diunduh (`ls ~/.m2`). (Terverifikasi di mesin uji.) Catatan: yang diminta
  `dependencies=web`, tetapi di `pom.xml` tertulis `spring-boot-starter-webmvc`. Itu wajar:
  id di Initializr tidak sama dengan nama artifact (dibahas di K3).
- **Gerbang 2:** Di keluaran `./mvnw -v` milikmu ada baris `Maven home`. Folder itu ada di
  mana, siapa yang menaruhnya di sana, dan apa yang terjadi di komputer lain yang baru clone?
