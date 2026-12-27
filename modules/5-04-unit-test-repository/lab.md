# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/5-04` (dari Persiapan di `index.md`), package `lab.idp.toko`. `PG_TAG` dan
`REPO` harus terdefinisi di terminal ini (ketik ulang di terminal baru). Docker harus hidup.
Berkas `K*Test` boleh dibiarkan, kecuali `K1Test`: hapus (`rm -f src/test/java/lab/idp/toko/K1Test.java`)
karena ia sengaja merah dan memakai H2. Keduanya tidak dinilai.

## Hasil akhir
Satu suite `OrderRepositoryTest` untuk `OrderRepository` yang berjalan di PostgreSQL asli:
query benar (isi dan urutan), constraint ditegakkan dengan constraint yang tepat, paging dan
urutan benar, `@Version` bekerja, dan jumlah SQL satu query tertentu terkunci. Suite itu cukup
tajam untuk **gagal** saat query atau skema diubah sedikit (mutasi manual). Plus `CATATAN.md`
berisi tabel lima level tes yang kamu isi dengan kata sendiri.

## Aturan kelas yang diuji
Baca `OrderRepository.java`, `Order.java`, dan `schema.sql`. Ringkasnya: `cariBaruSebelum(batas)`
mengembalikan pesanan `BARU` yang `created_at`-nya **sebelum** batas (batas sendiri tidak ikut),
urut dari yang terlama. `cariDenganItemByEmail` mengembalikan pesanan satu pelanggan, terbaru
dulu, dengan `items` sudah terisi dalam satu query. `findByStatus(status, pageable)` adalah
query paging. `findByStatusOrderByCreatedAtDesc` adalah query turunan biasa. Skema punya
UNIQUE (`order_no`, `email`), CHECK (`total_amount >= 0`, `quantity > 0`, status), dan FK.
`orders.version` adalah kolom `@Version`.

## Langkah
1. **Kerangka.** Buat `src/test/java/lab/idp/toko/OrderRepositoryTest.java`. Pakai
   `@DataJpaTest`, `@AutoConfigureTestDatabase(replace = NONE)`, `@Testcontainers`, dan satu
   `@Container @ServiceConnection static PostgreSQLContainer` (image dari `PG_TAG`). Suntik
   `TestEntityManager`, `OrderRepository`, `CustomerRepository`, dan `JdbcTemplate`.
2. **Waktu dan data.** Satu konstanta `SEKARANG = Instant.parse(...)` dan `BATAS` (24 jam
   sebelumnya). Tanpa jam sistem. Buat helper kecil `order(no, pelanggan, status, dibuat)` dan
   `keDatabase()` yang memanggil `flush()` lalu `clear()`.
3. **Kelompokkan** dengan minimal empat `@Nested`: `CariBaruSebelum`, `CariDenganItem`,
   `Constraint`, `Paging`. Dua lagi disarankan: `Versi` dan `JumlahQuery`.
4. **`cariBaruSebelum`.** Satu tes dengan data jebakan: dua `BARU` lama (waktu berbeda),
   satu `BARU` segar, satu `DIBAYAR` lama, dan satu `BARU` **tepat di batas**. Tegaskan
   hasilnya persis (`containsExactly`) dan urutannya terlama dulu.
5. **`cariDenganItemByEmail`.** Dua pelanggan, pesanan dengan item. Tegaskan hanya milik
   pelanggan itu, terbaru dulu, dan `items` terisi tanpa query tambahan
   (`getPersistenceUnitUtil().isLoaded(o, "items")`). Baca dari database, bukan dari L1.
6. **Constraint.** Empat tes, masing-masing menegaskan `DataIntegrityViolationException`
   **dan nama constraint**: `order_no` kembar, `total_amount` negatif, hapus pelanggan yang
   punya pesanan (FK), `quantity` nol. Nama constraint bawaan PostgreSQL berpola
   `<tabel>_<kolom>_key`, `_check`, atau `_fkey`.
7. **Paging.** 25 pesanan `DIBAYAR` (dan satu `BARU` pengecoh). Minta halaman ke-2 (indeks 1)
   ukuran 10, urut `createdAt` turun. Tegaskan total elemen, total halaman, dan isi halaman
   persis (sepuluh nomor pesanan).
8. **`@Version`.** Muat pesanan, naikkan `version` lewat `JdbcTemplate`, ubah entity di
   memori, `saveAndFlush`: harus `ObjectOptimisticLockingFailureException`.
9. **Jumlah SQL.** Dua tes dengan lima pesanan dan dua item per pesanan: `cariDenganItemByEmail`
   menghasilkan **1** statement, dan `findByStatusOrderByCreatedAtDesc` lalu membaca
   `getItems().size()` menghasilkan **1 + 5**. Ukur lewat statistik Hibernate (K5).
10. **Isolasi.** Tanpa `@Commit`, tanpa `deleteAll`, tanpa `Thread.sleep`, tanpa jam sistem, tanpa
    Mockito, dan tanpa bergantung urutan tes. Tiap tes menanam datanya sendiri.
11. **Jalankan** `./mvnw test -Dtest='OrderRepositoryTest*'`. Hijau, dan minimal 10 kasus.
    Catat waktu total dari ringkasan (kurang lebih, bergantung mesinmu).
12. **Uji tesmu dengan mutasi.** Salin dulu `cp src/main/java/lab/idp/toko/OrderRepository.java OrderRepository.asli`
    dan `cp src/test/resources/schema.sql schema.asli`. Terapkan **satu** mutasi, jalankan suite,
    catat tertangkap atau lolos, lalu kembalikan. Ulangi:
    ```
    sed -i.bak 's/o.createdAt < :batas/o.createdAt > :batas/' src/main/java/lab/idp/toko/OrderRepository.java
    sed -i.bak 's/join fetch o.items/join o.items/' src/main/java/lab/idp/toko/OrderRepository.java
    sed -i.bak 's/ order by o.createdAt asc")/")/' src/main/java/lab/idp/toko/OrderRepository.java
    sed -i.bak 's/ CHECK (total_amount >= 0)//' src/test/resources/schema.sql
    ```
    Kalau ada yang **lolos**, tambahkan tes yang menangkapnya, lalu ulang. Bersihkan di akhir:
    `cp OrderRepository.asli src/main/java/lab/idp/toko/OrderRepository.java`,
    `cp schema.asli src/test/resources/schema.sql`, `rm -f OrderRepository.asli schema.asli`, dan
    `find src -name '*.bak' -delete`.
13. **`CATATAN.md`.** Tabel lima level dengan kata sendiri (kolom: level, yang nyata, yang
    di-mock, kapan dipakai):
    ```
    | Level | Yang nyata | Yang di-mock | Kapan dipakai |
    |---|---|---|---|
    | Unit service | ... | ... | ... |
    | Unit controller (slice web) | ... | ... | ... |
    | Unit repository (slice data) | ... | ... | ... |
    | Integration | ... | ... | ... |
    | Automation API | ... | ... | ... |
    ```
    Tiga baris tambahan: (a) kenapa suite ini tidak memakai H2, dengan satu contoh dari K1,
    (b) hasil tiap mutasi (tertangkap atau lolos, dan tes mana yang menangkapnya), (c) waktu
    suite dan satu kalimat: apa yang **tidak** dibuktikan suite ini (misalnya transaksi lintas
    layer), dan di level mana itu dibuktikan.
14. **Bersihkan.** Kode produksi sama persis dengan aslinya, tidak ada `*.bak`, dan tidak ada
    container Testcontainers tersisa (lihat `review.md`).

## Petunjuk khusus modul
- Langkah 1, "Unable to find a @SpringBootConfiguration": "Di package mana kelas tesmu, dan
  di mana `TokoApplication`?" (K3.)
- Langkah 1, tes memakai H2 (log menyebut `H2`): "Dari mana tes mendapat alamat database, dan
  apa yang membuat slice tidak mengganti `DataSource`?" (K3.)
- Langkah 4 hijau padahal kamu membalik `<`: "Baris mana di datamu yang akan masuk kalau
  tandanya terbalik?" (K4.)
- Langkah 5 `items` ternyata terisi di tesmu padahal `join fetch` dihapus: "Siapa yang masih
  memegang pesanan itu di memori?" (K3, `clear`.)
- Langkah 6 FK: pesan `TransientPropertyValueException` atau `delete` tidak memicu SQL:
  "Siapa yang menolak lebih dulu, Hibernate atau PostgreSQL? Apa yang kamu bersihkan sebelum
  `delete`?" (K4.)
- Langkah 7 urutan acak: "Kalau dua baris punya `createdAt` sama, siapa yang menentukan
  urutannya?" (K4.)
- Langkah 9 angkanya lebih besar dari yang diduga: "Apakah INSERT data awalmu ikut
  terhitung? Di mana kamu memanggil `stat.clear()`?" (K5.)
- Langkah 12, mutasi lolos: "Baris data mana yang akan berbeda hasilnya, dan assert apa yang
  membuatnya terlihat?" (K4.)
