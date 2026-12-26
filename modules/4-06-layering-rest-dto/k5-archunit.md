# K5. ArchUnit: aturan arsitektur sebagai tes [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** ArchUnit memeriksa **dependensi antar class** dan menggagalkan build saat aturan
  dilanggar. Aturan yang hanya ada di kepala atau wiki akan luntur.
- **Mekanisme:** Ia membaca bytecode di `target/classes`, menyaring class menurut package
  (`..controller..`), lalu mengecek siapa bergantung pada siapa. `./mvnw test` menjalankannya.
  Tes yang disediakan punya tiga aturan: controller tidak memakai repository, controller tidak
  memakai entity, service tidak bergantung pada controller. Cara menulis tes dibahas di Track 5;
  di sini kamu cukup membaca aturannya.
- **Jangkauan:** aturan hanya memeriksa class yang cocok dengan pola package-nya. Controller di
  package lain (mis. `..web..`) tidak tersentuh. Aturan `classes().that().areAnnotatedWith(
  RestController.class).should().resideInAPackage("..controller..")` menutup celah itu.
- **Analogi:** Palang parkir: tidak menjelaskan sopan santun, hanya tidak membuka. Analogi ini
  berhenti di satu titik: palang ini hanya sebaik aturan yang ditulis.
- **Contoh konkret:** Hands-on: jalankan pada kode awal.
- **Salah kaprah umum:** (1) "Tes hijau berarti arsitekturnya bagus." Ia hanya memeriksa yang
  ditulis. (2) "Salah ketik nama package pasti ketahuan." Tidak selalu (lihat hands-on).
  (3) "Review manusia sudah cukup." Review melewatkan satu `import` di diff 40 berkas.
- **Pendalaman:** [S] `layeredArchitecture()` dan membekukan pelanggaran lama (`FreezingArchRule`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu menghapus baris `import` repository di controller dan menulis nama lengkap
  `lab.idp.toko.repository.OrderRepository` sebagai tipe sebuah field, berharap tesnya lolos. Apa
  hasilnya, dan kenapa?
- **Pertanyaan varian:** CI tim menjalankan `./mvnw -DskipTests package` lalu deploy. Apakah arsitekturnya masih dijaga?
  Apa yang kamu ubah?
- **Kriteria tuntas:** Tetap merah: ArchUnit membaca bytecode, di sana tipe field tercatat dengan nama lengkap, ada
  atau tidak ada `import`. Varian: tidak, aturan hanya diperiksa saat tes dijalankan; CI harus
  menjalankan `./mvnw verify` (atau `test`) dan berhenti kalau gagal.
- **Jawaban keliru yang lazim:** "Tanpa `import` tidak ada dependensi."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kode sekarang masih semua di controller dan belum punya
  service. Aturan mana yang gagal, dan bagaimana dengan aturan tentang service?
- **Perintah:**
  ```
  sh $A/pom.sh archunit
  mkdir -p src/test/java/lab/idp/toko && cp $A/ArsitekturTest.java src/test/java/lab/idp/toko/
  cat src/test/java/lab/idp/toko/ArsitekturTest.java
  cek() { ./mvnw clean test 2>&1 | grep -oE "(Tests run: [0-9]+, Failures: [0-9]+|violated \([0-9]+ times\)|failed to check any classes|BUILD [A-Z]+)" | awk '!ada[$0]++'; }
  cek
  cp src/test/java/lab/idp/toko/ArsitekturTest.java tes.asli
  sed 's/"\.\.repository\.\."/"..repo.."/' tes.asli > src/test/java/lab/idp/toko/ArsitekturTest.java
  cek
  cp tes.asli src/test/java/lab/idp/toko/ArsitekturTest.java && rm tes.asli
  ```
- **Hasil diharapkan:** Pertama: `BUILD FAILURE`, `Failures: 3`; dua aturan controller `violated`
  (masing-masing menyebut jumlah pelanggaran) dan aturan service `failed to check any classes`
  karena belum ada service. Kedua, dengan `..repo..`: `Failures: 2`. Aturan repository jadi
  **hijau palsu**: tidak ada class di package yang salah ketik itu, jadi tidak ada pelanggaran.
- **Gerbang 2:** Kalau mentee menganggap hijau berarti aman: tanya bagaimana ia tahu aturan itu
  pernah bisa merah. (Lihat ia merah sekali.)
