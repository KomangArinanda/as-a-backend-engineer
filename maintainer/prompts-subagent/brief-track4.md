# Brief tambahan Track 4 (Spring Boot: Fondasi)

Baca DULU brief umum `<REPO>/maintainer/prompts-subagent/brief-common.md` (aturan penulisan, format
berkas, verifikasi wajib, keselamatan Docker, larangan git, laporan akhir). Di brief itu, bagian "Konvensi bersama Track 3"
dan semua rujukan ke `track: 3`, `~/labs/db` sebagai folder kerja, dan seed `transactions` TIDAK berlaku untuk Track 4.
Pakai `track: 4` di frontmatter dan konvensi di bawah ini. Direktori scratch menjalankan lab:
`<SCRATCH>/labs/<id modul>`.

## Sumber dan modul dasar
- Slide: `/Users/komangarinanda/Downloads/IDP 2027 - Week 4.pptx.txt` (Spring) dan `... Week 3.pptx.txt` (JPA, N+1, Flyway;
  hanya untuk 4-03 sampai 4-05). Slide mengandung kesalahan; koreksinya ada di `maintainer/roadmap-track-3-6.md`.
- Modul yang sudah jadi dan boleh dirujuk (tulis id modulnya): 1-01 (Maven, starter, jar), 2-02 K7 (anotasi, reflection,
  proxy, self-invocation), 2-05 (Strategy, Factory, Builder, Singleton, Decorator), 2-04 (thread pool), 3-01 (Compose dan
  PostgreSQL), 3-02 (skema customers/orders/order_items), 3-07 (transaksi dan locking). Baca k*.md modul yang kamu rujuk.
- Baca juga contoh modul yang sudah jadi untuk format: `modules/3-04-index-dasar/` dan `modules/3-07-transaksi-dan-locking/`.

## Versi
- Java dan Spring Boot sesuai README "Versi referensi" (JANGAN menulis nomor versi di `.md`; lint melarang).
- Banyak tutorial dan slide ditulis untuk seri Spring Boot yang lebih lama. Seri referensi baru (modular starter, perubahan
  package Jackson, Hibernate versi baru, anotasi test pengganti). VERIFIKASI pada versi referensi: nama starter, package,
  properti, anotasi. Bila slide salah untuk versi referensi, ajarkan yang benar dan catat di laporan akhir.

## Konvensi proyek lab
- Tiap modul self-contained. Folder kerja mentee: `~/labs/spring/<id modul>/` (mis. `~/labs/spring/4-01/`). Proyek dibuat dari
  Initializr:
  `curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=21 -d groupId=lab.idp -d artifactId=<nama> -d packageName=lab.idp.<nama> -d dependencies=<daftar> -o x.zip && unzip -q x.zip`
  dengan `BOOT_VERSION` diisi mentee dari tabel README ("export BOOT_VERSION=<isi dari README>"). Jalankan dengan `./mvnw`.
- Kode yang menjadi target belajar ditulis mentee lewat `cat > ... <<'EOF'` (blok menjorok, gaya modul sebelumnya).
  Boleh ada folder `aset/` di modulmu berisi berkas pendukung yang BUKAN target belajar (skrip, data, pom tambahan), disalin
  mentee dengan satu perintah `cp`. Jaga jumlah berkas kecil.
- Database (modul yang butuh): pakai server dari modul 3-01 di `~/labs/db` (compose, `.env`, volume sudah ada) dan buat
  database terpisah `idpspring` (seperti 3-02 membuat `idpmodel`). Domain: `customers`, `orders`, `order_items` mengikuti
  skema target 3-02 (id BIGSERIAL, email unik, status CHECK, total NUMERIC, snapshot harga). Rahasia (password, host, port)
  lewat variabel lingkungan, bukan literal di berkas yang akan di-commit. Datasource: `jdbc:postgresql://localhost:${DB_PORT}/idpspring`.
- Verifikasi dengan `curl`, log aplikasi, dan psql. TIDAK ada tes otomatis di Track 4 (testing ada di Track 5), kecuali
  satu tes yang disediakan di 4-06 untuk ArchUnit. Jangan mengajarkan JUnit/Mockito di sini.
- Dependency Maven diunduh dari jaringan; waktu build pertama bisa menit. Tulis itu di modul.

## Keselamatan tambahan (selain Docker di brief umum)
- Di mesin ini ada proses dan container milik pengguna (mis. container `my-app`, `postgres`, `redis`, `mysql-local`, dan
  mungkin proses `java`). JANGAN menyentuhnya. Jangan `pkill java`. Jalankan aplikasi Spring-mu di latar belakang, catat PID-nya,
  dan hentikan HANYA PID itu (dan anaknya) di akhir. Port aplikasi: pakai `--server.port=58<nn>0` unik per modul (mis. 4-01 ->
  58010, 4-02 -> 58020, ...). Port DB: 5644x unik per modul (`DB_PORT`). Project Compose: `idp-lab-<id modul>`.
- Di akhir pastikan: tidak ada proses `java` milikmu tersisa, tidak ada container/volume/network `idp-lab-*`.
- Jangan mengubah berkas di luar `modules/<id modulmu>/` selain `modules/index.md` (lewat `make-catalog.sh`). Jangan menyentuh
  README dan roadmap (aku yang mengubahnya).

## Lint dan selesai
Sama seperti brief umum. Tambah: `est_time` tidak lebih dari sekitar 300m dan semua konsep muat dalam satu lab dan satu Break-it.
Catat di laporan akhir: temuan yang berbeda dari slide, klaim yang berubah karena versi referensi, dan apa yang belum bisa
diverifikasi.
