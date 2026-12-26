# K6. Open-in-view: kenapa N+1 di controller tidak ketahuan [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di aplikasi web, `spring.jpa.open-in-view` **aktif** secara bawaan. Persistence
  context tetap terbuka sampai respons selesai, jadi relasi LAZY bisa dimuat di controller
  atau saat serialisasi JSON tanpa `LazyInitializationException`.
- **Mekanisme:** Sebuah interceptor membuka `EntityManager` di awal request dan menutupnya di
  akhir. Query `findAll` berjalan di transaksinya sendiri, lalu tiap akses lazy berikutnya
  mengirim query baru, di luar transaksi itu. N+1 jadi **diam**: tidak ada error, hanya
  lambat. Spring Boot mencetak WARN saat start untuk mengingatkan. Mematikannya
  (`spring.jpa.open-in-view=false`) membuat akses lazy di luar transaksi gagal keras, jadi
  kamu terpaksa memuat data dengan sengaja di service. Modul 4-06 memakai keadaan itu.
- **Analogi:** Kasir yang membiarkan gudang terbuka sampai pelanggan pulang. Barang tertinggal
  masih bisa diambil, tetapi tiap ambil satu kali jalan. Analogi ini berhenti di satu titik:
  gudang yang terbuka juga menahan koneksi database.
- **Contoh konkret:** Hands-on: satu endpoint, dua pengaturan.
- **Salah kaprah umum:** (1) "Tidak ada error berarti query-nya benar." (2) "Open-in-view
  memperbaiki N+1." Ia menyembunyikannya. (3) "Matikan lalu selesai." Kamu tetap harus
  memuat relasi dengan query yang tepat.
- **Pendalaman:** [B] efeknya ke pool koneksi saat serialisasi lambat (koneksi tertahan sudah dicek; dampak di bawah beban belum).

## Studi kasus (dipakai di halaman materi)
Endpoint `/dapur` (`items.findAll()` lalu `getOrder().getCustomer()` di controller): bawaan
`200` dengan 101 `select`; `open-in-view=false` `500` (`Could not initialize proxy ... no
session`), 1 `select`; dengan query `join fetch` dan `false`: `200`, 1 `select`. Pool: sesudah
`findAll` di dalam request, koneksi aktif 1 saat `true` dan 0 saat `false`. Cerita rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** open-in-view mati. Service `@Transactional(readOnly = true)` mengembalikan
  `List<Order>` dari `findAll()`, lalu controller menyusun teks berisi nama pelanggan. Apa
  yang terjadi, dan di mana kamu memperbaikinya?
- **Pertanyaan varian:** Test MockMvc (request jalan di thread tes) yang diberi `@Transactional` hijau, tetapi di produksi (open-in-view
  mati) endpoint itu melempar `LazyInitializationException`. Kenapa bisa beda?
- **Kriteria tuntas:** `LazyInitializationException`: transaksi selesai saat service kembali, anotasi saja
  tidak memuat relasi. Perbaiki di service atau repository (`join fetch`, graph, atau ubah ke
  DTO selagi transaksi terbuka). Varian: transaksi test menjaga persistence context tetap
  terbuka selama request yang berjalan di thread yang sama.
- **Jawaban keliru yang lazim:** "Tambah `@Transactional` sudah cukup, datanya ikut." "Nyalakan lagi open-in-view."

## Hands-on
Modul ini memakai web hanya di sini (port `58040`). REST baru diajarkan di 4-06.
- **Prediksi (pertanyaan ke mentee):** Endpoint membaca jumlah item 50 order tanpa
  `@Transactional`. Status HTTP dan jumlah `select` dengan pengaturan bawaan? Dengan `false`?
- **Perintah:**
  ```
  cat > src/main/java/lab/idp/toko/latihan/K6.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.util.List;
  import lab.idp.toko.OrderRepository;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.web.bind.annotation.GetMapping;
  import org.springframework.web.bind.annotation.RestController;

  @RestController
  @ConditionalOnProperty(name = "latihan", havingValue = "k6")
  class K6 {

      private final OrderRepository orders;

      K6(OrderRepository orders) { this.orders = orders; }

      @GetMapping("/k6/orders") // tanpa @Transactional, sengaja
      List<String> daftar() {
          return orders.findAll().stream()
                  .map(o -> o.getOrderNo() + " " + o.getItems().size())
                  .toList();
      }
  }
  EOF
  ./mvnw -q -DskipTests compile
  web() {
    java -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication --latihan=k6 \
      --spring.main.web-application-type=servlet --server.port=58040 "$@" > k6.log 2>&1 &
    APP=$!
    for i in $(seq 60); do curl -s -o /dev/null localhost:58040 && break; sleep 1; done
    curl -s -o /dev/null -w 'status %{http_code}\n' localhost:58040/k6/orders
    kill $APP; wait $APP
    echo "select: $(grep -c '^select' k6.log)"
  }
  web
  grep -o 'spring.jpa.open-in-view is enabled by default' k6.log
  web --spring.jpa.open-in-view=false
  grep -m1 -oE 'LazyInitializationException: [A-Za-z ]+' k6.log
  rm k6.log
  ```
- **Hasil diharapkan:**
  ```text
  status 200
  select: 51
  spring.jpa.open-in-view is enabled by default
  status 500
  select: 1
  LazyInitializationException: Cannot lazily initialize collection of role
  ```
  Bawaan: `200` dengan 51 `select` (1 + 50), dan WARN di log. Dengan `false`: `500`, satu
  `select`, lalu `LazyInitializationException`.
- **Gerbang 2:** Kalau mentee bilang `200` berarti beres: minta ia menghitung `select`.
