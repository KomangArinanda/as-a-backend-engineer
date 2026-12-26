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
- **Contoh skema (halaman):** entity mendapat kolom baru, `schema.sql` tidak. Dengan
  `ddl-auto=validate` service gagal start: `Schema validation: missing column [catatan] in table
  [orders]`. Perbaikan: `ALTER TABLE orders ADD COLUMN IF NOT EXISTS ...` di `schema.sql`.
  TODO(verify): perilaku `up --wait` untuk kasus ini (yang dijalankan hanya jar).
- **Salah kaprah umum:** (1) "Kalau integration test hijau, rilisan pasti jalan." Yang hijau
  adalah kode dengan konfigurasi tes. (2) "Automation API menggantikan tes lain." Ia paling lambat
  dan paling kasar, jadi dipakai sedikit. (3) "Automation API itu tes UI." Tidak ada browser,
  hanya HTTP ke service.
- **Pendalaman:** [S] Piramida lawan "trophy". [B] Environment staging bersama lawan
  lingkungan efemeral per run (Compose seperti di modul ini).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tiga bug: (a) query `findByStatus` memakai kolom yang salah; (b) image runtime
  memakai Java yang lebih lama daripada yang dipakai mengompilasi jar; (c) pemetaan exception
  terhapus, sehingga pelanggan yang tidak ada dijawab `500`, bukan `404`. Untuk tiap bug: level
  termurah yang menangkapnya, dan kenapa?
- **Pertanyaan varian:** Aturan baru: order yang umurnya lewat 24 jam tidak boleh dibayar. Di level
  mana kamu menguji batas tepat 24 jam, dan kenapa automation API kurang cocok?
- **Kriteria tuntas:** (a) slice repository dengan database nyata: repository yang di-mock tidak
  menjalankan SQL. (b) automation API, atau sekadar menaikkan rilisan: tes JVM berjalan dengan JDK
  mesin build, bukan runtime di image, jadi container baru gagal (`UnsupportedClassVersionError`).
  (c) slice controller: pemetaan error bagian dari lapisan web, service cukup di-mock. Varian: unit
  test service dengan `Clock` tetap. Lewat HTTP, tes tidak bisa mengatur jam service atau umur order
  dan tidak mungkin menunggu sehari.
- **Jawaban keliru yang lazim:** "Automation API paling nyata, pakai itu untuk semuanya."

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
