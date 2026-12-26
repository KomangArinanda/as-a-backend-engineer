# K1. Peta level dan aturan pilih: satu bug, satu level termurah yang bisa melihatnya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di insiden nyata kamu tidak diberi tahu levelnya. Kamu diberi gejala. Keterampilan
  yang diuji: dari gejala, tebak **di lapisan mana penyebabnya hidup**, lalu pilih level tes yang
  **tidak memalsukan lapisan itu**. Tes di level yang memalsukannya (mock) tetap hijau walau bug
  ada. Itu bukan tes yang salah. Tes itu buta terhadap bug itu.
- **Mekanisme:** (1) Dari gejala, tulis satu kalimat: "penyebabnya ada di ...". Rumus dan aturan
  bisnis: service. Status HTTP, bentuk JSON, validasi: controller. Query, mapping, constraint:
  repository. Transaksi dan sambungan antar layer: integration. Nama variabel lingkungan, image,
  port, jaringan: automation API. (2) Tanya: "apa yang di-mock di level ini, dan apakah bugku hidup
  di bagian itu?" Kalau ya, level itu buta. Coret. (3) Dari level yang tidak buta, ambil yang
  **termurah**: lebih cepat, lebih stabil, dan gagalnya menunjuk lapisan yang rusak. Level lebih
  tinggi kadang kebetulan ikut melihat, tetapi lambat dan pesan gagalnya kabur. (4) Tulis tes
  **merah dulu** pada kode berbug, baca pesan gagalnya, baru perbaiki. Tes yang tidak pernah merah
  tidak membuktikan apa pun. (5) Setelah hijau, tes itu tinggal sebagai penjaga regresi.
- **Analogi:** Memeriksa mobil. Rem diperiksa di bengkel dengan roda diangkat (unit), kerja sama
  rem dan mesin diuji di lintasan (integration), mobil yang sudah dikirim ke dealer dites dengan
  kunci kontak seperti pembeli (automation). Rem yang rusak tidak terlihat dari mobil yang tidak
  pernah dijalankan. Analogi ini berhenti di satu titik: menjalankan tes software itu murah dan
  bisa diulang, jadi tidak perlu memilih satu saja. Yang dipilih adalah tes mana yang menangkap
  bug mana.
- **Salah kaprah umum:** (1) "Tulis semua tes di integration, paling lengkap." Lambat, dan saat
  merah kamu harus menebak lapisan mana yang rusak. (2) "Mock repository dengan data benar berarti
  query teruji." Query tidak pernah dijalankan. (3) "Suite hijau berarti aman." Hijau berarti
  hanya yang diuji yang benar. (4) "Gejala muncul di HTTP, jadi tesnya di level HTTP." Gejala selalu muncul di lapisan atas,
  sedangkan penyebabnya bisa hidup di lapisan mana pun.
- **Pendalaman:** [S] Mutation testing sebagai cara mengukur "gigi" suite. [B] Contract testing
  antar-service sebagai level tambahan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Order yang sudah `DIBAYAR` bisa dibayar lagi tanpa ditolak. Sebutkan level yang
  buta terhadap bug ini, level yang melihatnya, dan alasanmu memilih yang termurah.
- **Pertanyaan varian:** (a) Klien menerima `404` padahal seharusnya `409` untuk order yang sudah
  dibatalkan, sementara service melempar exception yang benar. Di level mana tesnya? (b) Query
  pencarian mengembalikan order milik pelanggan lain karena kondisi `WHERE` salah. Kenapa tes
  service dengan mock repository tidak mungkin melihatnya? (c) Container di Compose memakai
  nilai bawaan karena nama variabel lingkungannya salah ketik. Kenapa tes integration tidak
  melihatnya? (d) Consumer Kafka memproses satu event dua kali dan efek bisnisnya ganda. Di level
  mana tesnya, dan apa sinyal selesai yang ditunggu tes (bukan `sleep`)?
- **Kriteria tuntas:** Service (aturan transisi status, semua yang lain dipalsukan), termurah dan
  menunjuk langsung ke `if` yang salah. Buta: controller (service di-mock), repository (tidak ada
  service). Varian (a): controller, karena pemetaan exception ke status HTTP adalah kontrak HTTP
  dan slice web menjalankannya tanpa database. (b): query hanya dijalankan oleh database nyata,
  jadi repository (slice data). Mock mengembalikan apa pun yang kamu suruh. (c): tes integration
  membaca properti tesnya sendiri, bukan `compose.yaml`, jadi hanya tes yang memanggil
  artefak yang dirilis (automation API) yang membaca konfigurasi itu. (d): integration dengan broker
  nyata (7-07), bukan mock: dedup hidup di database dan transaksi. Tes menunggu offset ter-commit
  (Awaitility), bukan baris di tabel atau `sleep`.
- **Jawaban keliru yang lazim:** "Tulis di integration karena pasti kena semuanya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Suite awal punya empat kelas `Awal*Test`. Berapa yang hijau,
  dan level apa tiap kelas (lihat anotasinya)?
- **Perintah:** Jalankan suite awal dan kenali level tiap kelas dari anotasinya.
  ```
  cd ~/labs/spring/5-99/toko
  set -a; source .env; set +a
  for f in src/test/java/lab/idp/toko/Awal*Test.java; do
    echo "$(basename $f .java): $(grep -ohE '@WebMvcTest|@DataJpaTest|MockitoExtension|extends IntegrationTestBase' $f | head -1)"
  done
  ./mvnw -q test > awal.log 2>&1; echo "kode keluar: $?"
  grep -h "Tests run" target/surefire-reports/*.txt | sed 's/, Time.*//'
  ```
- **Hasil diharapkan:** Empat baris nama kelas dengan penanda masing-masing
  (`AwalControllerTest: @WebMvcTest`, `AwalIntegrationTest: extends IntegrationTestBase`,
  `AwalRepositoryTest: @DataJpaTest`, `AwalServiceTest: MockitoExtension`), `kode keluar: 0`, dan
  empat baris `Tests run: ..., Failures: 0, Errors: 0, Skipped: 0` (jumlah tes per kelas, urut
  abjad: `2`, `1`, `1`, `2`). Waktu tiap kelas berbeda jauh
  (service milidetik, yang memakai container beberapa detik), dan angkamu bisa berbeda.
- **Gerbang 2:** Mentee bisa menyebut untuk tiap kelas: apa yang nyata dan apa yang di-mock.
  Bila ia tidak bisa menyebut mana dari empat kelas itu yang akan melihat "diskon salah di batas",
  ulang tabel di `index.md` bagian Gambaran besar, jangan lanjut ke lab.
