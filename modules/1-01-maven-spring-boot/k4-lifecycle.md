# K4. Build lifecycle: phase, goal, dan plugin [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Build Maven berjalan lewat **lifecycle**: urutan **phase** tetap
  (`validate`, `compile`, `test`, `package`, `verify`, `install`, `deploy`).
  Menjalankan satu phase berarti menjalankan **semua phase sebelumnya** secara
  berurutan. Pekerjaan nyatanya dilakukan **goal** milik **plugin** yang
  terikat ke phase tersebut.
- **Mekanisme:** Untuk packaging jar: `resources` dan `compiler` terikat ke
  `compile`, `surefire` (menjalankan test) terikat ke `test`, plugin `jar` ke
  `package`, lalu `spring-boot:repackage` menyusul di `package`. `clean` adalah
  lifecycle terpisah yang menghapus `target/`. `install` menyalin artifact ke
  `~/.m2` **lokal**, bukan ke server. `deploy` mengunggah ke repository remote.
  Test yang gagal menghentikan build sebelum jar dibuat.
- **Membaca error:** saat `BUILD FAILURE`, cari baris `[ERROR]` pertama, lihat plugin dan goal
  yang gagal (itu menunjukkan tahapnya), baru baca detailnya. `-e` menampilkan stack trace.
  Pola umum: `COMPILATION ERROR` (kode tidak bisa dikompilasi), `Could not resolve dependencies`
  (library tidak ditemukan), `There are test failures` (test gagal), `Failed to execute goal` (pembuka umum).
- **Analogi:** jalur produksi pabrik dengan stasiun berurutan. Kalau kamu minta
  barang sampai stasiun pengemasan, ia pasti lewat semua stasiun sebelumnya.
- **Contoh konkret:** `./mvnw package` menjalankan test walau kamu tidak
  memintanya, karena phase `test` berada sebelum `package`.
- **Salah kaprah umum:** (1) "`mvn install` memasang aplikasi ke server."
  (2) "`-DskipTests` aman untuk dipakai rutin." Bug lolos ke artifact.
  (3) "`clean` itu bagian dari `package`." Itu lifecycle terpisah.
- **Pendalaman:** [S] `-DskipTests` (kompilasi test tetap jalan) beda dari
  `-Dmaven.test.skip=true` (test tidak dikompilasi). [B] profile dan build paralel.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu menjalankan `./mvnw package`. Apa saja yang terjadi dan
  dalam urutan apa? Kenapa test ikut berjalan padahal tidak diminta?
- **Pertanyaan varian:** Rekanmu menyarankan `-DskipTests` agar build di CI
  lebih cepat. Apa risikonya, dan kapan itu masuk akal?
- **Kriteria tuntas:** `package` menjalankan phase sebelumnya berurutan
  (resources, compile, test, lalu jar dan repackage). Test berjalan karena
  phase `test` terikat ke plugin surefire sebelum `package`, dan test gagal
  menghentikan build. Varian: test dilewati berarti bug lolos ke artifact,
  hanya dipakai sadar dan sementara.
- **Jawaban keliru yang lazim:** "Maven hanya menjalankan perintah yang diketik."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kalau kamu menjalankan `compile`, apakah
  jar terbentuk? Pada `package`, urutan langkah apa yang akan terlihat di log?
- **Perintah:**
  ```
  cd ~/labs/catalog-service
  ./mvnw clean compile 2>&1 | grep -E '^\[INFO\] --- |BUILD'
  ls target
  ./mvnw package 2>&1 | grep -E '^\[INFO\] --- |Tests run:|BUILD'
  ```
- **Hasil diharapkan:** TODO(verify): format baris log. Setelah `compile`,
  `target/` berisi `classes` tetapi **tidak ada jar**. Pada `package`, baris
  `--- … ---` muncul berurutan: resources, compiler, resources untuk test,
  compiler untuk test, surefire (dengan baris `Tests run:`), jar, lalu
  `spring-boot:…:repackage`, dan diakhiri `BUILD SUCCESS`.
- **Gerbang 2:** Jelaskan kenapa `repackage` muncul **setelah** plugin `jar`,
  dan apa yang akan hilang jika urutannya terbalik.
