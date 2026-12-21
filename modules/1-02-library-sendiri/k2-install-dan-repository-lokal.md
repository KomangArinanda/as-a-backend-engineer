# K2. install, repository lokal, dan GAV sebagai alamat [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `./mvnw install` menjalankan build sampai `package`, lalu **menyalin jar dan pom**
  ke repository lokal (`~/.m2/repository`) di **komputer kamu**. Setelah itu project mana pun
  di komputer yang sama bisa memakainya lewat GAV. Rekan di komputer lain **tidak** punya salinan itu.
- **Mekanisme:** Lokasinya dihitung dari GAV: titik pada `groupId` menjadi folder, lalu
  `artifactId`, lalu `version`. Contoh: `~/.m2/repository/id/lab/greeting-lib/1.0.0-SNAPSHOT/`
  berisi `.jar`, `.pom`, dan berkas metadata. Saat meresolusi dependency, Maven memeriksa
  repository **lokal dulu**, baru repository remote.
- **Analogi:** `install` seperti menaruh barang di lemari rumahmu sendiri. Siapa pun di rumah
  bisa mengambilnya, tetapi tetanggamu tidak.
- **Contoh konkret:** setelah `install`, `catalog-service` cukup menulis GAV `greeting-lib`
  di `pom.xml`, dan Maven menemukannya di `~/.m2`.
- **Salah kaprah umum:** (1) "`install` mengirim library ke semua orang." Hanya ke repository
  lokal. (2) "`package` dan `install` sama." `package` hanya membuat jar di `target/`.
  (3) "Folder di `.m2` itu acak." Susunannya mengikuti GAV.
- **Pendalaman:** [S] `./mvnw dependency:get`. [B] mengganti lokasi repository lokal.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Apa yang sebenarnya terjadi saat `./mvnw install`, dan di mana hasilnya?
  Ketika `catalog-service` menulis GAV `greeting-lib`, bagaimana Maven tahu harus mencarinya ke mana?
- **Pertanyaan varian:** Apa bedanya `package` dan `install`?
- **Kriteria tuntas:** `install` membuat jar lalu menyalin jar dan pom ke repository lokal
  dalam struktur folder yang diturunkan dari GAV. Resolusi dependency memeriksa repository lokal
  lebih dulu. Varian: `package` hanya membuat jar di `target/`, `install` menyalinnya supaya
  bisa dipakai project lain.
- **Jawaban keliru yang lazim:** "`install` mengunggah ke internet."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Folder apa yang muncul di `~/.m2/repository` setelah
  `install`, dan seperti apa susunannya? Lalu, apakah `catalog-service` perlu tahu lokasi library?
- **Perintah:**
  ```
  cd ~/labs/greeting-lib && ./mvnw -q install
  find ~/.m2/repository/id/lab/greeting-lib -type f
  ```
  Tambahkan di `~/labs/catalog-service/pom.xml`, di dalam `<dependencies>`:
  ```
  <dependency>
    <groupId>id.lab</groupId>
    <artifactId>greeting-lib</artifactId>
    <version>1.0.0-SNAPSHOT</version>
  </dependency>
  ```
  Lalu:
  ```
  cd ~/labs/catalog-service
  ./mvnw dependency:tree | grep greeting-lib
  ./mvnw -q clean package
  unzip -l target/catalog-service-*.jar | grep greeting-lib
  ```
- **Hasil diharapkan:** TODO(verify): belum dijalankan. `find` menampilkan jar, pom, dan berkas
  metadata di bawah `id/lab/greeting-lib/1.0.0-SNAPSHOT/`. `dependency:tree` memuat
  `id.lab:greeting-lib:jar:1.0.0-SNAPSHOT:compile`. Di fat jar muncul
  `BOOT-INF/lib/greeting-lib-1.0.0-SNAPSHOT.jar`.
- **Gerbang 2:** Jelaskan kenapa `catalog-service` bisa menemukan library tanpa ada alamat
  folder di `pom.xml`, dan kenapa library itu ikut masuk ke fat jar.
