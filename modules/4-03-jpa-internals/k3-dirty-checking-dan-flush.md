# K3. Dirty checking dan flush: UPDATE yang terjadi tanpa kamu memintanya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Saat Hibernate memuat sebuah entity, ia menyimpan **salinan keadaan awalnya**.
  Saat **flush**, ia membandingkan tiap entity managed dengan salinannya. Yang berbeda
  (**dirty**) langsung ditulis sebagai `UPDATE`. Itu sebabnya mengubah field entity managed
  sudah cukup, tanpa `save`. Perubahan yang tidak dilihat Hibernate (entity detached,
  atau transaksinya tidak ada) **tidak pernah ditulis, dan tidak ada error**.
- **Mekanisme:** Flush terjadi di tiga saat: (1) **commit** transaksi, (2) **sebelum query**
  JPQL yang bisa terpengaruh perubahan itu (mode `AUTO`, supaya query melihat perubahanmu
  sendiri), (3) `em.flush()` eksplisit. `find` berdasarkan id tidak memicu flush. Yang
  ditulis: `UPDATE` untuk **semua kolom** entity itu, bukan hanya yang berubah (`@DynamicUpdate`
  mengubahnya, [S]). Tidak berubah, tidak ada `UPDATE`. `save` pada entity yang sudah managed
  tidak menambah apa-apa. **`@Transactional`** membuka dan menutup transaksi di sekitar
  metode: Spring membungkus beanmu dengan proxy (2-02 K7) yang memanggil `begin` sebelum
  dan `commit` sesudah. Hanya itu yang perlu kamu tahu sekarang. Aturan lengkapnya
  (rollback, `REQUIRES_NEW`, self-invocation) ada di 4-08. Entity hasil
  `repo.findById` di luar transaksi lain jadi **detached** begitu metode repository
  selesai, karena transaksinya hanya sebesar satu metode itu (percobaan D).
  Koreksi tutorial lama: demo `PersistenceContextDemo` di tutorial lama memanggil `em.clear()`
  **sebelum** flush, jadi perubahannya hilang walau komentarnya bilang "UPDATE saat commit".
  Itu bahan Break-it 1.
  Sesudah flush, salinan diperbarui ke keadaan yang baru dikirim. `@Transactional(readOnly = true)`
  membuat Spring menyetel flush Hibernate menjadi manual, jadi perubahan tidak ikut tertulis.
- **Analogi:** Guru yang membandingkan lembar jawaban akhir dengan fotokopi awal sebelum
  mengumpulkan. Yang berubah dicatat, yang sama diabaikan. Analogi ini berhenti di satu
  titik: guru hanya membandingkan lembar yang ada di mejanya. Lembar yang sudah kamu bawa
  pulang (detached) tidak dibandingkan.
- **Contoh konkret:** Hands-on: empat skenario, masing-masing dibuktikan dengan membaca
  ulang nama dari database.
- **Salah kaprah umum:** (1) "Harus memanggil `save` supaya tersimpan." Untuk entity managed
  tidak perlu. (2) "`save` menjamin tersimpan." Tidak kalau transaksinya tidak ada atau
  entity-nya detached. (3) "UPDATE terjadi saat setter dipanggil." Terjadi saat flush.
  (4) "Flush sama dengan commit." Flush mengirim SQL, commit menyelesaikan transaksi.
  Sesudah flush kamu masih bisa `rollback`.
- **Pendalaman:** [S] `FlushModeType.COMMIT`, `@DynamicUpdate`, `@Version`. [B] urutan aksi
  flush (insert, update, delete).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dalam satu transaksi: muat customer 1 (nama `Pelanggan 1`), ubah jadi `X`,
  panggil `em.flush()`, ubah kembali jadi `Pelanggan 1`, commit. Berapa `UPDATE`, dan apa isi
  akhirnya? Bagaimana kalau baris `flush` dihapus?
- **Pertanyaan varian:** Sebuah service menyimpan `Customer` hasil transaksi pertama di field sebagai "cache".
  Method `@Transactional` berikutnya memanggil `findById` untuk id yang sama, lalu memanggil setter
  pada objek **dari field**. `UPDATE` apa yang keluar saat commit, dan kenapa?
- **Kriteria tuntas:** Dengan flush: dua `UPDATE`, isi akhir `Pelanggan 1`, karena salinan
  pembanding diperbarui saat flush pertama. Tanpa flush: nol `UPDATE`, karena saat commit
    objek sama dengan salinan awal. Varian: tidak ada. Objek di field detached (persistence context-nya
  sudah selesai), sedangkan objek managed hasil `findById` tidak diubah. Tidak ada error.
- **Jawaban keliru yang lazim:** "Setiap setter menghasilkan satu `UPDATE`." "Id-nya sama, jadi ikut tersimpan." "Dengan flush,
  `UPDATE` kedua tidak perlu karena nilainya sama dengan saat dimuat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kapan baris `update` muncul di A: sebelum atau sesudah
  tulisan "hampir berakhir"? Di B, urutan `update` dan `select count`? Berapa `update` di D?
- **Perintah:**
  ```
  cat > src/main/java/lab/idp/toko/latihan/NamaService.java <<'EOF'
  package lab.idp.toko.latihan;

  import lab.idp.toko.Customer;
  import lab.idp.toko.CustomerRepository;
  import org.springframework.stereotype.Service;
  import org.springframework.transaction.annotation.Transactional;

  @Service
  class NamaService {

      private final CustomerRepository repo;

      NamaService(CustomerRepository repo) { this.repo = repo; }

      @Transactional
      public void ubah(long id, String nama) {
          Customer c = repo.findById(id).orElseThrow();
          c.setFullName(nama);
      }

      public void ubahTanpaTransaksi(long id, String nama) {
          Customer c = repo.findById(id).orElseThrow();
          c.setFullName(nama);
      }
  }
  EOF
  ```
  ```
  cat > src/main/java/lab/idp/toko/latihan/K3.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.persistence.EntityManager;
  import lab.idp.toko.Customer;
  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.stereotype.Component;
  import org.springframework.transaction.support.TransactionTemplate;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k3")
  class K3 implements ApplicationRunner {

      private final EntityManager em;
      private final TransactionTemplate tx;
      private final NamaService nama;

      K3(EntityManager em, TransactionTemplate tx, NamaService nama) {
          this.em = em;
          this.tx = tx;
          this.nama = nama;
      }

      private String namaDiDb(long id) {
          return tx.execute(s -> em.createQuery("select c.fullName from Customer c where c.id = " + id, String.class)
                  .getSingleResult());
      }

      @Override
      public void run(ApplicationArguments args) {
          System.out.println("### A. ubah field, tanpa save, tanpa flush");
          tx.executeWithoutResult(s -> {
              Customer c = em.find(Customer.class, 1L);
              c.setFullName("Satu (diubah)");
              System.out.println(">> setFullName selesai, blok transaksi hampir berakhir");
          });
          System.out.println(">> commit selesai, di DB: " + namaDiDb(1));

          System.out.println("### B. flush otomatis sebelum query");
          tx.executeWithoutResult(s -> {
              Customer c = em.find(Customer.class, 2L);
              c.setFullName("Dua (diubah)");
              System.out.println(">> mau menjalankan query");
              long n = em.createQuery("select count(c) from Customer c where c.fullName like '%diubah%'", Long.class)
                      .getSingleResult();
              System.out.println(">> query selesai, hasil: " + n);
              s.setRollbackOnly();
          });
          System.out.println(">> sesudah rollback, di DB: " + namaDiDb(2));

          System.out.println("### C. lewat @Transactional");
          nama.ubah(4L, "Empat (lewat @Transactional)");
          System.out.println(">> di DB: " + namaDiDb(4));

          System.out.println("### D. tanpa @Transactional");
          nama.ubahTanpaTransaksi(5L, "Lima (tanpa transaksi)");
          System.out.println(">> di DB: " + namaDiDb(5));
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jalan --latihan=k3
  reseed     # kembalikan data (K3 mengubah tiga nama)
  ```
- **Hasil diharapkan:**
  ```
  ### A. ubah field, tanpa save, tanpa flush
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  >> setFullName selesai, blok transaksi hampir berakhir
  update customers set email=?,full_name=? where id=?
  select c1_0.full_name from customers c1_0 where c1_0.id=1
  >> commit selesai, di DB: Satu (diubah)
  ### B. flush otomatis sebelum query
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  >> mau menjalankan query
  update customers set email=?,full_name=? where id=?
  select count(c1_0.id) from customers c1_0 where c1_0.full_name like '%diubah%' escape ''
  >> query selesai, hasil: 2
  select c1_0.full_name from customers c1_0 where c1_0.id=2
  >> sesudah rollback, di DB: Pelanggan 2
  ### C. lewat @Transactional
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  update customers set email=?,full_name=? where id=?
  select c1_0.full_name from customers c1_0 where c1_0.id=4
  >> di DB: Empat (lewat @Transactional)
  ### D. tanpa @Transactional
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  select c1_0.full_name from customers c1_0 where c1_0.id=5
  >> di DB: Pelanggan 5
  ```
  Di A `update` muncul **sesudah** tulisan "hampir berakhir": saat commit, tanpa `save`.
  Di B `update` mendahului `select count`, tetapi rollback membatalkannya (`Pelanggan 2`).
  Di C `@Transactional` menghasilkan hal yang sama dengan A. Di D **tidak ada `update`**
  dan datanya tetap `Pelanggan 5`: tanpa error.
- **Gerbang 2:** Kalau mentee heran kenapa D diam: minta ia menunjuk di log di mana
  `findById` selesai dan transaksinya ditutup. Hubungkan ke Break-it 1.
