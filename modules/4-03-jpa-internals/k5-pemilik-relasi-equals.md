# K5. Pemilik relasi, equals dan hashCode entity, dan jebakan Lombok @Data [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di relasi dua arah, hanya **satu sisi yang menulis kolom FK**: sisi pemilik, yaitu
  sisi `@ManyToOne` (`OrderItem.order`). Sisi `@OneToMany(mappedBy = "order")` hanya cermin
  yang dibaca. Kalau kamu hanya `order.getItems().add(item)` tanpa `item.setOrder(order)`,
  kolom FK tidak terisi: Hibernate tidak membaca koleksi cermin untuk menulis FK. Maka
  kita menulis `addItem` yang mengisi **kedua sisi**. `equals`, `hashCode`, dan `toString`
  juga berbahaya di entity: entity dipakai di `Set` dan `Map`, berpindah keadaan
  (transient, managed), dan saling merujuk lewat relasi.
- **Mekanisme:** `cascade = ALL` di `Order.items` meneruskan `persist` ke tiap item,
  jadi `persist(order)` menulis order lalu item-itemnya. **Aturan `equals/hashCode`:**
  nilainya harus **stabil** selama objek ada di `HashSet`. Berbasis `id` bermasalah karena
  id `null` sebelum `persist`, lalu berubah (percobaan C: objek hilang dari `Set`).
  Pilihan aman: **kunci bisnis** yang unik dan tidak berubah (`email` pelanggan, `orderNo`
  order). **`@Data` Lombok** menghasilkan `equals`, `hashCode`, `toString` dari **semua
  field**. Pada dua sisi relasi, order menghitung item, item menghitung order, dan
  seterusnya sampai `StackOverflowError` (percobaan B memakai kelas biasa karena sebabnya
  sama). Pada relasi LAZY, hasilnya malah memuat data atau melempar
  `LazyInitializationException`. Aturan praktis: jangan pakai `@Data` di entity.
  Pakai `@Getter` dan `@Setter` seperlunya, tulis `equals/hashCode` sendiri, dan
  jangan ikutkan relasi di `toString`. Dalam `equals`, panggil `c.getEmail()`, bukan
  `c.email`: kalau `c` proxy (K4), field-nya kosong dan hanya getter yang meneruskan ke objek asli.
  Mengeluarkan anak dari koleksi `mappedBy` tidak menghapus barisnya, walau `cascade = ALL`.
  `orphanRemoval = true` membuat anak yang dikeluarkan ikut di-`DELETE`.
- **Analogi:** Absensi pakai nomor urut. Kalau nomor urut baru dibagi setelah kamu masuk
  ruangan, namamu di daftar tamu (HashSet) sudah ditulis dengan nomor lama dan tidak
  ketemu lagi. Nomor KTP (kunci bisnis) sudah ada sejak kamu datang. Analogi ini berhenti
  di satu titik: tidak semua entity punya kunci bisnis yang unik dan stabil.
- **Contoh konkret:** Hands-on: dua sisi relasi dengan `addItem` dan tanpanya,
  `@Data` pada dua kelas yang saling merujuk, `Set` dengan hash dari id yang berubah,
  lalu `Customer` dengan `equals` dari email.
- **Salah kaprah umum:** (1) "`@OneToMany` cukup untuk menyimpan anak." Pemiliknya
  `@ManyToOne`. (2) "`@Data` di entity praktis." Ia menyalakan tiga jebakan sekaligus.
  (3) "`equals` pakai id supaya benar." Id `null` sebelum persist, jadi hash berubah.
  (4) "`toString` hanya untuk debug." Ia dipanggil juga oleh log, dan memuat relasi lazy.
- **Pendalaman:** [S] `orphanRemoval`, `Hibernate.getClass(o)` untuk membandingkan
  kelas di `equals`. [B] `@NaturalId`, `@Embeddable` sebagai kunci komposit.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Untuk memindahkan item dari order A ke order B, rekanmu menulis
  `b.getItems().add(item); a.getItems().remove(item);` dalam transaksi, lalu commit. Di
  database item itu milik siapa? Apa yang harus diubah?
- **Pertanyaan varian:** `Tag` punya `equals/hashCode` dari `name`, dan `name` punya setter.
  Sebuah tag sudah ada di `HashSet`, lalu namanya diganti. Apa hasil `set.contains(tag)` dan
  `set.size()`, dan syarat apa yang dilanggar?
- **Kriteria tuntas:** Tetap milik A: hanya sisi cermin yang berubah, `item.order` tidak.
  Perbaikan: ubah sisi pemilik (`b.addItem(item)` yang memanggil `setOrder(b)`) sambil tetap
  mengeluarkannya dari daftar A. Varian: `contains` `false` (hampir pasti, hash berbeda),
  `size` tetap 1; kunci untuk `hashCode` harus tidak berubah selama objek ada di set.
- **Jawaban keliru yang lazim:** "Pindah daftar berarti pindah order." "`contains` memeriksa
  semua isi set satu per satu."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di A2 muncul `insert` untuk item atau tidak? Pesan
  error apa yang terbaca? Apa jawaban `contains` di C sebelum dan sesudah id diisi, dan
  di D?
- **Perintah:** Pertama tambahkan dua method ini ke `Customer`, sebelum `getId()`.
  Satu bagian dari kunci bisnis: `email` tidak punya setter.
  ```
  @Override
  public boolean equals(Object o) {
      return o instanceof Customer c && email.equals(c.getEmail());
  }

  @Override
  public int hashCode() { return email.hashCode(); }
  ```
  ```
  cat > src/main/java/lab/idp/toko/latihan/K5.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.persistence.EntityManager;
  import java.math.BigDecimal;
  import java.util.*;
  import lab.idp.toko.*;
  import lombok.Data;
  import lombok.EqualsAndHashCode;
  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.core.NestedExceptionUtils;
  import org.springframework.stereotype.Component;
  import org.springframework.transaction.support.TransactionTemplate;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k5")
  class K5 implements ApplicationRunner {

      @Data
      static class Induk {
          List<Anak> anak = new ArrayList<>();
      }

      @Data
      static class Anak {
          Induk induk;
      }

      @EqualsAndHashCode(onlyExplicitlyIncluded = true)
      static class BerbasisId {
          @EqualsAndHashCode.Include
          Long id;
      }

      private final EntityManager em;
      private final TransactionTemplate tx;

      K5(EntityManager em, TransactionTemplate tx) {
          this.em = em;
          this.tx = tx;
      }

      private Order baru(String no, boolean duaArah) {
          Order o = new Order(no, em.find(Customer.class, 1L));
          OrderItem i = new OrderItem("Kopi Susu", 2, new BigDecimal("18000"));
          if (duaArah) o.addItem(i);
          else o.getItems().add(i);
          em.persist(o);
          em.flush();
          return o;
      }

      @Override
      public void run(ApplicationArguments args) {
          System.out.println("### A. pemilik relasi: addItem (dua arah)");
          tx.executeWithoutResult(s -> {
              baru("ORD-9001", true);
              s.setRollbackOnly();
          });
          System.out.println("### A2. hanya items.add (sisi mappedBy)");
          try {
              tx.executeWithoutResult(s -> baru("ORD-9002", false));
          } catch (Exception e) {
              System.out.println(">> " + NestedExceptionUtils.getMostSpecificCause(e).getMessage());
          }

          System.out.println("### B. @Data pada dua sisi relasi");
          Induk induk = new Induk();
          Anak anak = new Anak();
          anak.induk = induk;
          induk.anak.add(anak);
          try {
              induk.hashCode();
          } catch (StackOverflowError e) {
              System.out.println(">> hashCode: StackOverflowError");
          }

          System.out.println("### C. hashCode dari id yang belum ada");
          BerbasisId x = new BerbasisId();
          Set<BerbasisId> set = new HashSet<>();
          set.add(x);
          System.out.println(">> contains sebelum id diisi: " + set.contains(x));
          x.id = 42L;
          System.out.println(">> contains sesudah id diisi : " + set.contains(x));

          System.out.println("### D. equals dari email (kunci bisnis)");
          tx.executeWithoutResult(s -> {
              Customer c = new Customer("set@mail.test", "Uji Set");
              Set<Customer> kumpulan = new HashSet<>(List.of(c));
              em.persist(c);
              System.out.println(">> contains sesudah persist: " + kumpulan.contains(c));
              s.setRollbackOnly();
          });
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jalan --latihan=k5
  ```
- **Hasil diharapkan:**
  ```
  ### A. pemilik relasi: addItem (dua arah)
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  insert into orders (created_at,customer_id,order_no,status,total_amount) values (?,?,?,?,?)
  insert into order_items (order_id,product_name,quantity,unit_price) values (?,?,?,?)
  ### A2. hanya items.add (sisi mappedBy)
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  insert into orders (created_at,customer_id,order_no,status,total_amount) values (?,?,?,?,?)
  >> not-null property references a null or transient value for entity lab.idp.toko.OrderItem.order
  ### B. @Data pada dua sisi relasi
  >> hashCode: StackOverflowError
  ### C. hashCode dari id yang belum ada
  >> contains sebelum id diisi: true
  >> contains sesudah id diisi : false
  ### D. equals dari email (kunci bisnis)
  insert into customers (email,full_name) values (?,?)
  >> contains sesudah persist: true
  ```
  Di A, order dan item ditulis (`rollback` menutup A). Di A2, `insert` order sempat jalan,
  lalu flush gagal karena item tidak tahu ordernya: pesan itu dari Hibernate
  (karena `optional = false`). Tanpa itu, kegagalan datang dari database:
  `null value in column "order_id" ... violates not-null constraint`.
- **Gerbang 2:** Kalau mentee bertanya kenapa B memakai kelas biasa: sebabnya identik,
  dan `StackOverflowError` di entity sungguhan sering tersembunyi di log.
