# K5. ArchUnit: aturan arsitektur sebagai tes [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** ArchUnit memeriksa **dependensi antar class** dan menggagalkan build saat aturan
  dilanggar. Aturan yang hanya ada di kepala atau wiki akan luntur.
- **Mekanisme:** Ia membaca bytecode di `target/classes`, menyaring class menurut package
  (`..controller..`), lalu mengecek siapa bergantung pada siapa. `./mvnw test` menjalankannya.
  Tes yang disediakan punya tiga aturan: controller tidak memakai repository, controller tidak
  memakai entity, service tidak bergantung pada controller. Cara menulis tes dibahas di Track 5;
  di sini kamu cukup membaca aturannya.
- **Analogi:** Palang parkir: tidak menjelaskan sopan santun, hanya tidak membuka. Analogi ini
  berhenti di satu titik: palang ini hanya sebaik aturan yang ditulis.
- **Contoh konkret:** Hands-on: jalankan pada kode awal.
- **Salah kaprah umum:** (1) "Tes hijau berarti arsitekturnya bagus." Ia hanya memeriksa yang
  ditulis. (2) "Salah ketik nama package pasti ketahuan." Tidak selalu (lihat hands-on).
  (3) "Review manusia sudah cukup." Review melewatkan satu `import` di diff 40 berkas.
- **Pendalaman:** [S] `layeredArchitecture()` dan membekukan pelanggaran lama (`FreezingArchRule`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Apa yang dijamin tes ArchUnit yang tidak dijamin struktur folder?
- **Pertanyaan varian:** Rekanmu menonaktifkan satu aturan "sementara". Apa risikonya dan apa
  alternatifnya?
- **Kriteria tuntas:** Folder hanya lokasi; tes menggagalkan build saat arah dependensi dilanggar.
  Varian: pelanggaran baru masuk diam-diam; perbaiki kodenya, atau kecualikan class tertentu secara
  eksplisit dengan alasan.
- **Jawaban keliru yang lazim:** "Itu tes fungsi, memastikan endpoint benar."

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
