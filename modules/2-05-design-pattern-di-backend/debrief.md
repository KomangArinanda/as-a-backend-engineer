# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa masalah yang diselesaikan Strategy, dan kapan
   `if/else` dua cabang masih lebih baik?
2. Kenapa Builder menaruh validasi di `build()` dan bukan di tiap pemanggil?
3. Apa kaitan Decorator dengan proxy yang kamu lihat di `2-02`, dan apa yang
   terjadi pada `@Transactional` kalau method dipanggil dari class yang sama?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Sebuah `@Service` menyimpan `private String alamatKirim;` yang diisi
  di awal `checkout` dan dibaca di akhir. Method `hitungBiaya` memilih tarif dengan `if/else`
  yang ditutup `else return BigDecimal.ZERO`. Di produksi, kadang paket terkirim ke alamat
  orang lain, dan transaksi dari channel baru berbiaya nol. Tim juga ingin mencatat tiap
  perhitungan biaya tanpa mengubah rumus. Jelaskan penyebab, perbaikan, dan pola untuk log.
- **Kriteria tuntas:** Dua penyebab terpisah. (1) Bean Spring adalah singleton,
  jadi `alamatKirim` dipakai bersama semua request dan ditimpa request lain.
  Perbaikan: pindahkan ke parameter atau variabel lokal. Di staging tidak
  terlihat karena tidak ada request bersamaan. (2) Cabang `else` menelan kode
  channel yang tidak dikenal sebagai gratis. Perbaikan: Strategy dengan Factory
  yang menolak kode asing. Log: Decorator (satu `PakaiLog` yang membungkus
  strategi), bukan menyalin log ke tiap implementasi. Bonus: menyebut bahwa
  mekanisme yang sama dipakai Spring lewat proxy untuk `@Transactional`.
