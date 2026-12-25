# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa itu N+1, bagaimana kamu **membuktikannya**, dan kenapa tidak
   kelihatan di data kecil?
2. Kapan kamu memilih `join fetch`, `@EntityGraph`, batch, dua langkah, atau proyeksi?
   Sebut satu harga dari tiap pilihan.
3. Kenapa `LIMIT` dan join koleksi tidak akur, apa yang dilakukan Hibernate di versi
   referensi, dan kapan ia tetap memotong di memori?
4. Kenapa open-in-view membuat masalah ini sulit ditemukan?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan tiket punya `Ticket` (ManyToOne `assignee`, OneToMany `comments`).
  Halaman 'tiket terbaru dikomentari' menampilkan 20 tiket beserta nama petugas dan jumlah
  komentar, diurutkan menurut komentar terakhir. Di staging cepat, di produksi (500 ribu
  komentar) lambat dan kadang kehabisan memori. Ekspor CSV bulanan memakai entity yang sama
  dan juga lambat. Rekan mengusulkan EAGER dan cache." Jelaskan bukti yang kamu kumpulkan,
  rancangan query untuk halaman dan untuk ekspor, penilaian atas usulan rekan, dan apa yang
  kamu pasang supaya tidak terulang.
- **Kriteria tuntas:** (1) Bukti: log SQL dan statistics (`SQL=`, `entity=`), cari
  `HHH90003004`, `EXPLAIN (ANALYZE, BUFFERS)` untuk query yang berat. (2) Halaman: urutan
  bergantung pada koleksi, jadi dua langkah (id dengan `group by` dan `max(createdAt)`,
  lalu muat yang 20) atau proyeksi yang menghitung `count` di database; index pada
  `comments(ticket_id, created_at)`. (3) Ekspor: proyeksi, baca saja, tanpa entity, dan
  diambil bertahap (keyset). (4) EAGER memindahkan N+1 ke semua pemakai dan tidak
  menyelesaikan urutan; cache tidak memperbaiki query yang salah dan bisa basi.
  (5) Pencegahan: tes jumlah statement, data uji sebesar produksi,
  `fail_on_pagination_over_collection_fetch`, open-in-view mati.
  TODO(mentor): bobot tiap poin dan batas "cukup".
