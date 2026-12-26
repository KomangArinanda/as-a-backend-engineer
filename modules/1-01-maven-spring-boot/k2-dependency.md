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
- **Terverifikasi (dipakai halaman):** tanpa parent, dua jalur sama panjang dimenangkan yang
  dideklarasikan lebih dulu walau versinya lebih lama, dan deklarasi langsung mengalahkan keduanya.
  Library yang hanya datang lewat starter test tidak bisa diimpor dari `src/main/java`
  (`package ... does not exist`), tetapi bisa dari `src/test/java`.
- **Salah kaprah umum:** (1) "Yang ada di `pom.xml` itu semua library yang
  dipakai." Banyak yang datang dari transitive. (2) "Versi terbaru selalu
  menang." Yang menang adalah jalur terdekat, atau yang dikelola parent (K3).
  (3) "Library test ikut masuk ke jar produksi."
- **Pendalaman:** [S] `exclusions`, `-Dverbose` pada `dependency:tree` (TODO(verify): masih
  didukung di plugin terbaru). [B] `./mvnw dependency:analyze`, versi pra-rilis dan range.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Project tanpa dependency management menulis library A lalu B. A membawa C
  versi lama lewat dua tingkat di bawahnya. B membawa C versi baru tepat satu tingkat di bawahnya.
  Tim ingin versi lama. Versi mana yang terpilih sekarang, dan apa satu perubahan di `pom.xml`
  yang mengubah hasilnya? Bagaimana kamu membuktikannya?
- **Pertanyaan varian:** Kodemu meng-import class dari library yang tidak tertulis di `pom.xml`; ia ikut
  terbawa oleh sebuah starter. Build sukses. Apa risikonya saat starter dinaikkan versinya, dan
  apa yang kamu lakukan?
- **Kriteria tuntas:** Versi baru (milik B) terpilih karena jalurnya lebih pendek. Sah diubah dengan menulis C
  versi lama sebagai dependency langsung, lewat `dependencyManagement`, atau `exclusions` pada
  jalur B. Bukti: `dependency:tree`. Varian: versi baru starter boleh membawa versi lain atau
  membuang library itu, sehingga compile gagal; tulis sebagai dependency langsung.
- **Jawaban keliru yang lazim:** "Maven selalu memilih versi tertinggi."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dari semua baris di pohonmu, mana yang lebih banyak:
  yang berscope `test` atau `compile`? Kira-kira berapa bagian yang tidak ikut ke server?
- **Perintah:**
  ```
  cd ~/labs/catalog-service
  grep -c '<dependency>' pom.xml
  ./mvnw -q dependency:tree -DoutputFile=/tmp/tree.txt
  wc -l /tmp/tree.txt
  grep -c ':test' /tmp/tree.txt
  grep -c ':compile' /tmp/tree.txt
  head -15 /tmp/tree.txt
  du -sh ~/.m2/repository
  ./mvnw dependency:tree -Dincludes=org.springframework.boot | head -20
  ```
- **Hasil diharapkan:** `grep -c` menghasilkan angka kecil (4 di mesin uji,
  TODO(verify): bisa berubah antar versi Boot). `wc -l` menghasilkan **puluhan
  baris**, jauh lebih banyak. Di mesin uji 37 baris `:test` dan 48 `:compile`. `head` menampilkan pohon dengan akhiran scope
  seperti `:compile` dan `:test`. `du -sh` menunjukkan puluhan MB cache. Perintah dengan `-Dincludes` menampilkan
  hanya cabang yang memuat library bergrup itu (TODO(verify): cocok untuk groupId saja).
  Perintah pertama kali lebih lama karena mengunduh plugin dan dependency.
- **Gerbang 2:** Pilih satu library di pohonmu yang tidak kamu tulis. Tunjukkan jalur
  pembawanya dan scope-nya, lalu prediksikan apakah ia ada di jar.
