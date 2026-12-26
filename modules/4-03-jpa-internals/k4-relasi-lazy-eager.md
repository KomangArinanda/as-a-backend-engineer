# K4. Relasi dan fetch: @ManyToOne, @OneToMany, LAZY lawan EAGER, dan proxy [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Relasi JPA mengubah foreign key menjadi referensi objek. `@ManyToOne` ada di
  sisi yang **memegang kolom FK** (`order_items.order_id`, `orders.customer_id`).
  `@OneToMany(mappedBy = ...)` adalah sisi sebaliknya: ia tidak punya kolom, hanya
  cermin dari sisi `@ManyToOne`. **Fetch** menentukan kapan data relasi diambil.
  **LAZY** menunda sampai kamu mengaksesnya, **EAGER** mengambil bersama pemiliknya.
  Bawaan JPA: `@ManyToOne` dan `@OneToOne` **EAGER**, `@OneToMany` dan `@ManyToMany`
  **LAZY**. Karena itu `customer` di entity kita ditulis `LAZY` secara eksplisit.
- **Mekanisme:** Relasi LAZY ke satu entity diisi **proxy**: subkelas buatan Hibernate
  (2-02 K7) yang tahu id-nya, jadi `getId()` tanpa SQL, tetapi method lain memicu `SELECT`
  pada panggilan pertama. Koleksi LAZY diisi koleksi khusus Hibernate dengan cara kerja
  serupa. Keduanya butuh **persistence context yang masih terbuka**. Di luar itu
  (entity detached) hasilnya `LazyInitializationException`. EAGER terdengar sebagai obatnya,
  tetapi ia hanya memindahkan masalah: `findAll` 50 order dengan `customer` EAGER
  memicu 1 query order **plus** satu `SELECT` per customer berbeda (10), karena cache
  level-1 membuang pengulangan. Dengan LAZY, jumlah SQL sama persis begitu kamu membaca
  nama di dalam loop. Itulah **N+1**: 1 query induk dan N query anak. Penyelesaian
  benarnya memilih query yang tepat (pratinjau `JOIN FETCH` di Break-it 2, penuh di 4-04),
  bukan mengubah semua relasi ke EAGER. `spring.jpa.open-in-view` (aktif secara
  bawaan di aplikasi web, TODO(verify) di 4-06) menahan transaksi sampai respons
  selesai. Ia menyembunyikan `LazyInitializationException`, tetapi query lazy tetap
  jalan, dan koneksi database tertahan lebih lama. Jangan jadikan perbaikan.
  Query JPQL atau `findAll` tidak digabung otomatis: relasi EAGER disusulkan dengan query
  tambahan. Contoh: `OrderItem.order` tanpa `fetch`, `select i from OrderItem i` atas 125 item
  dari 50 order mengirim 51 SQL; dengan LAZY, 1.
- **Analogi:** Daftar isi buku dan bab yang belum dibuka. Pesan buku (`find`), kamu
  menerima daftar isinya. Bab baru dicetak saat kamu membukanya. Analogi ini berhenti di
  satu titik: kalau perpustakaan sudah tutup (transaksi selesai), bab itu tidak bisa dicetak.
- **Contoh konkret:** Hands-on: `Order` nomor 1 dan `customer`-nya dipantau lewat
  `Hibernate.isInitialized`, lalu `findAll` yang dihitung SQL-nya, sebelum dan sesudah EAGER.
- **Salah kaprah umum:** (1) "EAGER lebih cepat karena sekali jalan." Hanya kalau
  Hibernate menggabungkannya dalam satu `JOIN`. Untuk `findAll`, ia menjalankan query
  tambahan. (2) "LAZY berarti objeknya `null`." Ia proxy yang bisa dipakai. (3) "Pemilik
  dan `mappedBy` itu soal selera." Pemilik menentukan siapa yang menulis kolom FK (K5).
  (4) "`LazyInitializationException` berarti Hibernate rusak." Ia menjaga kamu dari query
  tersembunyi di tempat yang salah.
- **Pendalaman:** [S] `@EntityGraph`, `@BatchSize`. [B] `@ManyToMany`, `@Embedded`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dalam transaksi: `OrderItem i = em.find(OrderItem.class, 1L);` lalu berturut-turut
  `i.getOrder().getId()`, `i.getOrder().getOrderNo()`, `i.getOrder().getCustomer().getEmail()`.
  Semua relasi LAZY. `SELECT` apa saja yang keluar, di baris mana? Kalau `i` dibawa keluar
  transaksi sebelum tiga baris itu, mana yang masih jalan?
- **Pertanyaan varian:** Halaman web berhenti melempar `LazyInitializationException` sesudah
  `open-in-view` dinyalakan. Apakah job terjadwal yang memanggil kode yang sama ikut sembuh?
- **Kriteria tuntas:** `find` mengambil item; `getId` tanpa SQL (id ada di kolom FK); `getOrderNo`
  mengambil order; di baris email, `getCustomer` tanpa SQL lalu `getEmail` mengambil customer.
  Di luar transaksi hanya `getId` yang jalan, `getOrderNo` melempar exception. Varian: tidak,
  `open-in-view` hanya menahan persistence context selama request web. TODO(verify): perilaku
  `open-in-view` belum diuji di modul ini (tanpa web).
- **Jawaban keliru yang lazim:** "`getId` memuat order." "`find` pada item memuat semuanya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `getCustomer()` mengembalikan kelas apa, dan apakah
  ada SQL saat `getId()`? Berapa SQL untuk `findAll` sebelum dan sesudah nama dibaca?
  Berapa sesudah relasi diubah ke EAGER?
- **Perintah:** Tiga berkas entity diberikan (relasi bukan target mengetik). Salin lalu
  **baca**: temukan sisi pemilik dan sisi `mappedBy`.
  ```
  cp $REPO/modules/4-03-jpa-internals/aset/entitas/*.java src/main/java/lab/idp/toko/
  ```
  ```
  cat > src/main/java/lab/idp/toko/latihan/K4.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.persistence.EntityManager;
  import lab.idp.toko.*;
  import org.hibernate.Hibernate;
  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.stereotype.Component;
  import org.springframework.transaction.support.TransactionTemplate;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k4")
  class K4 implements ApplicationRunner {

      private final EntityManager em;
      private final TransactionTemplate tx;
      private final OrderRepository orders;
      private final Sql sql;

      K4(EntityManager em, TransactionTemplate tx, OrderRepository orders, Sql sql) {
          this.em = em;
          this.tx = tx;
          this.orders = orders;
          this.sql = sql;
      }

      @Override
      public void run(ApplicationArguments args) {
          System.out.println("### A. proxy lazy");
          tx.executeWithoutResult(s -> {
              Order o = em.find(Order.class, 1L);
              Customer c = o.getCustomer();
              System.out.println(">> kelas customer: " + c.getClass().getSimpleName());
              System.out.println(">> terisi? " + Hibernate.isInitialized(c) + ", id tanpa SQL: " + c.getId());
              System.out.println(">> nama: " + c.getFullName());
              System.out.println(">> terisi? " + Hibernate.isInitialized(c));
              System.out.println(">> items terisi? " + Hibernate.isInitialized(o.getItems()));
              System.out.println(">> jumlah item: " + o.getItems().size());
          });

          System.out.println("### B. di luar transaksi");
          Order lepas = tx.execute(s -> em.find(Order.class, 1L));
          try {
              System.out.println(">> " + lepas.getItems().size());
          } catch (Exception e) {
              System.out.println(">> " + e.getClass().getSimpleName());
          }

          System.out.println("### C. findAll: berapa SQL?");
          tx.executeWithoutResult(s -> {
              long awal = sql.hitung();
              var semua = orders.findAll();
              System.out.println(">> " + semua.size() + " order, SQL: " + (sql.hitung() - awal));
              semua.forEach(o -> o.getCustomer().getFullName());
              System.out.println(">> sesudah baca nama customer, SQL: " + (sql.hitung() - awal));
          });
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jalan --latihan=k4 | uniq -c | sed 's/^ *1 //'
  ```
- **Hasil diharapkan:**
  ```
  ### A. proxy lazy
  select o1_0.id,o1_0.created_at,o1_0.customer_id,o1_0.order_no,o1_0.status,o1_0.total_amount from orders o1_0 w
  >> kelas customer: Customer$HibernateProxy
  >> terisi? false, id tanpa SQL: 2
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  >> nama: Pelanggan 2
  >> terisi? true
  >> items terisi? false
  select i1_0.order_id,i1_0.id,i1_0.product_name,i1_0.quantity,i1_0.unit_price from order_items i1_0 where i1_0.
  >> jumlah item: 2
  ### B. di luar transaksi
  select o1_0.id,o1_0.created_at,o1_0.customer_id,o1_0.order_no,o1_0.status,o1_0.total_amount from orders o1_0 w
  >> LazyInitializationException
  ### C. findAll: berapa SQL?
  select o1_0.id,o1_0.created_at,o1_0.customer_id,o1_0.order_no,o1_0.status,o1_0.total_amount from orders o1_0
  >> 50 order, SQL: 1
    10 select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  >> sesudah baca nama customer, SQL: 11
  ```
  `Customer$HibernateProxy` (nama kelas buatan Hibernate, akhirannya bisa berbeda), `id` terbaca
  tanpa SQL, `select customers` baru muncul di `getFullName`. Koleksi `items` baru
  diambil saat `size()`. Angka `10` di depan `select customers` berarti baris yang sama
  muncul sepuluh kali berturut-turut. **Percobaan EAGER:**
  ```
  sed -i.bak 's/FetchType.LAZY, optional/FetchType.EAGER, optional/' src/main/java/lab/idp/toko/Order.java
  ./mvnw -q -DskipTests compile
  jalan --latihan=k4 | grep -E 'kelas customer|order, SQL|sesudah baca'
  cp src/main/java/lab/idp/toko/Order.java.bak src/main/java/lab/idp/toko/Order.java && rm src/main/java/lab/idp/toko/Order.java.bak
  ./mvnw -q -DskipTests compile
  ```
  ```
  >> kelas customer: Customer
  >> 50 order, SQL: 11
  >> sesudah baca nama customer, SQL: 11
  ```
  Kelas `Customer` polos (bukan proxy), dan `findAll` sudah 11 SQL sebelum kamu membaca apa pun.
- **Gerbang 2:** Kalau mentee yakin EAGER "hanya satu query": minta ia menghitung baris
  `select ... customers` di log `findAll`. Jangan bahas `JOIN FETCH` lebih jauh, itu 4-04.
