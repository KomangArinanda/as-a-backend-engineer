# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa itu persistence context, kapan ia lahir dan mati, dan kenapa
   dua `find` untuk id yang sama bisa menghasilkan satu atau dua `SELECT`?
2. Bagaimana sebuah `UPDATE` bisa terjadi tanpa kamu memanggil `save`, dan di tiga saat
   mana flush terjadi? Kapan perubahan pada entity **tidak** ditulis, dan kenapa tanpa error?
3. Apa beda LAZY dan EAGER, apa itu proxy, dan kenapa mengganti semua relasi ke EAGER
   bukan perbaikan `LazyInitializationException`?
4. Siapa pemilik relasi dua arah, dan kenapa `@Data` pada entity berbahaya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Aplikasi keanggotaan (Spring Data JPA) punya tiga keluhan. (a) Fitur 'tambah catatan'
  sukses, tetapi catatan baru tidak muncul di halaman anggota; kodenya
  `member.getNotes().add(new Note(teks))` di dalam `@Transactional`, relasinya cascade dan kolom
  `member_id` boleh kosong. (b) Di server uji yang log-nya `DEBUG`, satu job gagal dengan
  `LazyInitializationException` pada baris `log.debug("proses {}", member)`; di produksi tidak.
  `Member` ber-`@Data`. (c) 'Simpan profil' memanggil `em.merge` pada objek yang disimpan di sesi
  sejak 10 menit lalu sesudah mengganti alamatnya; nomor telepon yang diubah admin di sela itu
  kembali ke nomor lama." Untuk tiap keluhan: penyebab, bukti dari log atau database, perbaikan,
  dan apa yang kamu ubah di tim.
- **Kriteria tuntas:** (a) Hanya sisi `mappedBy` yang diisi, sisi pemilik kosong, jadi `member_id`
  `NULL` tanpa error. Bukti: parameter `insert` atau baris di tabel. Perbaikan: `addNote` mengisi dua
  sisi; `optional = false` dan `NOT NULL` sebagai pagar. (b) `toString` buatan `@Data` menyentuh
  koleksi LAZY pada objek detached, dan baru dipanggil saat `DEBUG` aktif. Perbaikan: buang `@Data`,
  relasi tidak ikut `toString`, catat id saja. (c) `merge` menyalin **seluruh** isi objek lama,
  termasuk telepon basi. Bukti: `update` memuat semua kolom dengan nilai lama. Perbaikan: muat entity
  managed di transaksi dan set hanya field yang diubah (bonus: `@Version`). (4) Pencegahan tim: tes
  yang membaca database sesudah transaksi, review untuk `@Data` dan entity yang disimpan di luar
  transaksi. TODO(mentor): bobot tiap poin dan batas "cukup".
