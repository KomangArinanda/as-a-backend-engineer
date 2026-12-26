# K2. install, repository lokal, dan GAV sebagai alamat [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `./mvnw install` menjalankan build sampai `package`, lalu **menyalin jar dan pom**
  ke repository lokal (`~/.m2/repository`) di **komputer kamu**. Setelah itu project mana pun
  di komputer yang sama bisa memakainya lewat GAV. Rekan di komputer lain **tidak** punya salinan itu.
- **Mekanisme:** Lokasinya dihitung dari GAV: titik pada `groupId` menjadi folder, lalu
  `artifactId`, lalu `version`. Contoh: `~/.m2/repository/id/lab/greeting-lib/1.0.0-SNAPSHOT/`
  berisi `.jar`, `.pom`, dan berkas metadata. Saat meresolusi dependency, Maven memeriksa
  repository **lokal dulu**, baru repository remote.
- **Jebakan:** konsumen tidak membaca `target/` milik library. Sesudah library diubah,
  `package` saja tidak cukup: perlu `install`, lalu konsumen dibangun ulang karena fat jar
  membawa salinan dari build sebelumnya.
- **Analogi:** `install` seperti menaruh barang di lemari rumahmu sendiri. Siapa pun di rumah
  bisa mengambilnya, tetapi tetanggamu tidak.
- **Contoh konkret:** setelah `install`, `catalog-service` cukup menulis GAV `greeting-lib`
  di `pom.xml`, dan Maven menemukannya di `~/.m2`.
- **Salah kaprah umum:** (1) "`install` mengirim library ke semua orang." Hanya ke repository
  lokal. (2) "`package` dan `install` sama." `package` hanya membuat jar di `target/`.
  (3) "Folder di `.m2` itu acak." Susunannya mengikuti GAV.
- **Pendalaman:** [S] `./mvnw dependency:get`. [B] mengganti lokasi repository lokal.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu mengganti `groupId` `greeting-lib` menjadi `id.lab.tools`, mengubah
  isi `Greeter`, lalu `install`. `pom.xml` milik `catalog-service` tidak kamu sentuh, dan
  build-nya tetap sukses. Isi mana yang ia pakai, dan kenapa?
- **Pertanyaan varian:** Kamu menghapus folder `~/.m2/repository/id/lab`, lalu membangun `catalog-service`.
  Source `greeting-lib` masih utuh di disk. Apa yang terjadi, dan apa langkahmu?
- **Kriteria tuntas:** Isi lama. GAV baru berarti folder baru di repository lokal; folder GAV lama masih ada
  dan konsumen masih menunjuk ke sana, jadi `groupId` di pom konsumen harus diganti. Varian:
  build gagal karena artifact tidak ditemukan (source di disk tidak dicari); jalankan
  `install` lagi di `greeting-lib`.
- **Jawaban keliru yang lazim:** "Konsumen membaca langsung dari folder project library."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di sebelah jar di gudang lokal ada berkas `.pom`. Apakah
  isinya sama persis dengan `pom.xml`-mu, atau Maven menulisnya ulang? Untuk apa berkas itu?
- **Perintah:**
  ```
  cd ~/labs/greeting-lib && ./mvnw -q install
  find ~/.m2/repository/id/lab/greeting-lib -type f
  cmp pom.xml ~/.m2/repository/id/lab/greeting-lib/1.0.0-SNAPSHOT/*.pom && echo sama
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
- **Hasil diharapkan:** `find` menampilkan jar, pom, dan berkas
  metadata di bawah `id/lab/greeting-lib/1.0.0-SNAPSHOT/`. `cmp` mencetak `sama`: untuk project
  sederhana ini pom disalin apa adanya, dan konsumen membacanya untuk tahu dependency library. `dependency:tree` memuat
  `id.lab:greeting-lib:jar:1.0.0-SNAPSHOT:compile`. Di fat jar muncul
  `BOOT-INF/lib/greeting-lib-1.0.0-SNAPSHOT.jar`.
- **Gerbang 2:** Jelaskan kenapa `catalog-service` bisa menemukan library tanpa ada alamat
  folder di `pom.xml`, dan kenapa library itu ikut masuk ke fat jar.
