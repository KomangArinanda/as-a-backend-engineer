# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa yang dikerjakan container Spring untuk kamu (tiga hal),
   dan kenapa constructor injection lebih baik daripada field injection?
2. Apa itu bean singleton, apa akibatnya untuk field di `@Service`, dan kenapa
   `synchronized` atau scope prototype bukan perbaikan?
3. Bagaimana kamu membuktikan keputusan auto-configuration Boot (kenapa bean ini ada
   atau tidak ada), dan apa arti `@ConditionalOnMissingBean` untuk bean bawaan?
4. Ada tiga pesan `APPLICATION FAILED TO START` yang kamu kenal sekarang. Sebut penyebab
   dan perbaikan benar tiap pesan, dan satu "perbaikan" yang bukan perbaikan.

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Kamu me-review pull request tim lain. Tiga perubahannya lolos kompilasi. (a)
  `RingkasanPesanan`, sebuah `@Service`, sekarang mengumpulkan baris pesanan di field
  `List<String> baris`, lalu mengosongkannya di akhir method. (b) Sebuah service tidak lagi meminta
  `KlienBank` lewat konstruktor, tetapi menulis `new KlienBank()`. Koneksi `KlienBank` dibuka di method
  `@PostConstruct`. (c) `KonfigurasiKoneksi` diganti labelnya dari `@Configuration` menjadi `@Component`.
  Di dalamnya, satu method `@Bean` memanggil method `@Bean` lain yang membuat koneksi." Untuk tiap
  perubahan: apa yang terjadi saat jalan, bukti apa yang bisa kamu tunjukkan, dan apa komentarmu?
- **Kriteria tuntas:** (a) Satu objek dipakai semua request, jadi baris milik request yang bersamaan
  bercampur (`ArrayList` juga tidak aman untuk banyak thread). Bukti: dua request bersamaan. Perbaikan:
  list lokal di method. (b) Objek hasil `new` tidak dikelola container, jadi `@PostConstruct` tidak
  dipanggil dan koneksi tidak pernah dibuka: gagal saat dipakai, bukan saat start. Perbaikan: minta
  lewat konstruktor. (c) Tanpa `@Configuration` kelasnya tidak dibungkus, jadi panggilan antar method
  itu panggilan Java biasa: ada dua objek koneksi, satu di antaranya di luar container. Bukti: cetak
  nama kelas konfigurasi atau hitung pemanggilan konstruktor. Perbaikan: kembalikan `@Configuration`,
  atau terima koneksi sebagai parameter method `@Bean`.
