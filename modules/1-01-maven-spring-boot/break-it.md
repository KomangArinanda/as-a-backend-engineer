# Break-it

Hanya di lab (`~/labs/catalog-service`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil.

Sabotase dilakukan skrip `aset/rusak.sh` supaya penyebabnya tidak terbaca dari perintah.
Berikan ke mentee hanya baris perintahnya (ganti `<repo>` dengan path clone ini), dan jangan
buka atau tampilkan isi skrip. Cadangan `pom.xml` ada di `~/labs/.cadangan-breakit/1-01/`.

## Skenario 1: Versi Java yang tidak ada
- **Prasyarat:** build `catalog-service` sukses.
- **Sabotase (perintah):**
  ```
  bash <repo>/modules/1-01-maven-spring-boot/aset/rusak.sh 1
  cd ~/labs/catalog-service && ./mvnw clean package
  ```
- **Gejala:** `BUILD FAILURE` di tahap kompilasi:
  `Fatal error compiling: error: release version … not supported`.
- **Petunjuk 1 (penuntun):** Baca pesan error pertama yang bukan stack trace.
  Apa yang ia katakan tentang "release"?
- **Petunjuk 2 (arah):** Bandingkan keluaran `./mvnw -v` dengan properti di
  bagian `<properties>` pada `pom.xml`. Properti mana yang mengatur versi Java?
- **Akar masalah:** `java.version` di `pom.xml` (diteruskan parent ke compiler)
  lebih tinggi dari JDK yang terpasang di VPS.
- **Perbaikan benar:** Samakan `java.version` dengan JDK yang terpasang
  (nilai dari README), atau pasang JDK yang sesuai. Jangan mengubah JDK
  untuk menyesuaikan angka asal.
- **Pemulihan lab:** `bash <repo>/modules/1-01-maven-spring-boot/aset/rusak.sh pulih`, lalu
  `cd ~/labs/catalog-service && ./mvnw clean package`
- **Pertanyaan pencegahan:** "Bagaimana kamu mendeteksi ketidakcocokan Java
  sebelum build gagal, misalnya di server CI?"

## Skenario 2: Versi dependency yang tidak pernah ada
- **Prasyarat:** pom sudah dipulihkan dari skenario 1.
- **Sabotase (perintah):**
  ```
  bash <repo>/modules/1-01-maven-spring-boot/aset/rusak.sh 2
  cd ~/labs/catalog-service && ./mvnw clean package
  ```
- **Gejala:** `BUILD FAILURE`, "Could not resolve dependencies", menyebut satu
  artifact yang tidak ditemukan di repository (`Could not find artifact … in central`).
- **Petunjuk 1 (penuntun):** Artifact apa yang disebut tidak ditemukan, dan
  di repository mana Maven mencarinya?
- **Petunjuk 2 (arah):** Bandingkan `pom.xml` dengan cadangannya:
  `diff ~/labs/.cadangan-breakit/1-01/pom.xml ~/labs/catalog-service/pom.xml`. Apa yang berbeda?
- **Akar masalah:** Versi eksplisit yang tidak ada. Menulis `<version>`
  menimpa versi yang sebenarnya dikelola parent.
- **Perbaikan benar:** Hapus tag `<version>` agar dikelola parent, atau hapus
  dependency bila memang tidak dibutuhkan.
- **Pemulihan lab:** `bash <repo>/modules/1-01-maven-spring-boot/aset/rusak.sh pulih`, lalu
  `cd ~/labs/catalog-service && ./mvnw clean package`
- **Pertanyaan pencegahan:** "Kapan kamu boleh menulis versi sendiri, dan
  bagaimana memastikan library itu memang dikelola parent?"
