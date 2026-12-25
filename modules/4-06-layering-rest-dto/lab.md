# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/4-06` (dari Persiapan di `index.md`). Fungsi `nyala`, `mati`, `api`, `pm` harus
terdefinisi. Dari K4 dan K5, `pom.xml` sudah punya MapStruct (processor sesudah Lombok) dan
ArchUnit, dan `ArsitekturTest` sudah disalin.

## Hasil akhir
API yang **perilakunya sama** dengan kode awal, tetapi berlapis: `controller`, `service`,
`repository`, `entity`, `dto`, `mapper`. Tiga aturan ArchUnit hijau. Plus `LAYER.md`.

## Langkah
1. **Rekam perilaku awal.**
  ```
  ambil() { for u in '/api/v1/orders?size=3&page=1' /api/v1/orders/1 /api/v1/orders/999; do api "$u" | sed 's/"timestamp":"[^"]*",//'; done; }
  nyala && ambil > sebelum.txt; mati
  ```
2. **Lab 4.1, pisahkan layer.** Di `dto`: `CreateOrderRequest`, `OrderResponse` (dengan item),
   `OrderSummary` (tanpa item), dan `PageResponse<T>` (`content, page, size, totalElements,
   totalPages`), semuanya `record`, nama field sama dengan JSON lama. Di `service`: `OrderService`
   memegang transaksi dan aturan (`400` item kosong, `404` pelanggan atau order, `422` total di
   atas satu juta) lewat exception sendiri ber-`@ResponseStatus`. Controller hanya HTTP.
3. **Lab 4.2, mapper.** `mapper/OrderMapper` (MapStruct, `unmappedTargetPolicy = ERROR`). Daftar
   **tidak** boleh memuat item. Pembuatan order tetap lewat constructor dan `addItem`, bukan mapper.
4. **Buktikan sama.** Kompilasi classpath ulang bila perlu, lalu:
  ```
  nyala && ambil > sesudah.txt
  diff sebelum.txt sesudah.txt && echo SAMA
  api /api/v1/orders -i -H 'Content-Type: application/json' -d '{"customerId":1,"items":[{"productName":"Kopi Susu","quantity":2,"unitPrice":18000}]}'
  mati
  ```
   `POST` harus `201` dengan `Location`. Ulangi `422`, `404`, `400` dari K2.
5. **Hitung query.** Di `app.log`, hitung baris `org.hibernate.SQL` untuk daftar `size=50`
   (paling banyak 2) dan satu detail (tepat 1).
6. **Lab 4.14, jaga.** `./mvnw clean test` harus hijau. Lalu buat ia merah sekali: tambahkan field
   bertipe `OrderRepository` di controller, jalankan, baca pesannya, kembalikan.
7. **`LAYER.md`** (kata sendiri): tabel tiap layer (boleh, tidak boleh, contoh dari kodemu);
   `## Kenapa DTO` berisi tiga kerusakan dari K3; `## Yang tidak dijaga ArchUnit` 2 sampai 3 butir.

## Petunjuk khusus modul
- `LazyInitializationException` atau `500` sesudah refactor: "Di mana transaksi berakhir, dan di
  mana pemetaan terjadi?"
- `Unmapped target property`: "Field DTO mana yang tidak punya sumber bernama sama?"
- `diff` beda urutan field: "Urutan JSON record mengikuti apa?"
- Daftar lebih dari 2 query: "Method repository mana yang membawa pelanggan sekalian?"
- Test merah `controller ... entity`: "Tipe apa yang masih disebut controller, termasuk di
  signature?"
- `BeanCreationException` untuk mapper: "Apakah `componentModel` diisi? Apakah `Impl` terbentuk?"
