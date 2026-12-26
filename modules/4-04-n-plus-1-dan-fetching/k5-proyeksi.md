# K5. Proyeksi DTO: ambil kolom yang dipakai saja [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Halaman daftar biasanya butuh beberapa kolom, bukan entity utuh. **Proyeksi**
  mengembalikan bentuk itu langsung dari query: interface (getter), record lewat
  **constructor expression** (`select new paket.Record(...)`), atau record sebagai tipe balik
  query turunan.
- **Mekanisme:** Hibernate hanya menulis kolom yang diminta di `select`. Hasilnya **bukan
  entity**: tidak masuk persistence context, tidak ada dirty checking, tidak ada proxy, jadi
  tidak bisa memicu N+1 dan `entity=0`. Agregasi (`count`, `sum`) dikerjakan database, tanpa
  memuat koleksi. **Kapan:** baca saja (daftar, laporan, API keluaran). Pakai entity kalau
  kamu akan mengubah datanya. Untuk memeriksa biayanya, ambil SQL dari log dan jalankan
  `EXPLAIN` seperti di 3-03.
- **Analogi:** Meminta rekap nilai, bukan memfotokopi seluruh map siswa. Analogi ini berhenti
  di satu titik: rekap itu tidak bisa kamu coret lalu otomatis mengubah mapnya.
- **Contoh konkret:** Hands-on: tiga gaya proyeksi pada order `PAID`.
- **Salah kaprah umum:** (1) "Proyeksi selalu lebih cepat jauh." Untuk beberapa baris
  bedanya kecil; ukur. (2) "Saya bisa `save` objek proyeksi." Bukan entity. (3) "Interface
  projection otomatis hemat." Getter yang menunjuk relasi (`getCustomer()`) bisa membuat
  query mengambil lebih banyak; cek SQL-nya di log. (4) "Nama getter bebas." Harus cocok dengan alias.
- **Pendalaman:** [B] proyeksi dinamis (`Class<T>` sebagai parameter).

## Studi kasus (dipakai di halaman materi)
Dicek: interface proyeksi dengan `Customer getCustomer()` (query turunan) menghasilkan satu
query yang mengambil semua kolom customer dan `entity=16`. Interface bersarang berisi
`getFullName()` memberi SQL dan `entity=16` yang sama. Interface datar beralias: `entity=0`,
hanya `order_no` dan `full_name`. Cerita laporannya rekaan. `sum` tanpa baris anak bernilai
`NULL`; pakai `coalesce`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Layar daftar 200 order butuh nomor order, nama pelanggan, dan total belanja yang
  dihitung dari item (`quantity * unitPrice`). Order tanpa item tetap muncul dengan total 0.
  Gambarkan querynya. Berapa entity yang dimuat?
- **Pertanyaan varian:** Query total itu kemudian diberi `left join o.pembayaran p` dan `sum(p.jumlah)` di
  sebelah total belanja. Order dengan 3 item dan 2 pembayaran: angka apa yang keluar, dan apa
  perbaikanmu?
- **Kriteria tuntas:** Constructor expression, `left join` ke item, `coalesce(sum(...), 0)`, `group by` per
  order, satu baris per order, `entity=0`. Varian: dua koleksi saling mengalikan (6 baris), jadi total
  belanja terhitung 2 kali dan total bayar 3 kali. Hitung salah satu terpisah (query kedua atau
  subquery), lalu buktikan dengan angka di database.
- **Jawaban keliru yang lazim:** "Proyeksi sudah pasti optimal." "Pakai `distinct`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa SQL dan entity tiap gaya? Kolom apa saja
  yang muncul di `select` versi turunan?
- **Perintah:**
  ```
  cat > src/main/java/lab/idp/toko/latihan/K5Repo.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.math.BigDecimal;
  import java.util.List;
  import lab.idp.toko.Order;
  import org.springframework.data.jpa.repository.JpaRepository;
  import org.springframework.data.jpa.repository.Query;

  // Proyeksi interface: nama getter harus sama dengan alias di select.
  interface Tampilan {
      String getOrderNo();
      String getPelanggan();
  }

  record Rekap(String orderNo, String pelanggan, long jumlahItem) {}

  record NoTotal(String orderNo, BigDecimal totalAmount) {}

  interface K5Repo extends JpaRepository<Order, Long> {

      @Query("select o.orderNo as orderNo, c.fullName as pelanggan from Order o join o.customer c where o.status = :status order by o.id")
      List<Tampilan> tampilan(String status);

      // Constructor expression: nama kelas lengkap dengan package.
      @Query("select new lab.idp.toko.latihan.Rekap(o.orderNo, c.fullName, count(i)) from Order o join o.customer c join o.items i where o.status = :status group by o.id, o.orderNo, c.fullName order by o.id")
      List<Rekap> rekap(String status);

      // Tanpa @Query: Spring Data menyusun select dari komponen record.
      List<NoTotal> findByStatusOrderById(String status);
  }
  EOF
  cat > src/main/java/lab/idp/toko/latihan/K5.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.stereotype.Component;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k5")
  class K5 implements ApplicationRunner {

      private final K5Repo repo;
      private final Ukur ukur;

      K5(K5Repo repo, Ukur ukur) {
          this.repo = repo;
          this.ukur = ukur;
      }

      @Override
      public void run(ApplicationArguments args) {
          ukur.jalankan("interface", () -> {
              var r = repo.tampilan("PAID");
              return "baris=" + r.size() + " " + r.getFirst().getOrderNo() + " " + r.getFirst().getPelanggan();
          });
          ukur.jalankan("record", () -> {
              var r = repo.rekap("PAID");
              return "baris=" + r.size() + " " + r.getFirst();
          });
          ukur.jalankan("turunan", () -> {
              var r = repo.findByStatusOrderById("PAID");
              return "baris=" + r.size() + " " + r.getFirst().orderNo();
          });
      }
  }
  EOF
  ./mvnw -q -DskipTests compile
  jalan --latihan=k5 | grep '^>>'
  lari --latihan=k5 | grep '^select'
  q=$(lari --latihan=k5 | grep '^select' | grep 'count(' | sed "s/?/'PAID'/")
  pm -c "EXPLAIN (ANALYZE, COSTS OFF, TIMING OFF, SUMMARY OFF) $q"
  ```
- **Hasil diharapkan:** (rencana query bisa berbeda)
  ```text
  >> interface | SQL=1 | entity=0 | ms=115 | baris=16 ORD-00003 Pelanggan 3
  >> record | SQL=1 | entity=0 | ms=29 | baris=16 Rekap[orderNo=ORD-00003, pelanggan=Pelanggan 3, jumlahItem=4]
  >> turunan | SQL=1 | entity=0 | ms=33 | baris=16 ORD-00003
  select o1_0.order_no,c1_0.full_name from orders o1_0 join customers c1_0 on c1_0.id=o1_0.customer_id where o1_0.status=? order by o1_0.id
  select o1_0.order_no,c1_0.full_name,count(i1_0.id) from orders o1_0 join customers c1_0 on ...
  select o1_0.order_no,o1_0.total_amount from orders o1_0 where o1_0.status=? order by o1_0.id
   Sort (actual rows=16.00 loops=1)
     ->  HashAggregate (actual rows=16.00 loops=1)
           ->  Hash Join (actual rows=40.00 loops=1)
           ... (Seq Scan pada order_items, orders, customers)
  ```
  Tiga gaya, masing-masing satu statement, `entity=0`. `select` versi turunan hanya
  `order_no` dan `total_amount`. Di rencana, baris paling atas menunjukkan 16 baris: database
  yang menghitung item, bukan Java.
- **Gerbang 2:** Kalau mentee mengira `count(i)` memuat item: tunjukkan `entity=0`.
