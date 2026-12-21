# K2. Dependency, transitive, dan scope [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Dependency adalah library yang dibutuhkan project, ditulis sebagai
  GAV di `pom.xml`. Maven mengunduhnya dari repository (Maven Central) ke
  `~/.m2/repository`, dan juga mengunduh dependency milik dependency itu
  (**transitive**). Karena itu satu baris di `pom.xml` bisa membawa puluhan library.
  **Scope** menentukan kapan library dipakai: `compile` (default), `runtime`,
  `provided`, dan `test`.
- **Mekanisme:** Jika dua jalur membawa versi berbeda dari library yang sama,
  Maven memilih yang **jalurnya terpendek** dari project (*nearest definition*),
  dan bila sama pendek, yang dideklarasikan **lebih dulu**. Library ber-scope `test`
  tidak ikut ke classpath produksi dan tidak ikut dikemas. Perintah
  `./mvnw dependency:tree` menampilkan pohon hasil resolusi ini.
- **Nomor versi:** versi biasanya ditulis `MAJOR.MINOR.PATCH` (*semantic versioning*):
  PATCH untuk perbaikan bug, MINOR untuk fitur baru yang seharusnya kompatibel, MAJOR
  untuk perubahan yang boleh merusak kode lama. Itu **kesepakatan**, bukan aturan yang
  dipaksa Maven, dan tidak semua library mengikutinya. `-SNAPSHOT` berarti "masih dikerjakan,
  isinya bisa berubah walau nomornya sama". `-RC1`/`-M1` berarti pra-rilis. Dua versi
  berbeda dari library yang sama bisa membuat kode memanggil sesuatu yang tidak ada di
  versi terpasang, dan baru ketahuan saat aplikasi jalan.
- **Menyaring pohon:** `./mvnw dependency:tree -Dincludes=<groupId>:<artifactId>` hanya
  menampilkan cabang yang memuat library itu, lengkap dengan siapa yang membawanya.
- **Analogi:** daftar belanja (dependency langsung) yang masing-masing
  barangnya ternyata butuh bahan lain (transitive). Gudang dapur (`~/.m2`)
  menyimpan apa yang sudah dibeli supaya tak perlu beli dua kali.
- **Contoh konkret:** project ini hanya menulis beberapa dependency di `pom.xml`,
  tetapi pohonnya berisi puluhan library.
- **Salah kaprah umum:** (1) "Yang ada di `pom.xml` itu semua library yang
  dipakai." Banyak yang datang dari transitive. (2) "Versi terbaru selalu
  menang." Yang menang adalah jalur terdekat, atau yang dikelola parent (K3).
  (3) "Library test ikut masuk ke jar produksi."
- **Pendalaman:** [S] `exclusions`, `-Dverbose` pada `dependency:tree` (TODO(verify): masih
  didukung di plugin terbaru). [B] `./mvnw dependency:analyze`, versi pra-rilis dan range.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `pom.xml`-mu hanya menulis beberapa dependency, tetapi jar
  akhirnya berisi puluhan library. Dari mana asalnya? Dan jika dua library
  membawa versi berbeda dari library yang sama, versi mana yang dipakai Maven?
- **Pertanyaan varian:** Dependency test (mis. library pengujian) bersifat scope
  `test`. Apakah ikut ke jar produksi, dan kenapa itu penting?
- **Kriteria tuntas:** Menyebut transitive dependency sebagai asal library
  tambahan, aturan nearest definition (jalur terpendek, lalu deklarasi
  pertama), dan alat `dependency:tree`. Varian: scope test tidak ikut
  classpath produksi, sehingga jar lebih kecil dan aman.
- **Jawaban keliru yang lazim:** "Maven selalu memilih versi tertinggi."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa banyak dependency yang tertulis
  di `pom.xml`, dan berapa baris menurutmu pohon dependency-nya?
- **Perintah:**
  ```
  cd ~/labs/catalog-service
  grep -c '<dependency>' pom.xml
  ./mvnw -q dependency:tree -DoutputFile=/tmp/tree.txt
  wc -l /tmp/tree.txt
  head -15 /tmp/tree.txt
  du -sh ~/.m2/repository
  ./mvnw dependency:tree -Dincludes=org.springframework.boot | head -20
  ```
- **Hasil diharapkan:** `grep -c` menghasilkan angka kecil (4 di mesin uji,
  TODO(verify): bisa berubah antar versi Boot). `wc -l` menghasilkan **puluhan
  baris**, jauh lebih banyak. `head` menampilkan pohon dengan akhiran scope
  seperti `:compile` dan `:test`. `du -sh` menunjukkan puluhan MB cache. Perintah dengan `-Dincludes` menampilkan
  hanya cabang yang memuat library bergrup itu (TODO(verify): cocok untuk groupId saja).
  Perintah pertama kali lebih lama karena mengunduh plugin dan dependency.
- **Gerbang 2:** Jelaskan selisih antara jumlah dependency yang kamu tulis dan
  jumlah baris di pohon. Dari mana sisanya, dan di mana library itu disimpan?
