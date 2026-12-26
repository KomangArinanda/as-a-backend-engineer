# K1. Kenapa database nyata: H2, mock, dan PostgreSQL asli [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tes repository harus menjalankan SQL di database yang **sama jenisnya** dengan
  produksi. Mock repository tidak menjalankan SQL (5-02 K5). H2 atau database tertanam lain
  menjalankan SQL, tetapi **dialek, tipe, dan constraint-nya berbeda**, jadi ia bisa hijau
  padahal PostgreSQL merah, atau sebaliknya. Harga database nyata: tes lebih lambat dan
  butuh Docker.
- **Mekanisme:** Tiga pilihan. (1) Mock: tidak ada SQL yang jalan. (2) H2 (mode bawaan):
  cepat, tanpa Docker, tetapi skema biasanya dibuat Hibernate dari entity (`create-drop`):
  UNIQUE dan FK dari anotasi ikut, sedangkan CHECK buatan tangan, indeks ekspresi atau
  parsial, dan `ON DELETE CASCADE` di `schema.sql` tidak. Query native bisa memakai sintaks
  yang tidak dikenal H2 (`interval '24 hours'`, `->>` pada JSONB), atau dikenal tetapi bekerja
  lain (urutan NULL: H2 menaruhnya di awal pada `order by` naik, PostgreSQL di akhir). Tidak
  semua fungsi PostgreSQL gagal: H2 versi referensi mengenal `ILIKE` dan `date_trunc`. (3) PostgreSQL
  asli di container: skema produksi, dialek produksi, semua constraint ikut. Yang kamu bayar:
  start container (kurang lebih beberapa detik), dan Docker harus ada. Aturan praktis: tes
  yang tujuannya membuktikan SQL dan skema memakai (3). Mode kompatibilitas H2
  (`MODE=PostgreSQL`) mendekatkan, tetapi tidak menyamakan.
- **Analogi:** Gladi resik di panggung tiruan: pas, tetapi lampu dan pintunya tidak sama
  dengan gedung pertunjukan. Analogi ini berhenti di satu titik: panggung tiruan murah dan
  cepat dibangun, sedangkan gladi di gedung asli bisa dijadwalkan otomatis (container).
- **Contoh konkret:** `K1Test` memakai H2 (bawaan `@DataJpaTest` bila H2 ada di classpath).
  Total pesanan `-5` diterima, padahal skema produksi punya `CHECK (total_amount >= 0)`.
  Query `cariBaruLebihDari24JamNative` memakai `interval '24 hours'` dan meledak di H2,
  padahal valid di PostgreSQL.
- **Salah kaprah umum:** (1) "H2 cukup karena JPA itu database-agnostik." Entity-nya
  agnostik, SQL native dan skema tidak. (2) "Kalau tes H2 hijau, aman." Hijau di H2 hanya
  membuktikan sesuatu tentang H2. (3) "Container terlalu lambat untuk unit test." Satu
  kelas butuh kurang lebih beberapa detik, dan itu harga satu-satunya bukti SQL kita benar.
- **Pendalaman:** [S] Mode `MODE=PostgreSQL` di H2 dan batasnya. [B] Memakai dump skema
  produksi sebagai skema tes.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu menambah pencarian produk dengan query native pada kolom JSONB
  (`atribut ->> 'warna' = :warna`). Tesnya di H2 `MODE=PostgreSQL` merah, jadi ia mengusulkan
  me-mock repository. Apa yang dibuktikan oleh hasil merah itu, apa yang dibuktikan tes
  ber-mock nanti, dan tes apa yang kamu tulis (database, skema, data)?
- **Pertanyaan varian:** Tes di H2 menegaskan bahwa pesanan yang `dibayar_pada`-nya kosong
  muncul paling atas (`order by dibayar_pada`), hijau. Di produksi (PostgreSQL) ia muncul
  paling bawah. Kenapa, dan apa yang kamu ubah di query dan di tes?
- **Kriteria tuntas:** Merah di H2 hanya membuktikan H2 tidak bisa menjalankan query itu,
  bukan bahwa query-nya salah atau benar. Mock tidak menjalankan SQL sama sekali. Tes:
  PostgreSQL di container dengan versi utama produksi, `schema.sql` produksi, produk yang
  harus cocok dan yang tidak (warna lain, tanpa kunci `warna`), tegaskan isi persis. Varian:
  urutan NULL bawaan berbeda (H2 awal, PostgreSQL akhir untuk urutan naik). Tulis maunya
  secara eksplisit (`nulls first` atau `nulls last`) dan uji di PostgreSQL dengan baris
  kosong dan berisi.
- **Jawaban keliru yang lazim:** "Pakai H2 dengan `MODE=PostgreSQL`, maka sama persis."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `K1Test` punya tiga tes dan memakai H2. Tes mana yang
  akan gagal, dan tes mana yang lulus padahal seharusnya gagal kalau skemanya milik produksi?
- **Perintah:**
  Tulis tesnya. Kita menimpa dua properti supaya Hibernate membuat
  skema sendiri di H2 (properti bawaan kita untuk PostgreSQL tidak cocok di sini):
  ```
  cat > src/test/java/lab/idp/toko/K1Test.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.assertj.core.api.Assertions.assertThatCode;

  import java.math.BigDecimal;
  import java.time.Instant;
  import javax.sql.DataSource;
  import org.junit.jupiter.api.Test;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

  @DataJpaTest(properties = {"spring.sql.init.mode=never", "spring.jpa.hibernate.ddl-auto=create-drop"})
  class K1Test {

      @Autowired DataSource dataSource;
      @Autowired CustomerRepository customers;
      @Autowired OrderRepository orders;

      @Test
      void databaseYangDipakai() throws Exception {
          try (var c = dataSource.getConnection()) {
              System.out.println(">> produk=" + c.getMetaData().getDatabaseProductName());
          }
      }

      @Test
      void totalNegatif_diterimaH2() {
          var budi = customers.save(new Customer("budi@mail.test", "Budi"));
          assertThatCode(() -> orders.saveAndFlush(new Order("K1-001", budi, new BigDecimal("-5"), Instant.parse("2026-03-01T10:00:00Z"))))
                  .doesNotThrowAnyException();
      }

      @Test
      void queryNative_dijalankanDiH2() {
          assertThat(orders.cariBaruLebihDari24JamNative()).isEmpty();
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K1Test 2>&1 | grep -E ">>|Tests run:|Cannot parse|BUILD"
  ```
- **Hasil diharapkan:** Baris `>> produk=H2`. Dua tes lulus: `totalNegatif_diterimaH2`
  (H2 menerima total negatif: tidak ada CHECK) dan `databaseYangDipakai`. Satu tes error:
  `queryNative_dijalankanDiH2`, dengan pesan berisi `Cannot parse "INTERVAL" constant`.
  Ringkasan `Tests run: 3, Failures: 0, Errors: 1` dan `BUILD FAILURE`. Kegagalan ini
  disengaja. Di K3 tes yang sama kita jalankan di PostgreSQL asli.
- **Gerbang 2:** Kalau mentee berkata "ganti SQL-nya supaya H2 mengerti": tanya "lalu SQL
  mana yang berjalan di produksi, dan siapa yang mengujinya?"
