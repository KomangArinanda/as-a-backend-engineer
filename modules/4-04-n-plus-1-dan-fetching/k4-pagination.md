# K4. Pagination dengan koleksi: paging di memori, dua langkah, dan batch [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `LIMIT` bekerja pada **baris**, sedangkan halamanmu dihitung dalam **order**.
  Join dengan koleksi membuat satu order menjadi beberapa baris, jadi `LIMIT 10` di atas
  join memotong order di tengah. Hibernate harus memilih: menaruh `LIMIT` di subquery order,
  atau mengambil **semua** baris lalu memotong di memori.
- **Mekanisme:** Pada versi referensi, kasus biasa ditangani di SQL: order dipilih dulu di
  subquery yang diberi `offset ... fetch first`, baru di-join ke item. Kalau urutannya
  memakai kolom **koleksi** (`order by i.productName`), subquery itu tidak cukup. Hibernate
  kembali ke cara lama: tanpa `LIMIT` di SQL, semua entity dimuat, dan muncul peringatan
  `HHH90003004: ... applying in memory`. Hasilnya benar, jadi tidak ada yang gagal sampai
  datanya besar. Versi Hibernate lama melakukan ini untuk **setiap** fetch koleksi dengan
  pagination, dan banyak tutorial menulis begitu. Cek di versimu, jangan menghafal.
  Perbaikan: (1) **dua langkah**: ambil id satu halaman (urutkan di database), lalu muat
  order itu lengkap. (2) **batch**: query halaman tanpa fetch koleksi, lalu
  `hibernate.default_batch_fetch_size` (atau `@BatchSize`) memuat relasi untuk banyak id
  sekaligus. Jumlah query kecil dan tetap. (3) Jaring pengaman:
  `hibernate.query.fail_on_pagination_over_collection_fetch=true` membuat paging di memori
  menjadi error.
- **Analogi:** Minta "10 keluarga pertama" dari daftar per orang. Kalau daftarnya diurutkan
  menurut nama anak, petugas harus membaca seluruh daftar dulu. Analogi ini berhenti di satu
  titik: petugas manusia akan protes, Hibernate hanya mencetak satu baris WARN.
- **Contoh konkret:** Hands-on pada 20 ribu order (50 ribu item).
- **Salah kaprah umum:** (1) "Paging sudah benar karena hasilnya 10." Hitung entity yang
  dimuat, bukan baris hasil. (2) "Peringatan WARN bisa diabaikan." Itu tanda seluruh tabel
  masuk memori. (3) "Batch menghilangkan N+1 jadi 1 query." Ia menjadi beberapa query yang
  jumlahnya kecil. (4) "Pakai `join fetch` di koleksi yang difilter dengan paging." Di versi
  referensi, menaruh syarat pada alias koleksi itu (`where i.productName = ...`) bersama
  paging menghasilkan SQL yang ditolak PostgreSQL. Filter lewat `exists`, atau dua langkah.
- **Pendalaman:** [S] keyset pagination (3-05) untuk halaman yang dalam.

## Studi kasus (dipakai di halaman materi)
Halaman "pesanan berisi Kopi Susu" (`join fetch o.items i where i.productName = :p` plus
`Pageable`) gagal: `ERROR: missing FROM-clause entry for table "i1_0"`. Perbaikan: query tanpa
fetch koleksi, syarat lewat `exists`: `SQL=12`, dengan `default_batch_fetch_size=100` `SQL=3`
(`order=10 item=30`). Juga dicek: `tanpa fetch` dengan batch 4 menghasilkan `SQL=8`.
Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `default_batch_fetch_size=4`. Halaman 10 order (bukan halaman terakhir, 10 customer
  berbeda) diambil tanpa fetch koleksi sebagai `Page`, lalu tiap order dibaca customer dan
  itemnya. Berapa statement? Jelaskan tiap bagiannya.
- **Pertanyaan varian:** Halaman 20 order dengan `join fetch o.customer` saja (tanpa koleksi) dan `Pageable`.
  Apakah Hibernate perlu memotong di memori? Jelaskan dengan hubungan baris dan order.
- **Kriteria tuntas:** 8: halaman (1), count (1), customer 10 id per 4 = 3, item = 3. Varian: tidak. Relasi
  ke satu objek tidak menambah baris, jadi satu baris tetap satu order dan `LIMIT` boleh di SQL.
- **Jawaban keliru yang lazim:** "Batch membuat semuanya 1 query." "Semua `join fetch` plus paging pasti di memori."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Halaman kedua berisi 10 order. Untuk tiap dari
  empat cara, berapa SQL dan kira-kira berapa entity yang dimuat?
- **Perintah:** `besar` mengisi 20 ribu order (seed K1 kembali lewat `reseed`).
  ```
  cat > src/main/java/lab/idp/toko/latihan/K4Repo.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.util.List;
  import lab.idp.toko.Order;
  import org.springframework.data.domain.Page;
  import org.springframework.data.domain.Pageable;
  import org.springframework.data.jpa.repository.JpaRepository;
  import org.springframework.data.jpa.repository.Query;

  interface K4Repo extends JpaRepository<Order, Long> {

      @Query(value = "select o from Order o join fetch o.customer join fetch o.items order by o.id",
              countQuery = "select count(o) from Order o")
      Page<Order> urutId(Pageable halaman);

      @Query(value = "select o from Order o join fetch o.customer join fetch o.items i order by i.productName, o.id",
              countQuery = "select count(o) from Order o")
      Page<Order> urutNamaProduk(Pageable halaman);

      // Dua langkah. Langkah 1: id untuk satu halaman saja.
      @Query(value = "select o.id from Order o join o.items i group by o.id order by min(i.productName), o.id",
              countQuery = "select count(o) from Order o")
      Page<Long> idUrutNamaProduk(Pageable halaman);

      // Langkah 2: muat lengkap hanya order dengan id itu.
      @Query("select o from Order o join fetch o.customer join fetch o.items where o.id in :ids")
      List<Order> lengkap(List<Long> ids);
  }
  EOF
  cat > src/main/java/lab/idp/toko/latihan/K4.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.util.List;
  import java.util.stream.Collectors;
  import lab.idp.toko.Order;
  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.data.domain.PageRequest;
  import org.springframework.data.domain.Sort;
  import org.springframework.stereotype.Component;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k4")
  class K4 implements ApplicationRunner {

      private final K4Repo repo;
      private final Ukur ukur;

      K4(K4Repo repo, Ukur ukur) {
          this.repo = repo;
          this.ukur = ukur;
      }

      private String baca(List<Order> orders) {
          orders.forEach(o -> o.getCustomer().getFullName());
          return orders.stream().map(o -> o.getId() + ":" + o.getItems().size()).toList().toString();
      }

      @Override
      public void run(ApplicationArguments args) {
          var hal = PageRequest.of(1, 10);
          ukur.jalankan("fetch, urut id", () -> baca(repo.urutId(hal).getContent()));
          try {
              ukur.jalankan("fetch, urut produk", () -> baca(repo.urutNamaProduk(hal).getContent()));
          } catch (RuntimeException e) {
              System.out.println(">> fetch, urut produk | " + e.getClass().getSimpleName());
          }
          ukur.jalankan("dua langkah", () -> {
              var ids = repo.idUrutNamaProduk(hal).getContent();
              var peta = repo.lengkap(ids).stream().collect(Collectors.toMap(Order::getId, o -> o));
              return baca(ids.stream().map(peta::get).toList()); // "in" tidak menjaga urutan
          });
          ukur.jalankan("tanpa fetch", () -> baca(repo.findAll(hal.withSort(Sort.by("id"))).getContent()));
      }
  }
  EOF
  ./mvnw -q -DskipTests compile
  besar
  jalan --latihan=k4 | grep -E '^>>|HHH'
  lari --latihan=k4 | grep -m1 -oE 'from \(select .*' | grep -oE 'offset .*only'
  jalan --latihan=k4 --spring.jpa.properties.hibernate.default_batch_fetch_size=100 | grep '^>> tanpa'
  jalan --latihan=k4 --spring.jpa.properties.hibernate.query.fail_on_pagination_over_collection_fetch=true | grep '^>> fetch'
  sed -i.bak 's/@OneToMany(/@org.hibernate.annotations.BatchSize(size = 100)\n    @OneToMany(/' src/main/java/lab/idp/toko/Order.java
  ./mvnw -q -DskipTests compile
  jalan --latihan=k4 | grep '^>> tanpa'
  cp src/main/java/lab/idp/toko/Order.java.bak src/main/java/lab/idp/toko/Order.java && rm src/main/java/lab/idp/toko/Order.java.bak
  ./mvnw -q -DskipTests compile
  reseed
  ```
- **Hasil diharapkan:** (`ms` hanya contoh; bandingkan besarnya)
  ```text
  >> fetch, urut id | SQL=2 | entity=45 | ms=259 | [11:4, 12:1, 13:2, 14:3, 15:4, 16:1, 17:2, 18:3, 19:4, 20:1]
  HHH90003004: firstResult/maxResults specified with collection fetch; applying in memory
  >> fetch, urut produk | SQL=2 | entity=70050 | ms=2759 | [22:3, 23:4, 24:1, 27:4, 29:2, 31:4, 33:2, 34:3, 38:3, 39:4]
  >> dua langkah | SQL=3 | entity=50 | ms=73 | [22:3, 23:4, 24:1, 27:4, 29:2, 31:4, 33:2, 34:3, 38:3, 39:4]
  >> tanpa fetch | SQL=22 | entity=45 | ms=68 | [11:4, 12:1, 13:2, 14:3, 15:4, 16:1, 17:2, 18:3, 19:4, 20:1]
  offset ? rows fetch first ? rows only
  >> tanpa fetch | SQL=4 | entity=45 | ms=72 | [11:4, 12:1, 13:2, 14:3, 15:4, 16:1, 17:2, 18:3, 19:4, 20:1]
  >> fetch, urut id | SQL=2 | entity=45 | ms=170 | [11:4, 12:1, 13:2, 14:3, 15:4, 16:1, 17:2, 18:3, 19:4, 20:1]
  >> fetch, urut produk | JpaSystemException
  >> tanpa fetch | SQL=13 | entity=45 | ms=71 | [11:4, 12:1, 13:2, 14:3, 15:4, 16:1, 17:2, 18:3, 19:4, 20:1]
  ```
  Urut id: paging di SQL (`offset ... fetch first` ada di subquery). Urut produk: WARN dan
  `entity=70050` (20 ribu order, 50 ribu item, 50 customer) untuk menampilkan 10. Dua langkah memberi
  halaman yang sama dengan puluhan entity. Batch global memangkas 22 query menjadi 4.
  `@BatchSize` di `items` hanya membatch item: customer masih satu per satu (13).
- **Gerbang 2:** Kalau mentee hanya melihat `SQL=2` di baris urut produk dan bilang aman:
  tunjukkan `entity=` dan peringatannya.
