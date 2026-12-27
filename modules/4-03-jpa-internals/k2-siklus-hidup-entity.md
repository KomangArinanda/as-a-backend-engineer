# K2. Siklus hidup entity dan cache level-1: transient, managed, detached, removed [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Sebuah entity selalu berada di salah satu dari empat keadaan.
  **Transient**: objek baru hasil `new`, Hibernate belum tahu, id masih `null`.
  **Managed**: objek diawasi **persistence context** (peta "id ke entity" milik satu
  transaksi). **Detached**: pernah managed, sekarang dilepas (transaksi selesai, atau
  `detach` dan `clear`), jadi perubahannya tidak lagi diawasi. **Removed**: managed yang
  dijadwalkan dihapus. Persistence context juga **cache level-1**: `find` untuk id yang
  sama dalam satu transaksi hanya menembak database sekali, dan keduanya mengembalikan
  **objek yang sama** (`a == b`). Cache ini milik satu transaksi saja, tidak dibagi.
- **Mekanisme:** `em.persist(x)` mengubah transient menjadi managed. Dengan `IDENTITY`,
  id baru diketahui setelah `INSERT`, jadi `INSERT` dikirim **saat itu juga** (bukan
  menunggu commit). `em.find(Kelas, id)` mencari di persistence context dulu, baru ke
  database. `em.remove(x)` hanya menandai: `DELETE` dikirim saat flush (K3).
  `em.detach(x)` melepas satu objek, `em.clear()` melepas semuanya. Objek hasil `find`
  di transaksi lain adalah salinan lain: dua transaksi berarti dua persistence context,
  dua `SELECT`, dan `a != b`. Latihan memakai `TransactionTemplate`, cara
  membuka transaksi lewat kode. Anotasi `@Transactional` mengerjakan hal yang sama (K3).
  `SQL` dihitung lewat statistik Hibernate (`Sql.hitung()`). Perhatikan: `assert a == b`
  di tutorial lama tidak mencetak apa-apa, karena assertion Java **mati** di `java -jar` kecuali
  ada `-ea`. Kita memakai `print`.
  `em.merge(x)` menyalin isi `x` ke objek managed dan **mengembalikan** objek itu; `x` tetap
  detached. `em.refresh(x)` memuat ulang dari database. Query JPQL selalu pergi ke database,
  sedangkan satu id tetap diwakili satu objek dalam satu persistence context.
- **Analogi:** Meja kerja. Berkas yang kamu ambil dari lemari (database) diletakkan di
  mejamu (persistence context). Minta berkas yang sama lagi, kamu diberi yang di meja,
  bukan ke lemari. Analogi ini berhenti di satu titik: meja hanya milik satu transaksi
  dan dikosongkan saat transaksi selesai, dan perubahan di meja otomatis dibawa ke
  lemari (K3).
- **Contoh konkret:** Hands-on: tiga bagian. Dua `find` satu transaksi (satu SQL), dua
  `find` dua transaksi (dua SQL), lalu `new` sampai `remove` dengan `rollback`.
- **Salah kaprah umum:** (1) "Cache level-1 itu cache global." Ia hidup dalam satu
  transaksi saja. (2) "`persist` langsung menulis ke database." Dengan `IDENTITY` ya, tetapi
  dengan strategi lain `INSERT` bisa ditunda sampai flush. (3) "`remove` menghapus baris
  saat itu." Ia hanya menandai. (4) "Entity detached itu rusak." Ia objek Java biasa,
  hanya tidak diawasi lagi.
- **Pendalaman:** [S] `em.merge`, `em.getReference`, `em.refresh`. [B] strategi
  `SEQUENCE` dan penulisan `INSERT` berkelompok (batching).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `a` dimuat di transaksi 1. Sesudah transaksi itu selesai, `a.setFullName("X")`.
  Lalu di transaksi 2: `Customer b = em.merge(a); a.setFullName("Y");` kemudian commit. Apa
  isi database, apakah `a == b`, dan objek mana yang managed di transaksi 2?
- **Pertanyaan varian:** Dalam satu transaksi: `Customer x = em.find(Customer.class, 2L);` lalu
  query JPQL `select c from Customer c where c.id = 2` menghasilkan `y`. Berapa `SELECT`, dan
  apakah `x == y`?
- **Kriteria tuntas:** Database berisi `X`. `merge` menyalin keadaan `a` saat dipanggil ke `b`
  yang managed; `a != b` dan `a` tetap detached, jadi `Y` tidak diawasi. Varian: dua `SELECT`
  (query selalu ke database), tetapi `x == y` karena satu id satu objek per persistence context.
- **Jawaban keliru yang lazim:** "`merge` membuat `a` managed." "Query yang sama dengan `find`
  tidak mengirim SQL."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa SQL di bagian A, dan berapa di B? Di bagian C,
  kapan baris `delete` muncul dibanding tulisan "DELETE belum jalan"? Berapa baris
  `baru@mail.test` di database sesudahnya?
- **Perintah:**
  ```
  cat > src/main/java/lab/idp/toko/latihan/Sql.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.persistence.EntityManagerFactory;
  import org.hibernate.SessionFactory;
  import org.springframework.stereotype.Component;

  /** Menghitung berapa statement SQL yang sudah disiapkan Hibernate. */
  @Component
  class Sql {

      private final EntityManagerFactory emf;

      Sql(EntityManagerFactory emf) { this.emf = emf; }

      long hitung() {
          return emf.unwrap(SessionFactory.class).getStatistics().getPrepareStatementCount();
      }
  }
  EOF
  ```
  ```
  cat > src/main/java/lab/idp/toko/latihan/K2.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.persistence.EntityManager;
  import lab.idp.toko.Customer;
  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.stereotype.Component;
  import org.springframework.transaction.support.TransactionTemplate;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k2")
  class K2 implements ApplicationRunner {

      private final EntityManager em;
      private final TransactionTemplate tx;
      private final Sql sql;

      K2(EntityManager em, TransactionTemplate tx, Sql sql) {
          this.em = em;
          this.tx = tx;
          this.sql = sql;
      }

      @Override
      public void run(ApplicationArguments args) {
          System.out.println("### A. dua find, satu transaksi");
          tx.executeWithoutResult(s -> {
              long awal = sql.hitung();
              Customer a = em.find(Customer.class, 1L);
              Customer b = em.find(Customer.class, 1L);
              System.out.println(">> a == b: " + (a == b));
              System.out.println(">> SQL dipakai: " + (sql.hitung() - awal));
          });

          System.out.println("### B. dua find, dua transaksi");
          long awal = sql.hitung();
          Customer a = tx.execute(s -> em.find(Customer.class, 1L));
          Customer b = tx.execute(s -> em.find(Customer.class, 1L));
          System.out.println(">> a == b: " + (a == b));
          System.out.println(">> SQL dipakai: " + (sql.hitung() - awal));

          System.out.println("### C. siklus hidup");
          tx.executeWithoutResult(s -> {
              Customer baru = new Customer("baru@mail.test", "Pelanggan Baru");
              System.out.println(">> transient : id=" + baru.getId() + ", managed=" + em.contains(baru));
              em.persist(baru);
              System.out.println(">> persist   : id=" + baru.getId() + ", managed=" + em.contains(baru));
              em.detach(baru);
              System.out.println(">> detach    : managed=" + em.contains(baru));
              Customer lagi = em.find(Customer.class, baru.getId());
              System.out.println(">> find lagi : sama objek? " + (lagi == baru) + ", managed=" + em.contains(lagi));
              em.remove(lagi);
              System.out.println(">> remove    : managed=" + em.contains(lagi) + " (DELETE belum jalan)");
              em.flush();
              System.out.println(">> setelah flush");
              s.setRollbackOnly();
          });
          System.out.println(">> ada di DB? " + (tx.execute(s -> em.createQuery("select count(c) from Customer c where c.email = 'baru@mail.test'", Long.class).getSingleResult())));
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jalan --latihan=k2
  ```
- **Hasil diharapkan:**
  ```
  ### A. dua find, satu transaksi
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  >> a == b: true
  >> SQL dipakai: 1
  ### B. dua find, dua transaksi
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  >> a == b: false
  >> SQL dipakai: 2
  ### C. siklus hidup
  >> transient : id=null, managed=false
  insert into customers (email,full_name) values (?,?)
  >> persist   : id=11, managed=true
  >> detach    : managed=false
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  >> find lagi : sama objek? false, managed=true
  >> remove    : managed=false (DELETE belum jalan)
  delete from customers where id=?
  >> setelah flush
  select count(c1_0.id) from customers c1_0 where c1_0.email='baru@mail.test'
  >> ada di DB? 0
  ```
  Baris `insert` muncul **sebelum** `>> persist`, karena `IDENTITY`. Baris `delete` muncul
  **sesudah** `>> remove`, tepat saat `flush`. Angka id `11` hanya pada jalan pertama sesudah seed: sequence
  tidak mundur saat `rollback`, jadi jalan berikutnya mencetak `12`, `13`, dan seterusnya.
- **Gerbang 2:** Kalau mentee mengira `a == b` di bagian B benar: minta ia menghitung
  persistence context yang dibuat (dua `execute`, jadi dua). Kalau ia menanyakan
  `assert`: jalankan ulang dengan `java -ea` untuk memperlihatkan perbedaannya.
