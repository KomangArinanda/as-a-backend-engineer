# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/4-03` (dari Persiapan di `index.md`), package `lab.idp.toko`, database
`idpspring`. Tiga entity (`Customer`, `Order`, `OrderItem`) dan repository-nya sudah ada
dari K1 sampai K5. `Sql.java` dari K2 harus ada. `jalan`, `pm`, dan `reseed` dari
Persiapan harus terdefinisi (ketik ulang di terminal baru). Jalankan `reseed` dulu,
supaya data sama dengan seed. Salinan `4-03-l2` dari K6 tidak dipakai di sini.

## Hasil akhir
Sebuah `LabRunner` (`--latihan=lab`) yang memperagakan enam skenario dan mencetak jumlah
SQL tiap skenario, plus `HIBERNATE.md` berisi tabel kecil (skenario, SQL yang muncul,
kenapa) dan peta pemetaan. Data di database kembali ke seed, dan tidak ada proses `java`
milikmu yang tersisa.

## Langkah
1. **Peta (`HIBERNATE.md`, bagian "Peta").** Baca ketiga entity. Tulis tabel: entity,
   tabel, relasi (jenis dan targetnya), sisi pemilik, dan jenis fetch. Satu baris per relasi.
2. **Tambahan pemetaan.** Di `Order`: method `bayar()` yang mengubah `status` menjadi `PAID`,
   dan `hitungUlangTotal()` yang mengisi `totalAmount` dari jumlah `quantity * unitPrice`
   semua item. Di `OrderRepository`: query turunan `findByCustomerEmail(String email)`
   (tanpa menulis SQL). Tidak boleh ada setter baru di `Order`.
3. **Runner (`LabRunner`, `--latihan=lab`).** Kelas `@Component` dengan
   `@ConditionalOnProperty` seperti K2. Enam skenario, nama dikunci. Tiap skenario
   S1 sampai S5 jalan di transaksinya sendiri, memanggil `em.flush()` di akhir (supaya
   `UPDATE` dan `INSERT` tampak), lalu `setRollbackOnly()` (data tidak berubah). Tiap skenario
   mencetak satu baris `>> <nama> | SQL=<n>` (n = selisih `Sql.hitung()`):
   | Nama | Isi |
   |---|---|
   | `S1 find dua kali` | `find` order 1 dua kali, cetak `a == b` |
   | `S2 bayar tanpa save` | `find` order 1, panggil `bayar()`, tanpa `save` |
   | `S3 tambah item dan hitung ulang total` | order 1: `addItem` satu `OrderItem("Es Jeruk", 3, 8000)`, lalu `hitungUlangTotal()`, cetak `total baru: ...` |
   | `S4 nama customer lima order pertama` | satu query order dengan id 5 pertama (`o.id <= 5`, urut id), baca nama customer tiap order |
   | `S5 query turunan lewat relasi` | `findByCustomerEmail("pelanggan1@mail.test")`, cetak jumlah order |
   | `S6 entity lepas` | `find` order 1 di satu transaksi, baca `getItems().size()` sesudah transaksi, tangkap exception dan cetak `>> S6 <nama kelas exception>` |
4. **Prediksi dulu.** Sebelum menjalankan, tulis di `HIBERNATE.md` angka SQL tebakanmu
   untuk S1 sampai S5, dan SQL apa saja (`select`/`insert`/`update`) yang kamu kira muncul.
5. **Jalankan** `./mvnw -q -DskipTests compile` lalu `jalan --latihan=lab`. Bandingkan dengan
   tebakanmu.
6. **Tabel (`HIBERNATE.md`, bagian "Hasil").** Enam baris: skenario, SQL yang muncul (jenis
   dan urutannya), dan **kenapa** (satu kalimat, sebut konsep: L1, dirty checking,
   flush, proxy, cascade, pemilik relasi). Tandai tebakan yang meleset.
7. **Refleksi (`HIBERNATE.md`, 3 sampai 5 baris, kata sendiri):** kenapa S2 tidak butuh
   `save`; kenapa S3 membuat `select` untuk item padahal kamu hanya menambah; dan
   S4 itu masalah apa, dengan nama polanya.
8. **Bersihkan.** `reseed`, lalu pastikan tidak ada proses `java` milikmu (lihat `review.md`).

## Petunjuk khusus modul
- Langkah 3 macet: "Kalau `em.flush()` tidak dipanggil, apa yang terjadi pada `UPDATE`
  sebelum `setRollbackOnly`? Di mana kamu menaruh hitungan SQL: sebelum atau sesudah
  flush?"
- S3 menghasilkan `select` item padahal kamu hanya menambah: "Apa yang dibaca
  `hitungUlangTotal()`? Koleksinya sudah terisi atau masih proxy?"
- S4 angkanya bukan 1: "Berapa customer berbeda di lima order itu? Siapa yang menjalankan
  `select` tambahan, dan kapan?"
- S5 mengembalikan 5 tetapi tidak ada select customer: "Customer di tiap order itu apa
  isinya? Apakah relasi LAZY dimuat oleh query yang hanya memfilter?"
- Langkah 1 macet: "Cari kolom FK di tabel. Di entity, sisi mana yang punya
  `@JoinColumn`? Sisi lain pakai `mappedBy`."
