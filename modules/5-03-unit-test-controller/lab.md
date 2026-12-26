# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/5-03` (dari Persiapan di `index.md`), package `lab.idp.toko`. `REPO`
dari Persiapan harus terdefinisi (ketik ulang di terminal baru). Berkas `K1Test` sampai
`K5JsonTest` dari K1 sampai K5 boleh kamu biarkan. Berkas itu tidak dinilai.

## Hasil akhir
Satu suite `OrderControllerTest` (slice web, service di-mock) yang mengunci kontrak HTTP
`OrderController`: setiap status code, bentuk `ProblemDetail`, error per field, dan
tidak ada kebocoran. Suite itu cukup tajam untuk **gagal** ketika kode produksi diubah
sedikit (mutasi manual). Plus `CATATAN.md` berisi tabel lima level tes yang kamu isi
dengan kata sendiri.

## Kontrak yang diuji
Baca dulu `OrderController.java`, `GlobalExceptionHandler.java`, `BuatOrderRequest.java`,
dan `OrderResponse.java` seluruhnya. Ringkasnya:
- `POST /orders`: sah `201` dengan header `Location: /orders/{id}` dan body `OrderResponse`.
  Tak sah `400` (`ProblemDetail` dengan `errors` berisi `field` dan `message`). Aturan
  validasi: `customerId` positif, `items` tidak kosong, tiap item `sku` tidak kosong,
  `jumlah` minimal 1, `harga` tidak negatif.
- `GET /orders/{id}`: `200`, `404` bila tidak ada, `400` bila id bukan angka.
- `POST /orders/{id}/bayar`: `200`, `404`, atau `409` bila status tidak mengizinkan.
- Exception tak terduga: `500` dengan `detail` umum. Respons tidak pernah memuat
  `catatanInternal`.

## Langkah
1. **Kerangka.** Buat `src/test/java/lab/idp/toko/OrderControllerTest.java` dengan
   `@WebMvcTest(OrderController.class)`, `MockMvc`, dan `@MockitoBean OrderService`. Tanpa
   `@SpringBootTest`.
2. **Kelompokkan** dengan minimal tiga `@Nested` (mis. `Buat`, `Ambil`, `Bayar`). Nama tes
   menyebut perilaku dan status (mis. `tidakAda_404_problemDetail`).
3. **`POST /orders` sah.** Tegaskan `201`, header `Location`, dan tiga field body
   (`id`, `status`, `total`). Pakai `given(...).willReturn(...)`.
4. **`POST /orders` tak sah.** Satu tes dengan body yang melanggar empat aturan sekaligus
   (`customerId` negatif, `sku` kosong, `jumlah` nol, `harga` negatif). Tegaskan `400`,
   `Content-Type` `application/problem+json`, empat error, dan field yang disebut. Tambah
   `verifyNoInteractions(service)`. Tes terpisah: `items` kosong, body JSON rusak.
5. **Media type.** Satu tes `415` untuk `text/plain`.
6. **`GET /orders/{id}`.** `200` (total dan tanggal sebagai nilai, `catatanInternal` dan
   `items` tidak ada), `404` dengan `title` dan `status`, `400` untuk id `abc`.
7. **`POST /orders/{id}/bayar`.** `200` dengan status `DIBAYAR`, `409` dari
   `StatusTidakValidException`, dan `404`.
8. **`500` tanpa bocor.** Service melempar `IllegalStateException("password db=rahasia123")`.
   Tegaskan `500`, `detail` pesan umum, dan body tidak memuat `rahasia123`.
9. **Gaya.** Tiap tes satu perilaku, Given/When/Then terpisah, tanpa `Thread.sleep` dan
   tanpa urutan tes. Minimal 10 tes. Aplikasi (selain tesmu) tidak boleh kamu ubah.
10. **Jalankan** `./mvnw test -Dtest='OrderControllerTest*'` (bintang supaya kelas
    `@Nested` ikut). Hijau, lalu catat waktu `Time elapsed` dan jumlah tes.
11. **Uji tesmu dengan mutasi.** Simpan salinan: `mkdir asli && cp src/main/java/lab/idp/toko/*.java asli/`.
    Terapkan **satu** mutasi, jalankan tes, catat tertangkap atau lolos, lalu kembalikan
    dengan `cp asli/*.java src/main/java/lab/idp/toko/`. Ulangi untuk tiap mutasi:
    ```
    sed -i.bak 's/BigDecimal total,/BigDecimal totalHarga,/' src/main/java/lab/idp/toko/OrderResponse.java
    sed -i.bak 's/HttpStatus.CONFLICT/HttpStatus.BAD_REQUEST/' src/main/java/lab/idp/toko/GlobalExceptionHandler.java
    sed -i.bak 's|ResponseEntity.created(URI.create("/orders/" + o.id()))|ResponseEntity.ok()|' src/main/java/lab/idp/toko/OrderController.java
    sed -i.bak 's/@NotEmpty @Valid/@Valid/' src/main/java/lab/idp/toko/BuatOrderRequest.java
    sed -i.bak 's/Instant dibuat) {/Instant dibuat, String catatanInternal) {/;s/o.dibuat())/o.dibuat(), o.catatanInternal())/' src/main/java/lab/idp/toko/OrderResponse.java
    ```
    Kalau ada yang **lolos**, tesmu belum menangkapnya. Tambahkan tes, ulangi. Bersihkan
    `*.bak` di akhir: `rm -f src/main/java/lab/idp/toko/*.bak`.
12. **`CATATAN.md`.** Isi tabel ini dengan kata sendiri (satu baris per level), lalu tiga
    baris di bawahnya:
    ```
    | Level | Yang nyata | Yang di-mock | Kapan dipakai |
    |---|---|---|---|
    | Unit service | ... | ... | ... |
    | Unit controller (slice web) | ... | ... | ... |
    | Unit repository (slice data) | ... | ... | ... |
    | Integration | ... | ... | ... |
    | Automation API | ... | ... | ... |
    ```
    Tiga baris tambahan: (a) `OrderControllerTest` berada di level mana, apa yang
    nyata dan apa yang di-mock, (b) hasil tiap mutasi (tertangkap atau lolos, dan tes mana
    yang menangkapnya), (c) satu kalimat tentang apa yang **tidak** dibuktikan tes
    controller walau semuanya hijau.
13. **Bersihkan.** Kode produksi harus kembali sama persis dengan aslinya, dan tidak ada
    `*.bak` di `src`. Folder `asli/` boleh tetap ada.

## Petunjuk khusus modul
- Langkah 4 macet: "Berapa pelanggaran di body-mu? Jalankan sekali dengan `andDo(print())`
  dan baca `errors`." (K2, K3.)
- Langkah 6 atau 7, status `500` yang tak terduga: "Apakah stub-mu cocok dengan id di
  path? Baca 'Resolved Exception'." (K4.)
- Langkah 8 macet: "Handler mana yang menangani `IllegalStateException`? Apa yang ia
  tulis ke `detail`?" (K3.)
- Langkah 11, mutasi lolos: "Assert mana yang akan gagal kalau bagian ini berubah? Kalau
  tidak ada, kasus apa yang belum kamu tulis?" (K3, K5.)
- Langkah 12 (c): "Siapa yang menghitung `total`? Apakah tesmu tahu rumusnya benar?" (K4.)
