# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/5-01` (dari Persiapan di `index.md`), package `lab.idp.toko`. `REPO`
dari Persiapan harus terdefinisi (ketik ulang di terminal baru). Kamu sudah mencoba
K1 sampai K6 di package `lab.idp.latihan`. Pom
boleh yang memuat JaCoCo (dari K6) dan berkas `K*Test` boleh kamu biarkan. Keduanya tidak dinilai.

## Hasil akhir
Satu suite `HitungOrderTest` yang menguji `HitungOrder` dengan lengkap: aturan subtotal,
diskon bertingkat tepat di batasnya, pembulatan uang, dan input yang ditolak. Suite itu
cukup tajam untuk **gagal** ketika kode produksi diubah sedikit (mutasi manual). Plus
`CATATAN.md` (di root folder kerja) berisi tabel lima level tes yang kamu isi dengan kata sendiri.

## Aturan kelas yang diuji
`HitungOrder` ada di `src/main/java/lab/idp/toko/HitungOrder.java`. Baca dulu seluruhnya.
Ringkasnya: `subtotal(items)` menjumlahkan harga kali jumlah dan melempar
`IllegalArgumentException("order kosong")` kalau daftar kosong atau null.
`persenDiskon(subtotal)` memberi 0, 5, atau 10 (batas 500.000 dan 1.000.000, batas termasuk).
`diskon(subtotal)` membulatkan HALF_UP ke dua desimal. `total(items)` = subtotal dikurangi
diskon. `Item` menolak harga negatif dan jumlah nol atau negatif.

## Langkah
1. **Kerangka.** Buat `src/test/java/lab/idp/toko/HitungOrderTest.java`. Satu kelas, tanpa
   Spring, tanpa `@SpringBootTest`. Gunakan `@BeforeEach` untuk membuat `HitungOrder`.
2. **Kelompokkan** dengan minimal dua `@Nested` (mis. `Subtotal`, `Diskon`, `Total`).
3. **Assert hanya dengan AssertJ.** Tidak boleh `assertEquals`, `assertTrue`, dan sejenisnya.
   Uang dibandingkan dengan `isEqualByComparingTo`. Exception dengan `assertThatThrownBy`
   (tipe dan pesan).
4. **Subtotal.** Satu item, beberapa item, dan order kosong. Pilih angka dengan desimal
   supaya salah hitung kelihatan.
5. **Diskon bertingkat, satu `@ParameterizedTest`** dengan minimal enam baris yang mengenai
   semua batas: nol, satu sen di bawah 500.000, tepat 500.000, satu sen di bawah
   1.000.000, tepat 1.000.000, dan satu nilai besar. Beri nama kasus lewat `name = ...`.
6. **Pembulatan.** Satu tes yang membuktikan HALF_UP pada angka yang hasilnya tepat di
   tengah (cari subtotal yang diskonnya berakhir di `...005`).
7. **Total.** Satu tes per tingkat diskon yang menegaskan angka akhir, bukan hanya
   "tidak null".
8. **Input ditolak.** Item dengan harga negatif, jumlah nol, dan order kosong. Pesan
   exception ikut ditegaskan.
9. **Gaya.** Tiap tes: nama perilaku (bukan `test1`), bagian Given/When/Then terpisah,
   satu perilaku per tes. Tanpa `Thread.sleep`, tanpa `LocalDate.now()`, dan tanpa
   bergantung pada urutan tes. Tulis builder kecil kalau pembuatan `Item` berulang.
10. **Jalankan** dengan `./mvnw test -Dtest='HitungOrderTest*'` (tanda bintang memastikan kelas
    `@Nested` ikut). Pastikan hijau dan jumlah kasusnya (baris parameter dihitung satu per satu) minimal 12.
    Lalu jalankan: hanya satu kelas dalam, dan hanya satu
    method di dalam kelas dalam (ingat K2).
11. **Uji tesmu sendiri dengan mutasi.** Simpan salinan kode produksi di luar `src`:
    ```
    cp src/main/java/lab/idp/toko/HitungOrder.java HitungOrder.asli
    ```
    Terapkan **satu** mutasi, jalankan tesnya, catat apakah ia gagal, lalu kembalikan
    dengan `cp HitungOrder.asli src/main/java/lab/idp/toko/HitungOrder.java`. Ulangi
    untuk tiap mutasi:
    ```
    sed -i.bak 's/compareTo(BATAS_5_PERSEN) >= 0/compareTo(BATAS_5_PERSEN) > 0/' src/main/java/lab/idp/toko/HitungOrder.java
    sed -i.bak 's/divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)/divide(BigDecimal.valueOf(100), 2, RoundingMode.DOWN)/' src/main/java/lab/idp/toko/HitungOrder.java
    sed -i.bak 's/jumlah <= 0/jumlah < 0/' src/main/java/lab/idp/toko/HitungOrder.java
    ```
    Kalau salah satu mutasi **lolos** (tesmu hijau), kamu belum punya tes yang menangkapnya.
    Tambahkan, lalu ulang. Bersihkan `*.bak` di akhir: `rm -f src/main/java/lab/idp/toko/*.bak`.
12. **`CATATAN.md`.** Isi tabel ini dengan kata sendiri (satu baris per level, kolom
    "level, yang nyata, yang di-mock, kapan dipakai"), lalu tiga baris di bawahnya:
    ```
    | Level | Yang nyata | Yang di-mock | Kapan dipakai |
    |---|---|---|---|
    | Unit service | ... | ... | ... |
    | Unit controller (slice web) | ... | ... | ... |
    | Unit repository (slice data) | ... | ... | ... |
    | Integration | ... | ... | ... |
    | Automation API | ... | ... | ... |
    ```
    Tiga baris tambahan: (a) `HitungOrder` diuji di level mana dan kenapa tidak ada yang
    di-mock, (b) hasil tiap mutasi (tertangkap atau lolos, dan tes mana yang menangkapnya),
    (c) satu kalimat tentang apa yang **tidak** dibuktikan oleh coverage 100%.
13. **Bersihkan.** Tidak boleh ada `*.bak` di `src`, dan kode produksi harus kembali sama
    persis dengan aslinya (`diff` terhadap `HitungOrder.asli`). Berkas `HitungOrder.asli`
    sendiri boleh tetap ada di folder kerja.

## Petunjuk khusus modul
- Langkah 5 macet: "Apa yang kamu harapkan terjadi di tepat 500.000? Apa yang berubah
  kalau `>=` jadi `>`? Baris data mana yang menangkap itu?" (K5.)
- Langkah 6 macet: "5% dari berapa yang hasilnya berakhir di `...005`? Cari
  subtotal dengan dua desimal." (K5.)
- Langkah 10 macet: "Kenapa `Tests run: 0`?" (K2: method di dalam kelas `@Nested`.)
- Langkah 11, mutasi lolos: "Baris data mana yang membedakan `>=` dari `>`?" (K5.)
- Langkah 12 (c): "Apa yang dilakukan `K6Test`?" (K6.)
