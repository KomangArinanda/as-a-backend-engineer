# K2. Testcontainers: PostgreSQL asli per kelas tes, dan `@ServiceConnection` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Testcontainers menjalankan container Docker dari dalam tes: ia memulai
  PostgreSQL sebelum tes, memberi tahu aplikasi alamatnya, dan menghapusnya sesudah selesai.
  Kamu tidak memasang database di laptop dan tidak ada data sisa.
- **Mekanisme:** Tiga bagian. (1) `PostgreSQLContainer` (paket
  `org.testcontainers.postgresql`): objek yang tahu image mana yang dijalankan. Image kita
  ambil dari `PG_TAG`, jadi tesnya mengikuti versi referensi. (2) `@Testcontainers` dan
  `@Container` (JUnit 5): `@Testcontainers` menambah extension, `@Container` pada field
  **static** memulai container sekali **sebelum tes pertama kelas** dan menghentikannya
  sesudah tes terakhir kelas itu. Testcontainers sendiri memberi container baru **per method**
  untuk field non-static, tetapi bersama `@ServiceConnection` Spring Boot menolaknya:
  `@ServiceConnection field 'pg' must be static`. (3) `@ServiceConnection` (Spring Boot): Boot membaca
  container itu dan mengisi `spring.datasource.url`, user, dan password otomatis. Tanpa
  `@DynamicPropertySource` dan tanpa menyalin port. Port host-nya acak, jadi tidak bentrok
  dengan PostgreSQL di laptopmu. Di belakang layar ada container kecil bernama **Ryuk** yang
  menghapus container tes bila JVM mati mendadak (TODO(verify): dicoba dengan mematikan JVM paksa). Prasyarat: Docker daemon hidup dan bisa dijangkau
  user yang menjalankan tes. Waktu
  start pertama kurang lebih beberapa detik per kelas, bergantung mesin dan image sudah ada
  atau belum. Satu container per kelas berarti **data bersih tiap kelas**, tetapi tes di
  kelas yang sama berbagi database yang sama (K3).
- **Analogi:** Menyewa laboratorium sekali pakai: bersih saat masuk, dibongkar saat keluar.
  Analogi ini berhenti di satu titik: lab itu dipakai bergantian oleh semua tes di satu
  kelas, jadi kalau satu tes meninggalkan kotoran, tes berikutnya yang kena (K3).
- **Contoh konkret:** `K2Test` menyalakan container, mencetak nama produk database, id
  container, dan label `org.testcontainers`. Setelah JVM selesai, `docker inspect` terhadap id
  itu gagal: container sudah tidak ada.
- **Salah kaprah umum:** (1) "Container dipakai ulang antar kelas otomatis." Tidak: tiap
  kelas dengan field `static` sendiri membuat container sendiri. Berbagi container
  (pola singleton, atau opsi reuse) lebih cepat tetapi harus kamu bersihkan sendiri.
  (2) "Port-nya 5432." Port host acak. (3) "Kalau Docker mati, tes hijau karena dilewati."
  Bawaannya gagal: `initializationError`, dengan
  log `Could not find a valid Docker environment`. Dengan
  `@Testcontainers(disabledWithoutDocker = true)` tes dilewati (`Skipped`) dan build sukses,
  artinya SQL tidak diuji.
- **Pendalaman:** [S] Pola container singleton bersama untuk seluruh suite. [S] Bean
  `@ServiceConnection` di `@TestConfiguration` (pola yang dibuat Initializr). [B] Reuse
  container antar run.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tes repository menyimpan tiga pesanan, dan `./mvnw test` sudah selesai
  hijau. Rekanmu ingin memeriksa barisnya dengan `psql` ke `localhost:5432`. Apa yang akan ia
  temukan, kenapa, dan kapan data itu sebenarnya masih bisa dilihat dari luar?
- **Pertanyaan varian:** Rekanmu "supaya eksplisit" menghapus `@ServiceConnection` dan
  menulis `spring.datasource.url=jdbc:postgresql://localhost:5432/test` di properti tes.
  `@Container` dan `Replace.NONE` tetap. Apa yang terjadi di laptop yang punya PostgreSQL di
  port 5432, dan apa di mesin CI yang tidak punya?
- **Kriteria tuntas:** Baris tes tidak ada di sana: `5432` adalah port di dalam container, port
  di laptop dipilih acak (kalau ada yang menjawab di 5432, itu database lain). Container sudah
  dihentikan dan dihapus sesudah kelas tes selesai, beserta datanya. Dari luar hanya bisa
  dilihat selagi container hidup (mis. tes dijeda dengan debugger), lewat port acaknya, dan
  hanya baris yang sudah di-commit.
  Varian: tes tidak lagi memakai container (port-nya acak). Di laptop ia
  tersambung ke database lokal, dan `schema.sql` dijalankan di sana (skrip itu menghapus
  tabel). Di CI: koneksi ditolak atau autentikasi gagal. Container menyala tanpa dipakai.
- **Jawaban keliru yang lazim:** "Datanya tersimpan di PostgreSQL port 5432."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Setelah `K2Test` selesai, berapa container yang
  masih ada milikmu? Berapa lama ia hidup? Apa isi label `org.testcontainers`?
- **Perintah:**
  Catat dulu container yang sudah ada, supaya kita bisa membandingkan:
  ```
  docker ps -a -q | sort > container-awal.txt
  ```
  ```
  cat > src/test/java/lab/idp/toko/K2Test.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;

  import javax.sql.DataSource;
  import org.junit.jupiter.api.Test;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
  import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
  import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
  import org.testcontainers.junit.jupiter.Container;
  import org.testcontainers.junit.jupiter.Testcontainers;
  import org.testcontainers.postgresql.PostgreSQLContainer;

  @DataJpaTest
  @AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
  @Testcontainers
  class K2Test {

      @Container
      @ServiceConnection
      static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

      @Autowired DataSource dataSource;
      @Autowired CustomerRepository customers;

      @Test
      void databaseYangDipakaiAdalahPostgresDiContainer() throws Exception {
          try (var c = dataSource.getConnection()) {
              System.out.println(">> produk=" + c.getMetaData().getDatabaseProductName());
              System.out.println(">> id=" + pg.getContainerId());
              System.out.println(">> label=" + pg.getContainerInfo().getConfig().getLabels().get("org.testcontainers"));
              assertThat(c.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
          }
      }

      @Test
      void simpanDanBaca() {
          customers.save(new Customer("a@mail.test", "A"));
          assertThat(customers.findByEmail("a@mail.test")).isPresent();
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K2Test 2>&1 | tee k2.log | grep -E ">>|Tests run:|BUILD"
  ID=$(grep -o '>> id=[0-9a-f]*' k2.log | cut -d= -f2)
  docker inspect "$ID" > /dev/null 2>&1; echo "inspect kode keluar: $?"
  sleep 15; docker ps -a -q | sort | diff - container-awal.txt && echo "sama dengan awal"
  ```
- **Hasil diharapkan:** `>> produk=PostgreSQL`, satu baris `>> id=` berisi 64 karakter
  heksadesimal, `>> label=true`, lalu `Tests run: 2, Failures: 0` dan `BUILD SUCCESS`.
  `inspect kode keluar: 1` (container sudah hilang, `No such object` disembunyikan). Setelah
  kurang lebih 10 sampai 15 detik (container Ryuk ikut hilang), `sama dengan awal`. Kalau `sleep 15` kurang,
  ulangi `diff` sekali lagi. Waktu tes kurang lebih beberapa detik, bisa lebih lama kalau
  image belum ada di mesinmu.
  TODO(verify): run dengan Docker terjangkau (container, label, Ryuk) dan perbaikan akses Docker
  di studi kasus halaman belum dijalankan ulang (VM penulis: soket Docker hanya untuk root).
- **Gerbang 2:** Kalau mentee ingin "mempercepat" dengan satu container untuk semua: tanya
  "siapa yang membersihkan data kelas A sebelum kelas B jalan?" Tunda ke K3.
