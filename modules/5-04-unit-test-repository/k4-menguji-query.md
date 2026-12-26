# K4. Menguji query: derived method, `@Query`, JOIN FETCH, constraint, paging, `@Version` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tes repository menanam data yang **sengaja** mengandung jebakan (satu baris yang
  harus ikut, beberapa yang harus tidak ikut, satu di tepi batas), memanggil query, dan
  menegaskan **isi dan urutan** hasilnya. Untuk constraint: melanggarnya dan menegaskan
  exception yang tepat, termasuk nama constraint-nya.
- **Mekanisme:** (1) **Query.** Derived method (`findByStatusOrderByCreatedAtDesc`) dan
  `@Query` (JPQL atau native) sama-sama diuji dengan data jebakan. Satu baris yang tepat di
  batas (`created_at == batas`) menangkap `<` yang tertukar `<=`. Satu baris berstatus lain
  menangkap filter status yang hilang. Dua baris dengan waktu berbeda menangkap urutan yang
  salah (tanpa `order by`, PostgreSQL boleh mengembalikan urutan apa pun). (2) **JOIN
  FETCH.** Tegaskan relasinya sudah terisi tanpa memicu query baru:
  `PersistenceUnitUtil.isLoaded(entity, "items")`. (3) **Constraint.** UNIQUE, CHECK, dan FK
  ditegakkan database. Kita memancing pelanggarannya dan menegaskan
  `DataIntegrityViolationException` (terjemahan Spring) dengan `hasMessageContaining` pada
  **nama constraint** (`orders_order_no_key`), supaya tes tidak lulus karena constraint lain.
  Pelanggaran baru muncul saat SQL dikirim: INSERT dengan id `IDENTITY` langsung terkirim,
  UPDATE dan DELETE bisa tertunda, jadi pakai `saveAndFlush` atau `flush()`. Query
  `@Modifying` menulis langsung ke tabel dan melewati L1: `clear` sebelum membaca ulang. Untuk
  FK dan delete, bersihkan persistence context lebih dulu: Hibernate sendiri menolak
  menghapus entity yang masih dirujuk objek di L1, sebelum database ikut campur. (4)
  **Paging dan urutan.** `Pageable` dengan `Sort` eksplisit. Tegaskan `getTotalElements`,
  `getTotalPages`, dan isi halaman ke-2 persis. Urutan harus ditentukan (tie-breaker) supaya tes
  deterministik. (5) **`@Version`.** Kolom `version` naik tiap update. Update dari salinan
  usang gagal dengan `ObjectOptimisticLockingFailureException`. Kamu memancingnya dengan
  menaikkan `version` lewat SQL langsung sementara entity di memori masih memegang angka lama.
- **Analogi:** Memeriksa mesin filter dengan menuang campuran yang kamu tahu isinya: kerikil
  besar, kecil, dan satu yang pas di lubang. Yang lolos harus yang kamu duga. Analogi ini berhenti
  di satu titik: filter tidak melempar exception, sedangkan database melempar exception yang
  namanya bisa kamu periksa.
- **Contoh konkret:** `K4Test`: dua pesanan `BARU` (tiga hari dan lima menit lalu), query
  kedaluwarsa harus mengembalikan yang lama saja. Lalu dua `saveAndFlush` dengan `order_no`
  sama, dan constraint yang menolak harus bernama `orders_order_no_key`.
- **Salah kaprah umum:** (1) "Menegaskan `isNotEmpty()` sudah cukup." Query yang salah
  filter juga mengembalikan sesuatu. Tegaskan isi dan urutan persisnya. (2) "Tes constraint
  cukup `assertThrows(Exception.class)`." Itu lulus untuk constraint mana pun, bahkan
  untuk salah ketik. (3) "Derived method tidak perlu dites karena Spring memeriksanya saat
  start." Spring hanya memeriksa nama properti, bukan makna.
- **Pendalaman:** [S] Menguji query native dengan data bertipe PostgreSQL (JSONB, array).
  [B] Locking pesimistis (`@Lock`) dan dua koneksi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Query "produk yang perlu dipesan ulang": stok **di bawah** stok minimumnya
  sendiri, dan produk tidak diarsipkan. Baris apa yang kamu tanam, mana yang harus ikut, dan
  bug apa yang ditangkap tiap baris yang tidak ikut?
- **Pertanyaan varian:** Tes derived method `deleteByStatus(DIBATALKAN)` menanam tiga pesanan
  `DIBATALKAN`, memanggilnya, lalu menegaskan `count()` nol. Implementasi salah apa yang tetap
  lolos, dan bagaimana datanya kamu ubah?
- **Kriteria tuntas:** Minimal: stok di bawah minimum dan aktif (ikut); stok sama dengan
  minimum (tidak: `<` jadi `<=`); stok di atas minimum (tidak: syarat stok hilang atau
  terbalik); stok di bawah minimum tetapi diarsipkan (tidak: syarat arsip hilang). Bagus bila
  minimum tiap produk berbeda, supaya perbandingan dengan angka tetap ikut ketahuan. Varian:
  menghapus semua pesanan juga lolos. Tanam pesanan berstatus lain yang harus tersisa, lalu
  tegaskan isi yang tersisa persis (sesudah `flush` dan `clear`).
- **Jawaban keliru yang lazim:** "Satu baris yang cocok sudah cukup untuk menguji filter."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua tes di `K4Test`. Berapa baris yang dikembalikan
  query kedaluwarsa? Apa yang berubah di pesan kegagalan kalau `<` di query kamu tukar
  menjadi `>`?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/toko/K4Test.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.assertj.core.api.Assertions.assertThatThrownBy;

  import java.math.BigDecimal;
  import java.time.Instant;
  import org.junit.jupiter.api.Test;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
  import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
  import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
  import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
  import org.springframework.dao.DataIntegrityViolationException;
  import org.testcontainers.junit.jupiter.Container;
  import org.testcontainers.junit.jupiter.Testcontainers;
  import org.testcontainers.postgresql.PostgreSQLContainer;

  @DataJpaTest
  @AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
  @Testcontainers
  class K4Test {

      @Container
      @ServiceConnection
      static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

      static final Instant SEKARANG = Instant.parse("2026-03-01T10:00:00Z");

      @Autowired TestEntityManager em;
      @Autowired CustomerRepository customers;
      @Autowired OrderRepository orders;

      @Test
      void cariBaruSebelum_hanyaYangBaruDanLama() {
          var budi = customers.save(new Customer("budi@mail.test", "Budi"));
          orders.save(new Order("O-LAMA", budi, BigDecimal.TEN, SEKARANG.minusSeconds(3 * 86400)));
          orders.save(new Order("O-SEGAR", budi, BigDecimal.TEN, SEKARANG.minusSeconds(300)));
          em.flush();
          em.clear();

          var hasil = orders.cariBaruSebelum(SEKARANG.minusSeconds(86400));

          assertThat(hasil).extracting(Order::getOrderNo).containsExactly("O-LAMA");
      }

      @Test
      void orderNoKembar_memunculkanDataIntegrityViolation() {
          var budi = customers.save(new Customer("budi@mail.test", "Budi"));
          orders.saveAndFlush(new Order("O-1", budi, BigDecimal.TEN, SEKARANG));

          assertThatThrownBy(() -> orders.saveAndFlush(new Order("O-1", budi, BigDecimal.TEN, SEKARANG)))
                  .isInstanceOf(DataIntegrityViolationException.class)
                  .hasMessageContaining("orders_order_no_key");
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K4Test 2>&1 | grep -E "Tests run:|BUILD"
  R=src/main/java/lab/idp/toko/OrderRepository.java
  cp $R OrderRepository.asli
  sed -i.bak 's/o.createdAt < :batas/o.createdAt > :batas/' $R
  ./mvnw test -Dtest=K4Test 2>&1 | grep -E "Tests run:|Expecting|O-SEGAR|O-LAMA" | head -8
  cp OrderRepository.asli $R
  rm -f $R.bak OrderRepository.asli
  ```
- **Hasil diharapkan:** Run pertama: `Tests run: 2, Failures: 0` dan `BUILD SUCCESS`. Run kedua:
  `Failures: 1`, dengan pesan AssertJ `Expecting actual:` berisi `["O-SEGAR"]` dan harapan
  `["O-LAMA"]`: query terbalik mengembalikan pesanan yang salah. Kode dikembalikan.
- **Gerbang 2:** Kalau mentee menulis `assertThat(hasil).isNotEmpty()`: balikkan `<` dan
  tanya "apakah tesmu merah? Kenapa?"
