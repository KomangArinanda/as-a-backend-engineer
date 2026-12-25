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
- **Pendalaman:** [B] efeknya ke pool koneksi saat serialisasi lambat (TODO(verify)).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim mematikan open-in-view lalu dua endpoint menjadi error 500. Rekanmu mau
  menyalakannya lagi. Apa argumenmu?
- **Pertanyaan varian:** Kenapa endpoint yang sama cepat di laptop dengan open-in-view tetapi
  lambat di produksi?
- **Kriteria tuntas:** Error itu menunjukkan akses lazy di luar transaksi yang sebelumnya
  berubah menjadi query tambahan diam-diam. Perbaiki query di service (`join fetch`, graph,
  proyeksi), jangan menyembunyikan lagi. Varian: jumlah query ikut jumlah data.
- **Jawaban keliru yang lazim:** "Nyalakan lagi, lebih praktis."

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
