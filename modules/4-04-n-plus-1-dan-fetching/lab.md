# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/4-04` (dari Persiapan di `index.md`), database `idpspring`. `Ukur.java` dari K1
harus ada. Fungsi `jalan`, `pm`, `reseed`, `besar` harus terdefinisi.

## Hasil akhir
`OrderService` menghasilkan keluaran yang **sama persis** dengan kode awal, tetapi dengan
query yang sedikit dan tetap. Plus `FETCH.md` berisi tabel (skenario, jumlah query sebelum
dan sesudah, pilihan, alasan). Data kembali ke seed kecil.

## Langkah
1. **Pasang kode awal.** Ini menimpa `OrderRepository`; `OrderService` dan `LabRunner` baru.
  ```
  cp $REPO/modules/4-04-n-plus-1-dan-fetching/aset/lab/Order*.java src/main/java/lab/idp/toko/
  cp $REPO/modules/4-04-n-plus-1-dan-fetching/aset/lab/LabRunner.java src/main/java/lab/idp/toko/latihan/
  reseed
  ```
2. **Baca `OrderService`, lalu tebak** jumlah SQL tiap skenario (S1 sampai S4). Tulis di `FETCH.md`.
3. **Ukur awal** dan simpan.
  ```
  ./mvnw -q -DskipTests compile
  jalan --latihan=lab | grep '^>>' | tee sebelum.txt
  ```
4. **Perbaiki** `OrderRepository` dan `OrderService`. Jangan ubah signature method, record,
   entity, atau `LabRunner`. Mengubah `application.properties` boleh (mis. untuk batch fetch). Target pada data kecil:
   | Skenario | SQL | entity |
   |---|---|---|
   | S1 daftar | 1 | 225 |
   | S2 berstatus | 1 | 72 |
   | S3 halaman kedua | paling banyak 4 | 45 |
   | S4 ringkasan | 1 | 0 |
   Bagian sesudah entity (`baris=`, `item=`, `total=`, `pertama=`) harus sama dengan `sebelum.txt`.
5. **Halaman di data besar.** `besar`, lalu `jalan --latihan=lab --hanya=S3`. Tidak boleh ada
   `HHH90003004`, dan `entity=` tetap 45. Sesudah itu `reseed`.
6. **Ukur ulang** ke `sesudah.txt` (perintah langkah 3 dengan nama berkas itu).
7. **`FETCH.md`:** satu baris per skenario: query sebelum, query sesudah, pilihan (`join
   fetch`, `@EntityGraph`, batch, dua langkah, atau proyeksi), dan **alasan** satu kalimat,
   termasuk kenapa pilihan lain tidak kamu ambil. Tambahkan 2 sampai 4 baris: kapan
   pilihanmu di S3 akan **tidak** cukup.

## Petunjuk khusus modul
- S1 sudah 1 query tetapi `item=` berubah atau `baris=` berkurang: "Join apa yang kamu pakai?
  Bagaimana dengan order tanpa item?"
- S3 tidak turun: "Method mana yang dipanggil service sekarang? Apa yang diminta `countQuery`?"
- S3 memunculkan `HHH90003004`: "Urutan halamanmu memakai kolom milik siapa?"
- S4 `entity=` bukan 0: "Apa yang kamu ambil: objek `Order` atau kolomnya?"
- Error saat start soal `Ringkas`: "Nama kelas apa yang diminta `select new`? `Ringkas` ada di
  dalam `OrderService`."
