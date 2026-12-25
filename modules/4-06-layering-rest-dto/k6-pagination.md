# K6. Pagination dan sorting: `Pageable` dan bentuk halaman yang stabil [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Daftar tanpa batas suatu hari mengirim seluruh tabel. `Pageable` membaca
  `?page=&size=&sort=` dan meneruskannya ke query. Bentuk JSON halaman sebaiknya **record milikmu**,
  bukan `Page` mentah.
- **Mekanisme:** Spring mengisi parameter `Pageable` di controller. `page` mulai dari `0`.
  `@PageableDefault` memberi bawaan. Repository mengembalikan `Page`: query data dengan
  `offset`/`fetch`, ditambah `count` bila perlu. Ukuran maksimal diatur
  `spring.data.web.pageable.max-page-size` (bawaan besar: 2000). Menyerialisasi `PageImpl` apa
  adanya memunculkan WARN: bentuk JSON-nya tidak dijamin.
- **Analogi:** Katalog dengan nomor halaman. Analogi ini berhenti di satu titik: katalog tidak
  berubah saat kamu membaliknya, tabel bisa (baris bergeser antar halaman).
- **Contoh konkret:** Hands-on: urutan, batas, parameter ngawur.
- **Salah kaprah umum:** (1) "`sort` apa pun aman." Nama properti salah menjadi `500`, dan klien
  bisa mengurutkan memakai kolom tanpa index. (2) "Urutan tidak perlu unik." Tanpa penentu kedua
  (`id`), baris bisa dobel atau hilang antar halaman. (3) "`size` dibatasi klien yang baik."
- **Pendalaman:** [B] keyset pagination untuk halaman dalam.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kenapa urutan `totalAmount` perlu ditambah `id`?
- **Pertanyaan varian:** Klien mengirim `size=100000`. Apa yang kamu inginkan, dan di mana
  mengaturnya?
- **Kriteria tuntas:** Nilai seri tidak punya urutan pasti, jadi halaman bisa tumpang tindih.
  Varian: dipotong ke batas yang kamu tetapkan lewat `max-page-size`.
- **Jawaban keliru yang lazim:** "Database selalu mengurutkan menurut `id`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Status untuk `page=99`, `size=0`, dan `sort=ngawur`?
  Berapa `size` untuk `size=100000`?
- **Perintah:**
  ```
  mkdir -p src/main/java/lab/idp/toko/latihan
  cat > src/main/java/lab/idp/toko/latihan/HalamanController.java <<'EOF'
  package lab.idp.toko.latihan;

  import lab.idp.toko.entity.Order;
  import lab.idp.toko.repository.OrderRepository;
  import org.springframework.data.domain.*;
  import org.springframework.web.bind.annotation.*;

  @RestController // latihan: Page mentah
  class HalamanController {

      private final OrderRepository orders;

      HalamanController(OrderRepository orders) { this.orders = orders; }

      @GetMapping("/latihan/halaman")
      Page<String> halaman(Pageable pageable) { return orders.findAll(pageable).map(Order::getOrderNo); }
  }
  EOF
  nyala
  api '/api/v1/orders?page=2&size=2&sort=totalAmount,desc&sort=id'
  grep -o 'order by .*' app.log | tail -1
  api '/api/v1/orders?page=99&size=2'
  api '/api/v1/orders?size=0' | grep -oE '"size":[0-9]+'
  api '/api/v1/orders?sort=ngawur'
  grep -m1 -oE "No property '[a-z]+' found" app.log
  api '/api/v1/orders?size=100000' | grep -oE '"size":[0-9]+'
  api '/latihan/halaman?size=2'
  grep -m1 -oE 'Serializing PageImpl instances as-is is not supported' app.log
  nyala --spring.data.web.pageable.max-page-size=100
  api '/api/v1/orders?size=100000' | grep -oE '"size":[0-9]+'
  mati; rm -r src/main/java/lab/idp/toko/latihan
  ```
- **Hasil diharapkan:** Halaman berisi 2 order termahal urutan ke-5 dan ke-6 dengan `totalPages`;
  SQL berakhir `order by o1_0.total_amount desc,o1_0.id offset ? rows fetch first ? rows only`
  (nama alias bisa beda). `page=99`: `content` kosong, `200`. `size=0` kembali ke bawaan `20`.
  `sort=ngawur`: `500` dan `No property 'ngawur' found`. `size=100000`: `2000`, lalu `100`.
  `Page` mentah membawa `pageable`, `sort`, `first`, `numberOfElements`, dan memunculkan WARN.
- **Gerbang 2:** Kalau mentee menganggap `500` untuk `sort` salah itu wajar: tanya siapa yang
  salah, klien atau server, dan status apa yang cocok.
