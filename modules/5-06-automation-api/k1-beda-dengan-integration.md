# K1. Beda dengan integration test, dan tabel lima level [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Integration test (5-05) menjalankan aplikasi **di dalam JVM tes**, dengan
  konfigurasi tes. Automation API menjalankan **artefak yang akan dirilis** (image), dengan
  konfigurasi yang dikirim ke lingkungan, lalu memanggilnya lewat HTTP seperti klien. Yang diuji
  bukan lagi kelas, tetapi rilisan: image, variabel lingkungan, port, jaringan antar container,
  dan skema database yang benar-benar dipasang.
- **Mekanisme:** Empat hal yang hanya terlihat di level ini. (1) **Image**: apa yang masuk ke
  jar dan image, user dan port di dalamnya. (2) **Konfigurasi**: nama variabel lingkungan di
  Compose harus cocok dengan yang dibaca aplikasi. Salah satu huruf, dan aplikasi diam-diam
  memakai nilai bawaan, atau gagal naik. Tes integrasi memakai `application-test.properties`,
  jadi tidak melihatnya. (3) **Jaringan**: container saling menemukan lewat nama service
  (`db`, `gateway`), bukan `localhost`. (4) **Migrasi**: skema dibuat oleh service saat start di
  database yang kosong. Harganya: lambat (menunggu container naik), tidak ada akses ke
  internal (tidak ada `@MockitoBean`, tidak bisa menyuntik `Clock`), dan kegagalan sulit
  ditunjuk ke satu baris. Karena itu jumlahnya sedikit: satu smoke, beberapa alur penting.
- **Aturan memilih level:** bug logika di service, unit test. Bug kontrak HTTP, slice controller.
  Bug query, slice repository. Bug sambungan antar layer (transaksi, mapping, konfigurasi tes),
  integration test. Bug yang hanya muncul di service sungguhan (konfigurasi produksi, image,
  jaringan), automation API. Mock repository tidak menguji SQL, jadi "unit test repository"
  memakai database nyata.
- **Analogi:** Uji jalan mobil yang sudah keluar dari pabrik: komponen sudah lolos uji bangku
  dan mesin sudah diuji menyala di bengkel, tetapi hanya uji jalan yang memakai kunci, bensin,
  dan ban yang sama dengan yang dikirim ke pembeli. Analogi ini berhenti di satu titik: uji jalan
  tidak bisa menunjuk komponen yang rusak, jadi ia melengkapi uji bangku, tidak menggantikannya.
- **Contoh konkret:** Hands-on di bawah. Kamu membaca daftar variabel lingkungan yang dibutuhkan
  jar, lalu menjalankan jar tanpa satu pun. Aplikasi gagal naik, dan pesan gagalnya
  menunjuk ke URL database, bukan ke "variabel hilang". Itu bug yang hanya muncul di level ini.
- **Salah kaprah umum:** (1) "Kalau integration test hijau, rilisan pasti jalan." Yang hijau
  adalah kode dengan konfigurasi tes. (2) "Automation API menggantikan tes lain." Ia paling lambat
  dan paling kasar, jadi dipakai sedikit. (3) "Automation API itu tes UI." Tidak ada browser,
  hanya HTTP ke service.
- **Pendalaman:** [S] Piramida lawan "trophy". [B] Environment staging bersama lawan
  lingkungan efemeral per run (Compose seperti di modul ini).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tiga bug: (a) diskon 10% dihitung 1%; (b) Compose memberi `PAYMENT_TIMEOUT`
  padahal aplikasi membaca `PAYMENT_TIMEOUT_MS`; (c) `@Transactional` pada `checkout` terhapus.
  Untuk tiap bug: level tes mana yang paling murah menangkapnya, dan kenapa dua level lain tidak?
- **Pertanyaan varian:** Tim ingin menguji 40 kombinasi validasi request lewat automation API
  "supaya yakin". Apa sarimu, dan kenapa?
- **Kriteria tuntas:** (a) unit test service: rumus murni, milidetik. (b) automation API: nama
  variabel ada di Compose, bukan di kode atau di properti tes, jadi hanya rilisan yang
  dijalankan dengan Compose itu yang menunjukkannya. (c) integration test: butuh transaksi
  dan database nyata, dan itu cukup, tidak perlu image. Varian: validasi diuji di slice web
  (5-03), murah dan tepat sasaran. Automation cukup satu atau dua kasus representatif. Bonus:
  menyebut bahwa level lebih tinggi mahal, jadi dipakai hanya untuk yang tidak bisa ditangkap
  level di bawahnya.
- **Jawaban keliru yang lazim:** "Satu level terbaik, pakai itu saja untuk semuanya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Jar sudah menjadi artefak. Berapa variabel lingkungan
  yang ia butuhkan tanpa nilai bawaan, dan apa yang terjadi kalau kamu menjalankannya tanpa
  satu pun?
- **Perintah:** Di folder `toko` dari Persiapan.
  ```
  cd ~/labs/spring/5-06/toko
  unzip -p target/toko-*.jar BOOT-INF/classes/application.properties | grep -o '\${[A-Z_]*[:}]' | sort -u
  env -i PATH="$PATH" HOME="$HOME" java -jar target/toko-*.jar > run-tanpa-env.log 2>&1; echo "kode keluar: $?"
  grep -o "'url' must start with \"jdbc\"" run-tanpa-env.log | head -1
  rm run-tanpa-env.log
  ```
- **Hasil diharapkan:** Enam baris pertama: `${DB_PASSWORD}`, `${DB_URL}`, `${DB_USER}`,
  `${PAYMENT_MAX_PERCOBAAN:`, `${PAYMENT_TIMEOUT_MS:`, dan `${PAYMENT_URL}`. Yang berakhir
  `:` punya nilai bawaan. Lalu `kode keluar: 1`, dan satu baris yang memuat
  `'url' must start with "jdbc"`. Pesan itu menunjuk ke URL, padahal penyebabnya variabel
  yang tidak diisi. `env -i` mengosongkan lingkungan, supaya variabel dari terminalmu tidak ikut.
- **Gerbang 2:** Tanya kenapa pesannya tidak bilang "variabel hilang". Jawaban: Spring
  membiarkan `${DB_URL}` apa adanya kalau tidak bisa diisi, lalu driver yang menolak teksnya.
  Pelajarannya: pesan gagal di level ini sering tidak menunjuk akar masalah.
