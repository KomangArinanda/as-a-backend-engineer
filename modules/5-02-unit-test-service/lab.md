# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/5-02` (dari Persiapan di `index.md`), package `lab.idp.toko`. `REPO`
dari Persiapan harus terdefinisi (ketik ulang di terminal baru). Kamu sudah mencoba
K1 sampai K5 di package `lab.idp.latihan`. Berkas `K*Test` boleh dibiarkan, tetapi
hapus method `stubTakTerpakai_dilaporkanStrictStubs` di `K2Test` supaya `./mvnw test`
penuh tidak merah. Keduanya tidak dinilai.

## Hasil akhir
Satu suite `OrderServiceTest` untuk `OrderService` yang lengkap: pesanan dibuat dengan
benar, semua jalur gagal (stok, pembayaran) dan semua transisi status diuji, dan suite itu
cukup tajam untuk **gagal** ketika `OrderService` diubah sedikit (mutasi manual). Plus
`CATATAN.md` (di root folder kerja) berisi tabel lima level tes yang kamu isi dengan kata sendiri.

## Aturan kelas yang diuji
Baca dulu `OrderService.java`, `OrderRepository.java`, dan `PaymentClient.java`. Ringkasnya:
`buat` menghitung total (`HitungOrder`), menolak stok kurang dengan `StokTidakCukupException`
(tanpa mengurangi stok apa pun), mengurangi stok, dan menyimpan pesanan `BARU` dengan waktu
dari `Clock`. `bayar` hanya dari `BARU`: payment sukses jadi `DIBAYAR` dengan referensi;
`PembayaranGagalException` jadi `GAGAL_BAYAR` dan stok dikembalikan; error lain dilempar
ulang tanpa ubah apa pun. `kirim` hanya dari `DIBAYAR`. `batal` dari `BARU` atau `DIBAYAR`
(yang kedua memanggil `refund`), stok dikembalikan. `batalkanKedaluwarsa` membatalkan pesanan
`BARU` yang dibuat lebih dari `BATAS_BAYAR` lalu, dan mengembalikan jumlahnya.

## Langkah
1. **Kerangka.** Buat `src/test/java/lab/idp/toko/OrderServiceTest.java`. Tanpa Spring.
   Pakai `@ExtendWith(MockitoExtension.class)`, `@Mock` untuk `OrderRepository` dan
   `PaymentClient`, dan di `@BeforeEach` buat `OrderService` dengan `new`: `HitungOrder` yang
   **asli** dan `Clock.fixed(...)`. Tanpa `@InjectMocks`. Waktu tetap satu konstanta.
2. **Kelompokkan** dengan minimal empat `@Nested`: `Buat`, `Bayar`, `KirimDanBatal`,
   `Kedaluwarsa`.
3. **Aturan assert.** Hasil dengan AssertJ saja (`assertThat`, `assertThatThrownBy`). Uang dengan
   `isEqualByComparingTo`. Mockito hanya untuk stubbing dan `verify`. Jangan me-mock
   `HitungOrder`, `Clock`, `Item`, atau `Pesanan`.
4. **`buat`.** Sukses (tangkap `Pesanan` yang disimpan dengan `ArgumentCaptor`: status, total
   berdiskon, pelanggan, `dibuatPada`), stok dikurangi per item, stok pas diterima, stok
   kurang satu ditolak **tanpa** `ubahStok` dan `simpan`, item kedua yang kurang membuat item
   pertama tidak dikurangi, dan order kosong ditolak tanpa menyentuh repository dan payment.
5. **`bayar`.** Sukses (status, referensi), ditolak (status `GAGAL_BAYAR`, referensi kosong,
   stok tiap item dikembalikan), error tak dikenal (dilempar, status tetap `BARU`, tanpa
   kompensasi, tanpa `simpan`), dibayar dua kali ditolak tanpa menyentuh payment, dan id tidak ada.
6. **`kirim` dan `batal`.** Kirim dari `DIBAYAR`, dan kirim dari `BARU` ditolak. Batal dari `BARU`
   (tanpa refund), dari `DIBAYAR` (refund dengan referensi benar), dan dari `DIKIRIM` ditolak
   tanpa efek samping. Pesan exception ikut ditegaskan.
7. **`batalkanKedaluwarsa`.** Tegaskan `batas` yang diminta ke repository tepat "sekarang
   dikurangi 24 jam" (argumen eksplisit, bukan `any()`), dan dua pesanan yang dikembalikan
   dibatalkan, disimpan, dan stoknya kembali. Hasil jumlahnya benar.
8. **Gaya.** Nama tes menyebut perilaku. Given/When/Then terpisah. Satu perilaku per tes. Tanpa
   `Thread.sleep`, tanpa `now()`, tanpa bergantung urutan. Pakai `any()` hanya kalau argumennya
   memang tidak penting.
9. **Jalankan** `./mvnw test -Dtest='OrderServiceTest*'`. Hijau, dan minimal 18 kasus.
10. **Uji tesmu dengan mutasi.** Simpan salinan: `cp src/main/java/lab/idp/toko/OrderService.java OrderService.asli`.
    Terapkan **satu** mutasi, jalankan suite, catat tertangkap atau lolos, lalu kembalikan
    (`cp OrderService.asli src/main/java/lab/idp/toko/OrderService.java`). Ulangi:
    ```
    sed -i.bak 's/repo.stok(item.kode()) < item.jumlah()/repo.stok(item.kode()) <= item.jumlah()/' src/main/java/lab/idp/toko/OrderService.java
    sed -i.bak 's/repo.ubahStok(item.kode(), item.jumlah());/repo.ubahStok(item.kode(), -item.jumlah());/' src/main/java/lab/idp/toko/OrderService.java
    sed -i.bak 's/catch (PembayaranGagalException e)/catch (RuntimeException e)/' src/main/java/lab/idp/toko/OrderService.java
    sed -i.bak 's/payment.refund(pesanan.getReferensiBayar());//' src/main/java/lab/idp/toko/OrderService.java
    ```
    Kalau ada yang **lolos**, tambahkan tes yang menangkapnya, lalu ulang. Bersihkan
    `rm -f src/main/java/lab/idp/toko/*.bak` di akhir.
11. **`CATATAN.md`.** Tabel lima level dengan kata sendiri (kolom: level, yang nyata, yang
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
    Tiga baris tambahan: (a) kenapa `HitungOrder` tidak di-mock, (b) hasil tiap mutasi (tertangkap
    atau lolos, dan tes mana yang menangkapnya), (c) satu kalimat: apa yang **tidak** dibuktikan
    suite ini tentang `batalkanKedaluwarsa`, dan di level mana itu dibuktikan.
12. **Bersihkan.** Tidak ada `*.bak` di `src`, dan `OrderService.java` sama persis dengan aslinya
    (`diff` terhadap `OrderService.asli`).

## Petunjuk khusus modul
- Langkah 1 macet (NPE aneh): "Siapa yang mengisi `HitungOrder` kalau kamu pakai `@InjectMocks`?" (K2.)
- Langkah 5 macet: "Setelah `PembayaranGagalException`, apa yang harus berubah di repository?" (K3.)
- Langkah 7 macet: "Angka berapa yang harus diterima repository, dan dari mana kamu tahu?" (K5.)
- `UnnecessaryStubbingException`: "Stub mana yang tidak dipakai tes ini? Kenapa?" (K2.)
- Langkah 10, mutasi lolos: "Tes mana yang seharusnya melihat bedanya, dan assert apa yang
  membuatnya melihat?" (K3.)
- Langkah 11 (c): "Siapa yang menjalankan SQL-nya di tesmu?" (K5.)
