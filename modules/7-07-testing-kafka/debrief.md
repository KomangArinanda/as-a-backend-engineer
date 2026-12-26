# Debrief

## Jelaskan balik
1. Tiga lapis kode Kafka dan jenis bug tiap lapis: apa yang bisa dibuktikan unit test, dan apa yang hanya bisa dibuktikan
   dengan broker nyata?
2. Kenapa `Thread.sleep` membuat tes Kafka flaky dan lambat sekaligus, dan apa yang dipakai Awaitility sebagai
   pengganti? Sinyal apa yang kamu tunggu sebelum menegaskan bahwa "tidak ada efek kedua"?
3. Bandingkan Testcontainers dan `@EmbeddedKafka` dengan angka dari lab-mu. Apa yang kamu pilih, kapan kamu memilih yang
   lain, dan kenapa `@ServiceConnection` saja tidak cukup untuk `KafkaContainer` di aplikasi ini?
4. Bagaimana tes idempotensi dibangun (event ganda, partisi berbeda, tabel di PostgreSQL nyata), dan kenapa tes yang hanya
   menunggu "ada satu baris" bisa hijau saat dedup mati?
5. Apa yang dibuktikan tes DLQ pada `[sehat, racun, sehat]`, kenapa perlu tes `[sehat, racun]` terpisah, dan apa yang tidak
   ikut terbukti kalau backoff tes diperpendek?
6. Isolasi: apa saja yang dipakai bersama antar-tes untuk kode Kafka di luar tabel, dan bagaimana nama unik menutupnya?
7. Apa itu mutasi, kenapa tesmu belum boleh disebut bagus sebelum merah pada mutasi, dan mutasi mana yang lolos di suite-mu?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan `stok` membaca `order-events` (empat partisi). Per event ia mengurangi stok di tabel `stok` (satu
  transaksi dengan dedup, seperti checkout), lalu mengirim `StokBerubah` ke topik `stok-events`. Suite integration-nya
  40 tes dan 12 menit. Tiga keluhan: (a) tes lambat, dan makin lambat tiap minggu; (b) satu tes merah acak kira-kira satu dari
  sepuluh run di CI; (c) bulan lalu stok terpotong dua kali di produksi walau semua tes hijau. Jelaskan kemungkinan penyebab tiap
  keluhan dari yang kamu ukur di modul ini, urutan pemeriksaanmu, dan rancangan suite yang kamu usulkan. Sebutkan juga dua hal
  yang tidak bisa dibuktikan tes ini."
- **Kriteria tuntas:** (1) (a) Ukur dulu: jumlah konteks Spring (tiap properti berbeda adalah konteks baru, dan dengan
  `@EmbeddedKafka` satu broker per konteks), satu broker bersama untuk seluruh JVM, backoff produksi yang dipakai apa
  adanya, `sleep` yang panjang, dan tes integration untuk logika yang cukup unit. (2) (b) Cari `Thread.sleep` dan
  kondisi tunggu yang bisa benar sebelum consumer selesai, topik atau group yang dipakai bersama, dan consumer tes yang
  tidak dihentikan. Gantikan dengan Awaitility pada offset ter-commit, nama unik, dan `@AfterEach`. Jangan menaikkan
  retry tes. (3) (c) Suite tidak pernah diuji dengan mutasi: tes dedup bisa hijau palsu (consumer salah topik atau
  assert `<=`), atau transaksi di produksi dikonfigurasi lain. Tambah tes event ganda dengan sinyal selesai yang benar,
  periksa dengan mutasi (hapus dedup harus merah), dan tes `[sehat, racun]` untuk offset. (4) Rancangan: banyak unit
  untuk logika, integration sedikit di jalur penting (producer, event ganda, DLQ), satu tes listener asli, nama unik, backoff
  pendek di tes, dan mutasi berkala. (5) Tidak terbukti: urutan antar-key di banyak partisi produksi di bawah beban,
  perilaku saat broker atau jaringan putus lama, dan nilai konfigurasi produksi (`max.poll.interval.ms`, backoff).
  `TODO(mentor)`: bobot tiap poin dan batas "cukup".
