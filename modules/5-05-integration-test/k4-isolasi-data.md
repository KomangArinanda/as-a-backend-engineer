# K4. Isolasi data, urutan, dan bahaya `@Transactional` di tes integrasi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di tes integrasi dengan `RANDOM_PORT`, **server berjalan di thread dan koneksi
  database lain**. Transaksi tes tidak mencakup apa yang dikerjakan server. Karena itu
  `@Transactional` di tes **tidak membersihkan** data yang dibuat lewat HTTP, dan data yang
  kamu tanam di dalam transaksi tes **tidak terlihat** oleh server. Bersihkan data secara eksplisit.
- **Mekanisme:** (1) **Rollback tes hanya untuk koneksi tes.** Slice data (5-04) memakainya
  dengan benar karena tes dan repository satu thread. Di integrasi, request lewat Tomcat,
  service membuka transaksinya sendiri, dan **commit sungguhan**. Rollback tes tidak menyentuhnya.
  (2) **Data tes tidak terlihat server.** Baris yang kamu `INSERT` di transaksi tes belum
  di-commit, jadi `SELECT` dari server tidak melihatnya (hasilnya 404 atau FK gagal). (3) **Bug
  tertutup.** Dengan `@Transactional`, tes dan kode yang dipanggilnya berbagi satu sesi
  Hibernate. Lazy loading yang gagal di produksi (`LazyInitializationException`) menjadi hijau
  di tes. Commit yang gagal tidak pernah terjadi karena tidak ada commit. (4) **Jebakan kunci.**
  `TRUNCATE` di `@BeforeEach` pada tes `@Transactional` menahan kunci tabel sampai tes selesai,
  sehingga query server menunggu kunci itu dan tes menggantung (sudah diperiksa lewat
  `pg_stat_activity`: query server berstatus menunggu `relation`, sesi tes `idle in transaction`).
  Kelas dasar kita melewati `TRUNCATE` bila `TestTransaction.isActive()`. (5) **Pola benar.**
  Bersihkan di `@BeforeEach` dengan `TRUNCATE ... RESTART IDENTITY CASCADE` (id deterministik),
  tanam data sendiri per tes lewat `JdbcTemplate`, tanpa `@Transactional`, tanpa bergantung urutan.
- **Analogi:** Kamu mencoret catatan di kertas pribadi lalu menyuruh kasir mencocokkannya:
  kasir hanya melihat buku kas resmi. Analogi ini berhenti di satu titik: di slice data, kamu
  dan kasir memakai buku yang sama, itulah kenapa rollback di sana bekerja.
- **Contoh konkret:** `K4Test` punya tiga kelas dalam. Tanpa transaksi tes, membaca `getItems()`
  gagal dengan `LazyInitializationException` (seperti produksi). Dengan `@Transactional`, tes yang
  sama hijau. Dan pelanggan yang ditanam di transaksi tes dijawab server dengan 404.
- **Salah kaprah umum:** (1) "`@Transactional` di tes pasti membersihkan data." Hanya untuk
  yang dikerjakan di thread tes. (2) "Tes hijau dengan `@Transactional` berarti transaksi
  produksi benar." Ia menutupi lazy loading dan commit. (3) "Cukup `deleteAll` di akhir tes."
  Tes yang gagal di tengah melewatinya. Bersihkan **sebelum** tes.
- **Pendalaman:** [S] `@Sql` untuk data awal. [S] `MockMvc` dengan `@Transactional` itu sah untuk
  slice, bukan untuk membuktikan commit. [B] Database per kelas lewat template database.
- **Studi kasus halaman:** `DELETE FROM` tidak mengembalikan sequence, jadi tes yang menulis
  `customerId` 1 hijau sendirian dan 404 bila jalan sesudah tes lain.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kelas tes `RANDOM_PORT` diberi `@Transactional`. Satu tes menanam pelanggan dan
  order `BARU` lewat `JdbcTemplate`, menstub gateway `503`, memanggil `POST /orders/{id}/bayar`,
  lalu hanya menegaskan status order di database masih `BARU`. Hijau. Apa yang sebenarnya
  dibuktikan, dan asersi apa yang akan membongkarnya?
- **Pertanyaan varian:** Rekan menyingkat pembersihan menjadi
  `TRUNCATE orders RESTART IDENTITY CASCADE`. Tes mana yang mulai gagal, dan kenapa?
- **Kriteria tuntas:** Tidak membuktikan penanganan gagal bayar. Order belum di-commit, server
  tidak melihatnya dan menjawab `404`, gateway tidak pernah dipanggil, jadi status tetap `BARU`
  karena tidak ada yang menyentuhnya. Terbongkar dengan menegaskan respons `502` atau `verify`
  panggilan ke `/payments` (dua kali di profil tes). Perbaikan: buang `@Transactional`, data
  ter-commit, pembersihan eksplisit.
  Varian:
  `CASCADE` hanya ikut ke tabel yang merujuk `orders` (`order_items`), `customers` tidak. Tes kedua
  yang menanam email sama gagal `duplicate key` pada `customers_email_key` (dan id tidak lagi 1).
- **Jawaban keliru yang lazim:** "Tambahkan `@Commit` supaya datanya terlihat." (Itu menambah
  data bocor.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiga tes di `K4Test`. Mana yang melempar
  `LazyInitializationException`? Mana yang hijau padahal produksi akan gagal? Apa status HTTP
  untuk pelanggan yang ditanam di transaksi tes?
- **Perintah:**
  ```
  cd ~/labs/spring/5-05
  cat > src/test/java/lab/idp/toko/K4Test.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.assertj.core.api.Assertions.assertThatThrownBy;

  import org.hibernate.LazyInitializationException;
  import org.junit.jupiter.api.Nested;
  import org.junit.jupiter.api.Test;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.http.MediaType;
  import org.springframework.transaction.annotation.Transactional;

  class K4Test extends IntegrationTestBase {

      @Autowired OrderRepository orders;

      private Long orderDenganItem() {
          jdbc.update("INSERT INTO customers(email, full_name) VALUES ('a@mail.test', 'A')");
          Long id = jdbc.queryForObject("""
                  INSERT INTO orders(order_no, customer_id, status, total_amount, created_at)
                  VALUES ('ORD-K4', (SELECT id FROM customers), 'BARU', 10000.00, '2026-01-01T00:00:00Z')
                  RETURNING id""", Long.class);
          jdbc.update("INSERT INTO order_items(order_id, product_name, quantity, unit_price) VALUES (?, 'Kopi', 1, 10000.00)", id);
          return id;
      }

      @Nested
      class TanpaTransaksiTes {
          @Test
          void bacaItemDiLuarTransaksi_gagal() {
              Long id = orderDenganItem();
              assertThatThrownBy(() -> orders.findById(id).orElseThrow().getItems().size())
                      .isInstanceOf(LazyInitializationException.class);
              jdbc.execute("TRUNCATE order_items, orders, customers RESTART IDENTITY CASCADE");
          }
      }

      @Nested
      @Transactional
      class DenganTransaksiTes {
          @Test
          void bacaItemDiLuarTransaksiProduksi_hijauPalsu() {
              Long id = orderDenganItem();
              assertThat(orders.findById(id).orElseThrow().getItems()).hasSize(1);
          }
      }

      @Nested
      @Transactional
      class PelangganDiTransaksiTes {
          @Test
          void pelangganBelumCommit_tidakTerlihatServer() {
              jdbc.update("INSERT INTO customers(email, full_name) VALUES ('b@mail.test', 'B')");
              http.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                      .body("{\"customerId\":1,\"items\":[{\"produk\":\"Kopi\",\"jumlah\":1,\"harga\":1000.00}]}")
                      .exchange().expectStatus().isNotFound();
          }
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest='K4Test*' > k4.log 2>&1
  grep -E "Tests run:|BUILD" k4.log | cut -c1-120
  ```
- **Hasil diharapkan:** `Tests run: 3, Failures: 0, Errors: 0` dan `BUILD SUCCESS`. Ketiganya
  hijau karena masing-masing **menegaskan** perilaku itu: yang pertama menegaskan exception
  lazy loading, yang kedua menegaskan bahwa di dalam transaksi tes lazy loading diam-diam bekerja
  (hijau palsu), yang ketiga menegaskan 404.
- **Gerbang 2:** Kalau mentee ingin memakai `@Transactional` untuk mempercepat: tanya "koneksi
  siapa yang di-rollback, dan siapa yang melakukan commit untuk request HTTP?"
