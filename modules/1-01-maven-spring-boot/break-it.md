# Break-it

Hanya di lab (`~/labs/catalog-service`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil.

## Skenario 1: Versi Java yang tidak ada
- **Prasyarat:** build `catalog-service` sukses.
- **Sabotase (perintah):**
  ```
  cd ~/labs/catalog-service
  sed -i.bak 's#<java.version>[0-9]*</java.version>#<java.version>99</java.version>#' pom.xml
  ./mvnw clean package
  ```
- **Gejala:** `BUILD FAILURE` di tahap kompilasi. Pesan error menyebut bahwa
  release atau target versi tertentu tidak didukung. TODO(verify): teks pasti.
- **Petunjuk 1 (penuntun):** Baca pesan error pertama yang bukan stack trace.
  Apa yang ia katakan tentang "release"?
- **Petunjuk 2 (arah):** Bandingkan keluaran `./mvnw -v` dengan properti di
  bagian `<properties>` pada `pom.xml`. Properti mana yang mengatur versi Java?
- **Akar masalah:** `java.version` di `pom.xml` (diteruskan parent ke compiler)
  lebih tinggi dari JDK yang terpasang di VPS.
- **Perbaikan benar:** Samakan `java.version` dengan JDK yang terpasang
  (nilai dari README), atau pasang JDK yang sesuai. Jangan mengubah JDK
  untuk menyesuaikan angka asal.
- **Pemulihan lab:** `mv pom.xml.bak pom.xml && ./mvnw clean package`
- **Pertanyaan pencegahan:** "Bagaimana kamu mendeteksi ketidakcocokan Java
  sebelum build gagal, misalnya di server CI?"

## Skenario 2: Versi dependency yang tidak pernah ada
- **Prasyarat:** pom sudah dipulihkan dari skenario 1.
- **Sabotase (perintah):**
  ```
  cd ~/labs/catalog-service
  sed -i.bak 's#</dependencies>#<dependency><groupId>org.apache.commons</groupId><artifactId>commons-lang3</artifactId><version>99.99.99</version></dependency></dependencies>#' pom.xml
  ./mvnw clean package
  ```
- **Gejala:** `BUILD FAILURE`, "Could not resolve dependencies", menyebut satu
  artifact yang tidak ditemukan di repository. TODO(verify): teks pasti.
- **Petunjuk 1 (penuntun):** Artifact apa yang disebut tidak ditemukan, dan
  di repository mana Maven mencarinya?
- **Petunjuk 2 (arah):** Bandingkan `pom.xml` dengan cadangannya (`pom.xml.bak`):
  `diff pom.xml.bak pom.xml`. Apa yang berbeda?
- **Akar masalah:** Versi eksplisit yang tidak ada. Menulis `<version>`
  menimpa versi yang sebenarnya dikelola parent.
- **Perbaikan benar:** Hapus tag `<version>` agar dikelola parent, atau hapus
  dependency bila memang tidak dibutuhkan.
- **Pemulihan lab:** `mv pom.xml.bak pom.xml && ./mvnw clean package`
- **Pertanyaan pencegahan:** "Kapan kamu boleh menulis versi sendiri, dan
  bagaimana memastikan library itu memang dikelola parent?"
