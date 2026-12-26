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
- **Terverifikasi (dipakai halaman):** `compile` sesudah perubahan kode tidak menyentuh jar lama,
  jadi `java -jar` masih menjalankan perilaku lama. Jam berkas jar tidak bisa dipakai menilai (tanggal
  tetap). Dengan test gagal, `clean package` berhenti di surefire tanpa jar. `-DskipTests` tetap
  mengompilasi test, `-Dmaven.test.skip=true` tidak.
- **Salah kaprah umum:** (1) "`mvn install` memasang aplikasi ke server."
  (2) "`-DskipTests` aman untuk dipakai rutin." Bug lolos ke artifact.
  (3) "`clean` itu bagian dari `package`." Itu lifecycle terpisah.
- **Pendalaman:** [S] `-DskipTests` (kompilasi test tetap jalan) beda dari
  `-Dmaven.test.skip=true` (test tidak dikompilasi). [B] profile dan build paralel.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu menjalankan `./mvnw clean surefire:test` (memanggil goal langsung,
  bukan phase) lalu melihat `BUILD SUCCESS`. Apakah test-nya lulus? Jelaskan.
- **Pertanyaan varian:** `./mvnw install` gagal di tahap test. Di laptop yang sama, project lain memakai
  library ini. Versi mana yang ia pakai sekarang, dan kenapa?
- **Kriteria tuntas:** Goal yang dipanggil langsung tidak menjalankan phase sebelumnya. Sesudah `clean` tidak
  ada class, jadi tidak ada test yang jalan (`No tests to run`): sukses tanpa menguji apa pun.
  Varian: yang lama (hasil `install` sebelumnya), karena build berhenti di `test` sehingga
  `package` dan `install` tidak pernah dijalankan.
- **Jawaban keliru yang lazim:** "BUILD SUCCESS berarti semua test lulus."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah `package` sukses, kamu menjalankan `package`
  sekali lagi tanpa mengubah apa pun. Apakah kode dikompilasi ulang? Apakah test dijalankan lagi?
- **Perintah:**
  ```
  cd ~/labs/catalog-service
  ./mvnw clean compile 2>&1 | grep -E '^\[INFO\] --- |BUILD'
  ls target
  ./mvnw package 2>&1 | grep -E '^\[INFO\] --- |Tests run:|BUILD'
  ./mvnw package 2>&1 | grep -E '^\[INFO\] --- |Nothing to compile|Tests run:|BUILD'
  ```
- **Hasil diharapkan:** (Terverifikasi di mesin uji.) Setelah `compile`, `target/` berisi
  `classes` tetapi **tidak ada jar**. Pada `package`, baris `--- … ---` muncul berurutan:
  resources, compiler, resources test, compiler test, surefire (dengan `Tests run:`), jar, lalu
  `spring-boot:…:repackage`, diakhiri `BUILD SUCCESS`. Pada `package` kedua, compiler menulis
  `Nothing to compile`, tetapi surefire menjalankan test lagi dan jar dikemas ulang.
- **Gerbang 2:** Jalankan `./mvnw clean verify` dan bandingkan baris `---`-nya dengan `package`.
  Apa yang kamu lihat, dan apa artinya sebuah phase yang tidak punya pekerjaan?
