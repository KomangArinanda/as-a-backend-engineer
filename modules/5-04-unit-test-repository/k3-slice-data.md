# K3. Slice data: `@DataJpaTest`, skema, `validate`, dan isolasi data [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `@DataJpaTest` memuat **hanya** lapisan data (entity, repository, JPA,
  `JdbcTemplate`, `TestEntityManager`), bukan service dan controller. Ia cepat dan fokus.
  Tiga hal yang harus kamu atur sendiri: **database mana** yang dipakai, **dari mana skema**
  datang, dan **bagaimana data antar tes dibersihkan**.
- **Mekanisme:** (1) **Database.** Slice bisa mengganti `DataSource` dengan database
  tertanam bila ada di classpath (H2 di lab ini). Bawaan versi referensi `NON_TEST`: container
  lewat `@ServiceConnection` tidak diganti, sedangkan URL biasa di properti atau variabel
  lingkungan diganti H2. Tetap tulis `@AutoConfigureTestDatabase(replace = Replace.NONE)`:
  niatnya terbaca, dan perilakunya tidak bergantung cara menyambung (K1). (2) **Skema.** Skema produksi ada di `schema.sql`. Dengan
  `spring.sql.init.mode=always` Boot menjalankannya sebelum JPA mulai, lalu
  `spring.jpa.hibernate.ddl-auto=validate` membuat Hibernate **memeriksa** (bukan membuat)
  bahwa tabel dan kolom yang disebut entity ada dengan tipe yang cocok. Kolom atau tabel yang tidak cocok membuat konteks gagal
  naik, dengan pesan `Schema validation`. Di proyek sungguhan skrip ini diganti migrasi
  Flyway (4-05): kita tidak mengajarkannya di sini. (3) **Isolasi.** Tiap method tes di slice
  berjalan dalam transaksi yang di-**rollback** di akhir (bawaan `@Transactional`), jadi
  data satu tes tidak terlihat di tes lain. Jebakan: `@Commit`, `deleteAll` yang lupa, atau
  tes yang memakai transaksi sendiri (`REQUIRES_NEW`) membuat data bocor. (4) **Persistence
  context.** Setelah `save` lalu `findById` di transaksi yang sama, kamu mendapat objek **yang
  sama** dari cache L1 (4-03), bukan hasil membaca database. Yang berubah di database
  (pembulatan `NUMERIC`, kolom yang tidak ikut di-UPDATE) tidak terlihat. INSERT dengan id
  `IDENTITY` terkirim saat `save`; UPDATE menunggu flush. Pola aman: `flush()` (kirim SQL) lalu `clear()` (kosongkan cache), baru
  baca. Satu hal lagi: tes di package di luar `lab.idp.toko` gagal dengan "Unable to find a
  @SpringBootConfiguration", karena slice mencari kelas aplikasi ke atas dari package tes.
- **Analogi:** Menulis di papan tulis yang dihapus tiap akhir sesi (rollback): bersih, kecuali
  seseorang menulis dengan spidol permanen (`@Commit`). Analogi ini berhenti di satu titik:
  papan tulis tetap menampilkan apa yang baru kamu tulis tanpa membuka lemari arsip (L1),
  jadi kamu harus sengaja membuka arsipnya (`clear`).
- **Contoh konkret:** `K3Test` punya dua tes yang menyimpan email yang sama (lulus keduanya
  karena rollback), satu tes yang membaca objek yang sama dari L1, dan satu yang membacanya
  dari database. Lalu kita merusak mapping (`fullName` jadi `namaLengkap`) dan melihat
  `validate` menolak naik.
- **Salah kaprah umum:** (1) "`@DataJpaTest` otomatis memakai database aslimu." Ia memakai
  database tertanam bila DataSource-nya bukan database tes. (2) "`ddl-auto=create` membuat skema tes
  yang sama dengan produksi." Hibernate tidak tahu CHECK dan indeks yang kamu tulis tangan.
  (3) "Data tes bersih karena container baru." Hanya antar **kelas**, bukan antar method.
- **Pendalaman:** [S] `@Sql` untuk data awal per tes. [S] `@DirtiesContext` dan ongkosnya.
  [B] `TRUNCATE ... RESTART IDENTITY` sebagai pembersihan eksplisit.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kolom nama anggota dipetakan `@Column(updatable = false)` tanpa sengaja.
  Tes: simpan anggota, ubah nama, `saveAndFlush`, `findById`, tegaskan nama baru. Hijau. Di
  produksi nama tidak pernah berubah. Jelaskan, lalu perbaiki tesnya.
- **Pertanyaan varian:** `schema.sql` menambah kolom `NOT NULL` tanpa default di satu tabel,
  entity belum punya field-nya. Apakah `validate` menolak? Tes mana yang merah, dan kapan?
- **Kriteria tuntas:** UPDATE tidak menyertakan kolom itu, tetapi `findById` menyerahkan
  objek yang sama dari L1 yang sudah berisi nama baru. Perbaikan tes: `clear` sebelum membaca
  (tes jadi merah), baru perbaiki pemetaannya. Varian: `validate` lolos karena ia berangkat
  dari entity, kolom tambahan tidak diperiksa. Tes yang menyisipkan baris ke tabel itu gagal
  saat INSERT dengan pelanggaran not-null; tes yang tidak menyisipkan tetap hijau.
- **Jawaban keliru yang lazim:** "`saveAndFlush` sudah cukup, berarti dibaca dari database."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Empat tes di `K3Test`. Apakah dua tes pertama (email
  sama) lulus bersama? Apa beda `isSameAs` dan `isNotSameAs` di dua tes terakhir? Apa yang terjadi
  kalau `fullName` diganti `namaLengkap` di `Customer`?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/toko/K3Test.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;

  import org.junit.jupiter.api.Test;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
  import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
  import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
  import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
  import org.testcontainers.junit.jupiter.Container;
  import org.testcontainers.junit.jupiter.Testcontainers;
  import org.testcontainers.postgresql.PostgreSQLContainer;

  @DataJpaTest
  @AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
  @Testcontainers
  class K3Test {

      @Container
      @ServiceConnection
      static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

      @Autowired TestEntityManager em;
      @Autowired CustomerRepository customers;

      @Test
      void isiLaluRollback_pertama() {
          customers.saveAndFlush(new Customer("sama@mail.test", "Sama"));
          assertThat(customers.count()).isEqualTo(1);
      }

      @Test
      void isiLaluRollback_kedua() {
          customers.saveAndFlush(new Customer("sama@mail.test", "Sama"));
          assertThat(customers.count()).isEqualTo(1);
      }

      @Test
      void tanpaClear_yangDibacaObjekSama() {
          var simpan = customers.save(new Customer("a@mail.test", "A"));
          var baca = customers.findById(simpan.getId()).orElseThrow();
          assertThat(baca).isSameAs(simpan);
      }

      @Test
      void denganClear_dibacaDariDatabase() {
          var simpan = customers.save(new Customer("a@mail.test", "A"));
          em.flush();
          em.clear();
          var baca = customers.findById(simpan.getId()).orElseThrow();
          assertThat(baca).isNotSameAs(simpan);
          assertThat(baca.getFullName()).isEqualTo("A");
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K3Test 2>&1 | grep -E "Tests run:|BUILD"
  cp src/main/java/lab/idp/toko/Customer.java Customer.asli
  sed -i.bak 's/private String fullName;/private String namaLengkap;/; s/this.fullName = fullName/this.namaLengkap = fullName/; s/return fullName;/return namaLengkap;/' src/main/java/lab/idp/toko/Customer.java
  ./mvnw test -Dtest=K3Test > k3.log 2>&1
  grep -m1 -oE "Schema validation: [^;]*" k3.log; grep -E "Tests run:|BUILD" k3.log | tail -2
  cp Customer.asli src/main/java/lab/idp/toko/Customer.java
  rm -f src/main/java/lab/idp/toko/Customer.java.bak Customer.asli k3.log
  ```
- **Hasil diharapkan:** Run pertama: `Tests run: 4, Failures: 0` dan `BUILD SUCCESS`. Run kedua
  (mapping dirusak): pesan `Schema validation: missing column [nama_lengkap] in table
  [customers]`, lalu `Tests run: 4, Failures: 0, Errors: 4` dan `BUILD FAILURE`: keempat tes
  error karena konteks tidak bisa naik, sebelum isi tes dijalankan. Kode dikembalikan dari `Customer.asli`.
- **Gerbang 2:** Kalau mentee menghapus `validate` supaya tes lolos: tanya "apa yang
  sekarang menjaga entity dan tabel tetap sejalan?"
