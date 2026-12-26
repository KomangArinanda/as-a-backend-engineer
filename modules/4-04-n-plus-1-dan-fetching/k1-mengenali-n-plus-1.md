# K1. Mengenali N+1: hitung query, jangan menebak [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** N+1 terjadi saat satu query mengambil daftar, lalu tiap elemen memicu query
  lagi untuk relasinya. Dengan dua relasi LAZY (`customer` dan `items`), 50 order menjadi
  **1 + N + N** query. Kodenya benar dan hasilnya benar, jadi kamu tidak melihatnya
  sampai kamu **menghitung**.
- **Mekanisme:** `findAll` hanya mengambil tabel `orders`. `getCustomer().getFullName()`
  mengisi proxy (satu `select` per customer yang belum ada di persistence context), dan
  `getItems().size()` mengisi koleksi (satu `select` per order). Dua alat bukti: log
  `org.hibernate.SQL` (baris yang berulang) dan **statistics**
  (`generate_statistics=true`): `getPrepareStatementCount()` menghitung statement,
  `getEntityLoadCount()` menghitung entity yang dimuat. Jumlah query sebuah N+1 ikut
  **jumlah data**. Query yang sehat konstan.
- **Analogi:** Belanja 50 barang dengan 50 kali jalan ke toko, padahal satu daftar belanja
  cukup. Analogi ini berhenti di satu titik: satu daftar yang terlalu besar juga berat (K2).
- **Contoh konkret:** Hands-on: kelas `Ukur` (dipakai terus sampai Break-it) dan daftar 50
  order. Seed modul ini memberi tiap order customer yang berbeda, supaya angkanya maksimal.
- **Salah kaprah umum:** (1) "Query-nya cepat, jadi tidak masalah." Tiap query membayar
  perjalanan ke database. Di laptop kecil, lewat jaringan dan saat ramai besar. (2) "N+1
  hanya terjadi di loop yang saya tulis." Serialisasi JSON dan `toString` juga loop (K6).
  (3) "N+1 selalu 1 + N." Jumlahnya per relasi yang disentuh. Customer yang sama hanya
  diambil sekali (cache level-1), jadi angkanya bisa lebih kecil di data lain.
- **Pendalaman:** [B] `datasource-proxy` atau `p6spy` untuk menghitung query di luar Hibernate.

## Studi kasus (dipakai di halaman materi)
Slip dapur: `OrderItem.findAll()`, tiap item membaca `getOrder().getCustomer().getFullName()`.
125 item, 50 order, 50 customer: `SQL=101` (1 + 50 + 50), `entity=225`. `join fetch i.order o
join fetch o.customer`: `SQL=1`, `entity=225`. Relasi ke satu objek dihitung per objek berbeda;
koleksi per pemilik. Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Laporan gudang mengambil 200 `Buku` dengan satu query. Tiap buku dibaca nama `penerbit`
  (ManyToOne LAZY) dan jumlah `eksemplar` (OneToMany LAZY). Buku-buku itu berasal dari 8
  penerbit. Berapa statement, dan bagaimana kamu membuktikan angkamu?
- **Pertanyaan varian:** Sebuah pengukuran dijalankan dua kali berturut-turut dalam **satu** transaksi. `SQL=`
  putaran kedua jauh lebih kecil. Apakah N+1-nya sudah hilang? Jelaskan.
- **Kriteria tuntas:** 209 (1 + 8 + 200): relasi ke satu objek dihitung per objek berbeda, koleksi per
  pemilik. Bukti: statistics (`getPrepareStatementCount`) dan log SQL dikelompokkan per tabel.
  Varian: belum. Persistence context masih memegang entity dan koleksi dari putaran pertama;
  di sesi baru (request lain) query susulannya muncul lagi.
- **Jawaban keliru yang lazim:** "401 query." "Sudah hilang karena Hibernate belajar." "Tambah index menyelesaikannya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 50 order, 50 customer berbeda, tiap order dibaca nama
  customer dan jumlah itemnya. Berapa statement SQL? Berapa entity yang dimuat?
- **Perintah:** (di `~/labs/spring/4-04`, setelah Persiapan)
  ```
  mkdir -p src/main/java/lab/idp/toko/latihan
  cat > src/main/java/lab/idp/toko/latihan/Ukur.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.persistence.EntityManagerFactory;
  import java.util.function.Supplier;
  import org.hibernate.SessionFactory;
  import org.hibernate.stat.Statistics;
  import org.springframework.stereotype.Component;
  import org.springframework.transaction.support.TransactionTemplate;

  /** Pengukur yang dipakai ulang: satu transaksi, lalu cetak jumlah SQL, entity yang dimuat, dan waktu. */
  @Component
  public class Ukur {

      private final Statistics statistik;
      private final TransactionTemplate tx;

      Ukur(EntityManagerFactory emf, TransactionTemplate tx) {
          this.statistik = emf.unwrap(SessionFactory.class).getStatistics();
          this.tx = tx;
      }

      public void jalankan(String nama, Supplier<String> kerja) {
          statistik.clear();
          long mulai = System.nanoTime();
          String hasil = tx.execute(s -> kerja.get());
          long ms = (System.nanoTime() - mulai) / 1_000_000;
          System.out.println(">> " + nama + " | SQL=" + statistik.getPrepareStatementCount()
                  + " | entity=" + statistik.getEntityLoadCount() + " | ms=" + ms + " | " + hasil);
      }
  }
  EOF
  cat > src/main/java/lab/idp/toko/latihan/K1.java <<'EOF'
  package lab.idp.toko.latihan;

  import lab.idp.toko.OrderRepository;
  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.stereotype.Component;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k1")
  class K1 implements ApplicationRunner {

      private final OrderRepository orders;
      private final Ukur ukur;

      K1(OrderRepository orders, Ukur ukur) {
          this.orders = orders;
          this.ukur = ukur;
      }

      @Override
      public void run(ApplicationArguments args) {
          ukur.jalankan("hanya order", () -> "order=" + orders.findAll().size());
          ukur.jalankan("order + customer + item", () -> {
              int item = 0;
              for (var o : orders.findAll()) {
                  o.getCustomer().getFullName();
                  item += o.getItems().size();
              }
              return "item=" + item;
          });
      }
  }
  EOF
  ./mvnw -q -DskipTests compile
  jalan --latihan=k1 | grep '^>>'
  lari --latihan=k1 | grep '^select' | sed -E 's/.* from ([a-z_]+).*/\1/' | sort | uniq -c
  ```
- **Hasil diharapkan:** (`ms` berbeda di tiap mesin)
  ```text
  >> hanya order | SQL=1 | entity=50 | ms=151 | order=50
  >> order + customer + item | SQL=101 | entity=225 | ms=184 | item=125
       50 customers
       50 order_items
        2 orders
  ```
  `SQL=101` itu 1 query order, 50 customer, 50 item. `entity=225` itu 50 order, 50 customer,
  125 item. Hitungan `select` per tabel (dari log) cocok: 2 untuk `orders` karena ada dua
  pengukuran.
- **Gerbang 2:** Kalau mentee menebak 3 query ("satu per tabel"): minta ia membaca dua baris
  `select ... order_items` berturut-turut dan bertanya apa yang berbeda (hanya parameternya).
