# K5. Mengukur N+1 di tes: statistik Hibernate sebagai tes regresi [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** N+1 (4-03) tidak mengubah hasil, hanya jumlah SQL. Tes biasa yang menegaskan
  isi hasil tetap hijau. Untuk menjaganya, tes **menghitung jumlah statement** dan
  menegaskan angkanya. Itu tes regresi performa query: murah, deterministik, tidak
  bergantung kecepatan mesin.
- **Mekanisme:** Nyalakan `hibernate.generate_statistics=true` (sudah ada di
  `application.properties` tes). Ambil `Statistics` dari `SessionFactory`
  (`emf.unwrap(SessionFactory.class).getStatistics()`). Siapkan data, lalu `flush` dan
  `clear` (supaya INSERT dan cache L1 tidak ikut terhitung), panggil `stat.clear()`, jalankan
  kode yang diukur, dan baca `getPrepareStatementCount()`. Untuk daftar N pesanan yang
  items-nya dibaca satu per satu, angkanya **1 + N** (lazy). Dengan `join fetch`, angkanya
  **1**. Relasi `@ManyToOne` yang dibiarkan eager juga N+1 pada query turunan atau JPQL:
  satu SELECT tambahan per induk **berbeda**, jadi data dengan satu induk menyembunyikannya.
  Penghitung dipakai bersama semua tes pada `SessionFactory` yang sama. Tegaskan angka eksplisit yang kamu pahami, bukan "kurang dari 100". Batas: angka ini
  mengunci jumlah statement, bukan waktu. Query yang satu tetapi lambat butuh `EXPLAIN` (3-03).
- **Analogi:** Struk belanja: kamu tidak menimbang waktu belanjanya, kamu menghitung berapa
  kali kamu bolak-balik ke toko. Analogi ini berhenti di satu titik: satu perjalanan besar
  bisa lebih lambat dari tiga kecil, jadi jumlah saja tidak cukup untuk semua kasus.
- **Contoh konkret:** `K5Test` memasukkan lima pesanan dengan dua item, lalu membaca item
  tiap pesanan lewat dua cara. Kita cetak jumlah statement tiap cara.
- **Salah kaprah umum:** (1) "Tes hijau berarti query efisien." Hasil benar tidak
  menjamin jumlah SQL. (2) "Hitung statement setelah `save` di transaksi yang sama." INSERT
  dan cache L1 mengotori angkanya: `flush`, `clear`, `stat.clear()` dulu. (3) "Tegaskan
  `isLessThan(10)`." Angka longgar tidak menangkap N+1 yang tumbuh pelan.
- **Pendalaman:** [B] `@EntityGraph` dan `@BatchSize` sebagai perbaikan (modul 4-04).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah method mengambil 10 pesanan dengan satu `join fetch` lalu mengubah
  status semuanya. Tes slice-nya menegaskan 1 statement, hijau. Log produksi menunjukkan 11.
  Dari mana bedanya, dan apa yang kamu tambahkan di tes?
- **Pertanyaan varian:** Tes daftar pesanan menegaskan 1 statement (`join fetch` items, hanya
  items yang dibaca). Belakangan halaman itu juga menampilkan nama pelanggan tiap pesanan
  (`LAZY`). Tes tetap hijau, produksi mengirim banyak query. Kenapa, dan bagaimana tes serta
  datanya kamu ubah?
- **Kriteria tuntas:** Tes di-rollback tanpa pernah flush, jadi UPDATE tidak pernah terkirim
  dan tidak terhitung. Tambahkan `flush` sesudah aksi, sebelum membaca penghitung: 1 SELECT +
  10 UPDATE. Varian: tes tidak menyentuh pelanggan, jadi relasi lazy itu tidak pernah dimuat.
  Kode yang diukur harus mengakses apa yang diakses pemanggil asli; datanya beberapa pelanggan
  berbeda; perbaiki query (fetch pelanggan juga) dan tegaskan angkanya.
- **Jawaban keliru yang lazim:** "Nyalakan `show-sql` dan hitung dengan mata."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Lima pesanan, dua item tiap pesanan. Berapa statement
  untuk query biasa lalu baca item? Berapa untuk `join fetch`?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/toko/K5Test.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;

  import jakarta.persistence.EntityManagerFactory;
  import java.math.BigDecimal;
  import java.time.Instant;
  import org.hibernate.SessionFactory;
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
  class K5Test {

      @Container
      @ServiceConnection
      static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

      static final Instant SEKARANG = Instant.parse("2026-03-01T10:00:00Z");

      @Autowired TestEntityManager em;
      @Autowired EntityManagerFactory emf;
      @Autowired CustomerRepository customers;
      @Autowired OrderRepository orders;

      void isiLimaOrderDuaItem() {
          var budi = customers.save(new Customer("budi@mail.test", "Budi"));
          for (int i = 1; i <= 5; i++) {
              var o = new Order("O-" + i, budi, BigDecimal.TEN, SEKARANG.minusSeconds(i * 3600L));
              o.addItem(new OrderItem("Kopi", 1, BigDecimal.TEN));
              o.addItem(new OrderItem("Teh", 1, BigDecimal.TEN));
              orders.save(o);
          }
          em.flush();
          em.clear();
      }

      @Test
      void queryBiasa_lalu_bacaItem() {
          isiLimaOrderDuaItem();
          var stat = emf.unwrap(SessionFactory.class).getStatistics();
          stat.clear();

          orders.findByStatusOrderByCreatedAtDesc(Order.Status.BARU).forEach(o -> o.getItems().size());

          System.out.println(">> query biasa: " + stat.getPrepareStatementCount() + " statement");
      }

      @Test
      void joinFetch_lalu_bacaItem() {
          isiLimaOrderDuaItem();
          var stat = emf.unwrap(SessionFactory.class).getStatistics();
          stat.clear();

          orders.cariDenganItemByEmail("budi@mail.test").forEach(o -> o.getItems().size());

          System.out.println(">> join fetch: " + stat.getPrepareStatementCount() + " statement");
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K5Test 2>&1 | grep -E ">>|Tests run:|BUILD"
  ```
- **Hasil diharapkan:** `>> query biasa: 6 statement` dan `>> join fetch: 1 statement`
  (urutan baris bisa tertukar), lalu `Tests run: 2, Failures: 0` dan `BUILD SUCCESS`.
  Angkanya deterministik (1 + 5 dan 1). Kalau bedanya muncul 2 dan bukan 6, cek `clear()`.
- **Gerbang 2:** Kalau mentee menegaskan angka yang ia ukur dari output tanpa memahaminya:
  tanya "dari mana 6 itu, dan kapan ia menjadi 11?"
