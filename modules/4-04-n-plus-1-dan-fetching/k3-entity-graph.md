# K3. `@EntityGraph`: rencana fetch yang dideklarasikan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `@EntityGraph(attributePaths = {...})` di method repository menyebut relasi mana
  yang harus ikut dimuat, tanpa menulis JPQL. Ia bisa dipasang di query turunan
  (`findByStatus`) dan di method warisan seperti `findAll`.
- **Mekanisme:** Spring Data meneruskan daftar itu ke JPA sebagai **fetch graph**. Hibernate
  menambahkan join ke query yang sudah ada. Untuk `items` ia memakai `left join`, jadi order
  tanpa item tidak hilang. Entity tetap LAZY: graph hanya berlaku untuk method itu.
  **Memilih:** pakai `@EntityGraph` kalau query-nya sudah dari nama method dan kamu hanya
  ingin "bawa juga relasi ini". Pakai `join fetch` kalau kamu memang menulis JPQL, butuh
  syarat atau join yang khusus, atau mau memilih `left` atau inner.
- **Analogi:** Pesanan di warung: menunya sama (query), kamu cuma menambah "sekalian
  sambal". Analogi ini berhenti di satu titik: graph tidak bisa memfilter anaknya.
- **Contoh konkret:** Hands-on: query yang sama, dengan dan tanpa graph, lalu SQL-nya.
- **Salah kaprah umum:** (1) "EntityGraph membuat relasinya EAGER." Tidak, hanya untuk
  method itu. (2) "Makin banyak `attributePaths` makin bagus." Kamu memuat yang tidak dipakai.
  (3) "EntityGraph ajaib menghindari masalah pagination." SQL-nya sama saja join (K4).
- **Pendalaman:** [S] `@NamedEntityGraph`. [B] subgraph untuk relasi dua tingkat.

## Studi kasus (dipakai di halaman materi)
Slip dapur memakai `@EntityGraph(attributePaths = "order")` pada query turunan `OrderItem`,
pemakainya membaca `getOrder().getCustomer()`: `SQL=51`, `entity=225`. Dengan
`{"order", "order.customer"}`: `SQL=1`. Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `findAll` di `OrderRepository` diberi `@EntityGraph(attributePaths = {"customer",
  "items"})` demi layar daftar. Besoknya layar yang hanya menampilkan **banyaknya** order
  (`findAll().size()`) jadi berat, padahal `SQL=1`. Kenapa, dan apa perbaikanmu?
- **Pertanyaan varian:** 16 order `PAID` milik 4 pelanggan. `findByStatus` diberi
  `@EntityGraph(attributePaths = "items")`, lalu pemakainya membaca nama pelanggan dan jumlah item tiap
  order. Berapa statement, dan apakah order tanpa item masih muncul?
- **Kriteria tuntas:** Graph memuat customer dan item yang tidak dipakai (banyak baris dan entity); jumlah
  statement bukan satu-satunya biaya. Perbaikan: method terpisah bergraph untuk layar daftar,
  sehingga layar jumlah tidak memuat relasi (`count()` lebih baik lagi). Varian: 5 (1 query order beserta item, lalu satu per pelanggan berbeda); order tanpa item
  tetap muncul karena graph memakai `left join` untuk `items`.
- **Jawaban keliru yang lazim:** "`SQL=1` berarti sudah optimal." "Jadikan EAGER saja."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Ada 16 order `PAID` dengan 16 customer berbeda.
  Berapa SQL tanpa graph, dan dengan graph? Join apa yang dipakai untuk `items`?
- **Perintah:**
  ```
  cat > src/main/java/lab/idp/toko/latihan/K3Repo.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.util.List;
  import lab.idp.toko.Order;
  import org.springframework.data.jpa.repository.EntityGraph;
  import org.springframework.data.jpa.repository.JpaRepository;

  interface K3Repo extends JpaRepository<Order, Long> {

      // "read...By" artinya sama dengan "find...By": query turunan tanpa graph.
      List<Order> readByStatus(String status);

      @EntityGraph(attributePaths = {"customer", "items"})
      List<Order> findByStatus(String status);

      @Override
      @EntityGraph(attributePaths = "customer")
      List<Order> findAll();
  }
  EOF
  cat > src/main/java/lab/idp/toko/latihan/K3.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.stereotype.Component;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k3")
  class K3 implements ApplicationRunner {

      private final K3Repo repo;
      private final Ukur ukur;

      K3(K3Repo repo, Ukur ukur) {
          this.repo = repo;
          this.ukur = ukur;
      }

      private String baca(java.util.List<lab.idp.toko.Order> orders) {
          int n = 0;
          for (var o : orders) {
              o.getCustomer().getFullName();
              n += o.getItems().size();
          }
          return "order=" + orders.size() + " item=" + n;
      }

      @Override
      public void run(ApplicationArguments args) {
          ukur.jalankan("tanpa graph", () -> baca(repo.readByStatus("PAID")));
          ukur.jalankan("graph customer+items", () -> baca(repo.findByStatus("PAID")));
          ukur.jalankan("findAll, graph customer", () -> {
              var semua = repo.findAll();
              semua.forEach(o -> o.getCustomer().getFullName());
              return "order=" + semua.size();
          });
      }
  }
  EOF
  ./mvnw -q -DskipTests compile
  jalan --latihan=k3 | grep '^>>'
  lari --latihan=k3 | grep '^select' | grep 'order_items' | grep -oE '(left )?join [a-z_]+ ' | sort | uniq -c
  ```
- **Hasil diharapkan:**
  ```text
  >> tanpa graph | SQL=33 | entity=72 | ms=239 | order=16 item=40
  >> graph customer+items | SQL=1 | entity=72 | ms=46 | order=16 item=40
  >> findAll, graph customer | SQL=1 | entity=100 | ms=52 | order=50
        1 join customers 
        1 left join order_items 
  ```
  Tanpa graph: `1 + 16 + 16`. Dengan graph: satu statement. Hitungan `join` juga menghitung
  query `items` terpisah dari percobaan pertama (tidak ada `join`), jadi yang tampak hanya join
  dari query bergraph: `join customers` (relasi wajib, `optional = false`) dan
  `left join order_items`.
- **Gerbang 2:** Kalau mentee menebak `findAll` masih 51: baris ketiga membuktikan graph juga
  berlaku di method warisan.
