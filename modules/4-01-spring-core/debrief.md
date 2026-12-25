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
- **Skenario:** "Service pemrosesan pesanan hanya bermasalah di produksi. Pertama, data
  pengguna sesekali tertukar: pelanggan A melihat ringkasan pesanan pelanggan B, tidak
  pernah terjadi di laptop dan tidak ada error di log. Kedua, setelah rilis kemarin
  aplikasi gagal start di satu dari tiga server, dengan pesan panjang yang tidak ada yang
  membacanya sampai habis. Server lain start normal dengan jar yang sama." Jelaskan
  kemungkinan penyebab tiap masalah, bukti yang kamu kumpulkan (dengan perintah, bukan
  tebakan), perbaikan yang benar, dan apa yang kamu ubah di tim supaya tidak terulang.
- **Kriteria tuntas:** (1) Data tertukar: bean singleton menyimpan state per request di
  field (race condition antar request bersamaan). Staging satu pengguna tidak punya
  pesaing. Bukti: baca field non-`final` di `@Service` atau controller, reproduksi dua
  `curl` bersamaan dengan jeda. Perbaikan: pindahkan state ke parameter atau variabel
  lokal. Bukan `synchronized`, bukan prototype. (2) Gagal start: baca bagian
  `Description` dan `Action`, jangan menebak. Penyebab tergantung pesan: bean tidak
  ditemukan (stereotype hilang atau kelas keluar dari package scan), lebih dari satu
  kandidat (implementasi baru tanpa `@Qualifier` atau `@Primary`), atau siklus
  (perlu didesain ulang, bukan `@Lazy`). Satu dari tiga server saja yang gagal berarti ada
  perbedaan antar server: jar atau konfigurasi (properti, profile, variabel lingkungan)
  tidak identik. Bukti: bandingkan checksum jar, bandingkan log startup tiga server, jalankan
  `--debug` di server yang gagal. Ini jembatan ke 4-02 (konfigurasi). TODO(mentor):
  menyebut `kill -9` yang melewati `@PreDestroy` bila relevan. (3) Pencegahan tim: field
  `final` dan constructor injection sebagai standar review, tes yang menyalakan aplikasi
  atau konteks Spring saat build (Track 5), tidak mengandalkan `@Lazy` atau
  `allow-circular-references`, dan struktur package yang konsisten di bawah kelas utama.
  Bonus: menyebut graceful shutdown supaya rilis tidak memotong request, dan
  kenapa jar yang sama bisa gagal di satu server saja.
