# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/5-05` (dari Persiapan di `index.md`), package `lab.idp.toko`. `PG_TAG` dan
`REPO` harus terdefinisi di terminal ini (ketik ulang di terminal baru). Docker harus hidup.
Kelas dasar `IntegrationTestBase` dari K3 dipakai ulang. Berkas `K*Test` boleh dihapus
(`rm src/test/java/lab/idp/toko/K*Test.java`): tidak dinilai.

## Hasil akhir
Dua kelas tes yang mewarisi `IntegrationTestBase`, `CheckoutTest` dan `BayarTest`, dengan
minimal **enam** tes integrasi jalur penting, termasuk empat kegagalan outbound. Semuanya lewat
HTTP sungguhan ke aplikasi utuh dan PostgreSQL asli, dengan WireMock sebagai gateway. Suite cukup
tajam untuk **gagal** saat kode produksi atau konfigurasi diubah sedikit (mutasi manual). Plus
`CATATAN.md` berisi tabel lima level tes yang kamu isi dengan kata sendiri.

## Aturan aplikasi yang diuji
Baca `OrderService.java`, `PaymentClient.java`, dan `schema.sql`. Ringkasnya:
- `POST /orders/checkout` dengan `{"customerId":1,"items":[{"produk":"Kopi","jumlah":2,"harga":25000.00}]}`
  menyimpan order beserta item, membayar ke gateway, dan menjawab `201` dengan JSON
  (`id`, `orderNo`, `status`, `total`, `dibuat`, `paymentRef`, `items`). Pelanggan harus sudah ada.
- Gateway: `POST {payment.url}/payments`, header `Idempotency-Key` berisi `orderNo`, body
  `{"orderNo":..., "amount":...}`. Jawaban sukses: `{"status":"APPROVED","ref":"..."}`.
- 5xx dan timeout dicoba ulang sampai `payment.max-percobaan` (nilai profil tes ada di
  `application-test.properties`). 4xx dan respons rusak tidak dicoba ulang. Habis percobaan:
  `502`, dan checkout tidak meninggalkan baris di `orders` maupun `order_items`.
- `POST /orders/{id}/bayar` membayar order `BARU` yang sudah ada. Gagal: status tetap `BARU`.

## Langkah
1. **Bersihkan dan kerangka.** Hapus `K*Test`. Buat `CheckoutTest.java` dan `BayarTest.java`
   yang `extends IntegrationTestBase`. Data awal (pelanggan, order) kamu tanam dengan
   `JdbcTemplate` di tiap tes, bukan di tes lain.
2. **Sukses (CheckoutTest).** Stub gateway sukses, panggil checkout, tegaskan `201`, `status`
   `DIBAYAR`, `total` `60000.00` untuk dua item (2 kali 25000 plus 1 kali 10000). Baca database:
   satu baris `orders` dengan `payment_ref` terisi, dua baris `order_items`. Verifikasi request
   ke gateway: satu kali, header `Idempotency-Key` sama dengan `order_no` di database, dan body
   JSON berisi `orderNo` dan `amount`.
3. **500 terus.** Stub `500`. Tegaskan `502`, kedua tabel kosong, dan tepat dua panggilan.
4. **500 lalu sukses.** Pakai scenario WireMock. Tegaskan `201`, `payment_ref` dari stub kedua,
   dan dua panggilan.
5. **Lambat.** Stub sukses dengan `withFixedDelay` lebih besar dari timeout profil tes. Tegaskan
   `502`, tabel kosong, dan dua panggilan. Tanpa `Thread.sleep`.
6. **Respons rusak.** Stub `200` dengan body JSON tanpa field `ref`. Tegaskan `502`, tabel
   kosong, dan **satu** panggilan.
7. **Bayar gagal (BayarTest).** Tanam order `BARU`, stub `503`, panggil
   `POST /orders/{id}/bayar`. Tegaskan `502` dan status di database tetap `BARU`.
8. **[S] Dua tambahan:** bayar sukses (`DIBAYAR`), dan request tidak valid (daftar item kosong)
   dijawab `400` dengan gateway **tidak dipanggil** (`verify(0, ...)`).
9. **Isolasi.** Tanpa `@Transactional`, tanpa `@Commit`, tanpa `@DirtiesContext`, tanpa Mockito
   atau `@MockitoBean`, tanpa `Thread.sleep`, tanpa jam sistem, dan tanpa bergantung urutan tes.
   Pembersihan lewat kelas dasar (`TRUNCATE ... RESTART IDENTITY`, `WM.resetAll()`).
10. **Jalankan** `./mvnw test`. Hijau, dengan satu container dan satu konteks Spring untuk dua
    kelas (cek lewat log seperti K2). Catat waktu total (kurang lebih, bergantung mesinmu).
11. **Uji tesmu dengan mutasi.** Salin dulu `cp src/main/java/lab/idp/toko/OrderService.java OrderService.asli`,
    `cp src/main/java/lab/idp/toko/PaymentClient.java PaymentClient.asli`, dan
    `cp src/test/resources/application-test.properties properti.asli`. Terapkan **satu** mutasi,
    jalankan suite, catat tertangkap atau lolos, lalu kembalikan. Ulangi:
    ```
    sed -i.bak 's/@Transactional$/@Transactional(noRollbackFor = RuntimeException.class)/' src/main/java/lab/idp/toko/OrderService.java
    sed -i.bak 's/if (!e.bisaDiulang())/if (false)/' src/main/java/lab/idp/toko/PaymentClient.java
    sed -i.bak 's/ *\.header("Idempotency-Key", orderNo)//' src/main/java/lab/idp/toko/PaymentClient.java
    sed -i.bak 's/payment.max-percobaan=2/payment.max-percobaan=1/' src/test/resources/application-test.properties
    ```
    Kalau ada yang **lolos**, tambahkan tes yang menangkapnya, lalu ulang. Bersihkan di akhir:
    `cp OrderService.asli src/main/java/lab/idp/toko/OrderService.java`, lalu `PaymentClient.asli`
    dan `properti.asli` ke tempat asalnya, `rm -f *.asli`, dan `find src -name '*.bak' -delete`.
12. **`CATATAN.md`.** Tabel lima level dengan kata sendiri (kolom: level, yang nyata, yang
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
    Tiga baris tambahan: (a) kenapa suite ini tidak memakai `@Transactional` di tes, dengan
    satu contoh dari K4, (b) hasil tiap mutasi (tertangkap atau lolos, dan tes mana yang
    menangkapnya), (c) waktu suite dan satu kalimat: apa yang **tidak** dibuktikan suite ini
    (misalnya image, konfigurasi produksi, dan jaringan), dan di level mana itu dibuktikan.
13. **Bersihkan.** Kode produksi dan properti sama persis dengan aslinya, tidak ada `*.bak`,
    dan tidak ada container Testcontainers tersisa (lihat `review.md`).

## Petunjuk khusus modul
- Langkah 1, `payment.url` tidak terbaca atau konteks gagal naik: "Siapa yang mengisi
  `payment.url` di tes, dan kapan nilainya diketahui?" (K3.)
- Langkah 2, `total` gagal dibandingkan: "Apakah JSON memberi `60000.0` atau `60000.00`, dan
  siapa yang menentukan?" (K1, serialisasi.)
- Langkah 3, hitungan panggilan `1` bukan `2`: "Berapa `payment.max-percobaan` di profil tes,
  dan apakah profil `test` aktif?" (K6.)
- Langkah 3, tabel tidak kosong: "Baris itu dari tes ini atau sisa tes lain, dan siapa yang
  membersihkan sebelum tes ini?" (K4.)
- Langkah 4, hitungan `3`: "Apakah scenario kamu mulai dari state `STARTED`, dan apakah
  `resetAll` mengembalikan state?" (K3, K5.)
- Langkah 5, tes terlalu lama: "Berapa timeout, berapa delay, dan berapa percobaan?" (K5, K6.)
- Langkah 6, dua panggilan bukan satu: "Respons rusak termasuk yang diulang atau tidak, dan di
  `PaymentClient` baris mana itu diputuskan?" (K5.)
- Langkah 7, pelanggan tidak ditemukan atau FK gagal: "Siapa yang menanam pelanggan, dan sudah
  di-commit sebelum server membacanya?" (K4.)
- Langkah 11, mutasi lolos: "Baris data atau asersi mana yang akan berbeda hasilnya, dan
  apakah tesmu menegaskan database, bukan hanya status HTTP?" (K5.)
