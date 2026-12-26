# K2. JOIN FETCH: satu query, dan harganya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `join fetch` di JPQL menyuruh Hibernate mengambil relasi **dalam query yang
  sama** dan mengisinya ke entity. `join` biasa hanya memfilter, tidak mengisi. Untuk
  `@ManyToOne` hampir gratis. Untuk koleksi, database mengirim satu baris **per anak**,
  jadi kolom order dan customer terulang.
- **Mekanisme:** SQL-nya `join` biasa. Hibernate menyusun ulang baris menjadi objek: id yang
  sama menjadi objek yang sama. Pada versi referensi, hasil `select o ... join fetch o.items`
  berisi tiap order **sekali** walau `distinct` tidak ditulis. Slide dan tutorial lama
  menyuruh `SELECT DISTINCT` untuk itu. Sekarang tidak perlu, dan kalau ditulis, `distinct`
  ikut ke SQL, jadi database mengerjakan penyaringan yang tidak berguna. `join fetch` adalah
  inner join: order **tanpa item** hilang dari hasil. Pakai `left join fetch` kalau mereka
  harus tetap muncul.
- **Analogi:** Kurir yang membawa paket beserta isinya sekali jalan. Tetapi alamat penerima
  ditulis ulang di tiap barang. Analogi ini berhenti di satu titik: Hibernate membuang
  salinan alamat itu setelah sampai, biaya kirimnya tetap sudah dibayar.
- **Contoh konkret:** Hands-on: empat query, plus hitungan baris di `psql`.
- **Salah kaprah umum:** (1) "Harus `distinct` supaya order tidak dobel." Tidak pada versi
  referensi. (2) "Satu query pasti paling cepat." Perkalian baris bisa mahal, terutama
  kalau anaknya banyak. (3) "Saya fetch dua koleksi sekaligus saja." Dua koleksi saling
  mengalikan baris, dan dua `List` sekaligus ditolak Hibernate (`MultipleBagFetchException:
  cannot simultaneously fetch multiple bags`). (4) "`join` sama dengan `join fetch`." `join` tidak mengisi relasi.
- **Pendalaman:** [B] `Set` lawan `List` untuk koleksi.

## Studi kasus (dipakai di halaman materi)
Fakta tambahan: `join` biasa lalu membaca `items` menghasilkan `SQL=51`, `entity=175`.
Layar "pesanan berisi Kopi Susu" memakai `join fetch o.items i where i.productName = :p`:
`order=25 item=25` (koleksi terpotong sesuai syarat). Dengan `join fetch o.items` dan syarat
lewat `exists`: `order=25 item=74`. Keduanya `SQL=1`. Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `join fetch o.items` untuk 200 order, rata-rata 30 item per order. Kolom order dan
  customer kira-kira 400 byte per baris. Berapa baris yang dikirim, berapa byte data order dan
  customer yang melintas, dan berapa byte yang sebenarnya berbeda?
- **Pertanyaan varian:** `Toko` punya dua koleksi `List`: `karyawan` dan `produk`. Rekanmu mengubah keduanya
  menjadi `Set` supaya dua `join fetch` sekaligus tidak ditolak. Apa yang berubah, dan apa
  yang masih jadi masalah?
- **Kriteria tuntas:** 6.000 baris; kira-kira 2,4 MB data order dan customer (6.000 x 400 byte), padahal yang
  berbeda hanya sekitar 80 KB (200 x 400). Varian: query jadi diterima, tetapi baris tetap
  saling mengalikan (karyawan x produk per toko); muat salah satu terpisah (batch atau query
  kedua).
- **Jawaban keliru yang lazim:** "Database mengirim 200 baris." "Pakai `Set`, selesai."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa SQL tiap query? `order=` berapa walau
  barisnya 125? Berapa hasil `join fetch` dan `left join fetch` kalau ada satu order tanpa item?
- **Perintah:**
  ```
  cat > src/main/java/lab/idp/toko/latihan/K2Repo.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.util.List;
  import lab.idp.toko.Order;
  import org.springframework.data.jpa.repository.JpaRepository;
  import org.springframework.data.jpa.repository.Query;

  interface K2Repo extends JpaRepository<Order, Long> {

      @Query("select o from Order o join fetch o.customer")
      List<Order> denganCustomer();

      @Query("select o from Order o join fetch o.customer join fetch o.items")
      List<Order> lengkap();

      @Query("select distinct o from Order o join fetch o.customer join fetch o.items")
      List<Order> lengkapDistinct();

      @Query("select o from Order o join fetch o.customer left join fetch o.items")
      List<Order> lengkapLeft();
  }
  EOF
  cat > src/main/java/lab/idp/toko/latihan/K2.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.stereotype.Component;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k2")
  class K2 implements ApplicationRunner {

      private final K2Repo repo;
      private final Ukur ukur;

      K2(K2Repo repo, Ukur ukur) {
          this.repo = repo;
          this.ukur = ukur;
      }

      private String baca(java.util.List<lab.idp.toko.Order> orders, boolean item) {
          int n = 0;
          for (var o : orders) {
              o.getCustomer().getFullName();
              if (item) n += o.getItems().size();
          }
          return "order=" + orders.size() + " item=" + n;
      }

      @Override
      public void run(ApplicationArguments args) {
          ukur.jalankan("customer", () -> baca(repo.denganCustomer(), false));
          ukur.jalankan("customer + item", () -> baca(repo.lengkap(), true));
          ukur.jalankan("pakai distinct", () -> baca(repo.lengkapDistinct(), true));
          ukur.jalankan("left join", () -> baca(repo.lengkapLeft(), true));
      }
  }
  EOF
  ./mvnw -q -DskipTests compile
  jalan --latihan=k2 | grep '^>>'
  lari --latihan=k2 | grep '^select' | grep -c 'select distinct'
  pm -tAc "SELECT count(*) FROM orders o JOIN order_items i ON i.order_id = o.id"
  pm -c "INSERT INTO orders (order_no, customer_id, status, total_amount, created_at) VALUES ('ORD-KOSONG', 1, 'PENDING', 0, now())"
  jalan --latihan=k2 | grep -E '^>> (customer \+|left)' | cut -d'|' -f1,5
  reseed
  ```
- **Hasil diharapkan:**
  ```text
  >> customer | SQL=1 | entity=100 | ms=161 | order=50 item=0
  >> customer + item | SQL=1 | entity=225 | ms=77 | order=50 item=125
  >> pakai distinct | SQL=1 | entity=225 | ms=56 | order=50 item=125
  >> left join | SQL=1 | entity=225 | ms=30 | order=50 item=125
  1
  125
  INSERT 0 1
  >> customer + item | order=50 item=125
  >> left join | order=51 item=125
  ```
  Keempatnya **satu** statement. `order=50 item=125` sama dengan dan tanpa `distinct`,
  padahal join menghasilkan 125 baris. Hanya satu query yang menulis `select distinct` di SQL.
  Sesudah order tanpa item ditambahkan, inner join tetap 50 dan `left join` 51.
- **Gerbang 2:** Kalau mentee heran kenapa `entity=100` di baris pertama: 50 order dan 50
  customer dimuat dari satu `join`.
