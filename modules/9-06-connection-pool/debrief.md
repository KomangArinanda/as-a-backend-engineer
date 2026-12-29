# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa yang dihemat oleh pool, dan apa yang tidak?
2. Bagaimana Anda memperkirakan ukuran pool sebelum menguji?
3. Apa beda batas tunggu pool, batas lama query, dan leak detection?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Aplikasi pendaftaran puskesmas berjalan dalam 3 instance. Pada
  jam sibuk tiap instance menerima 45 request per detik yang masing-masing
  memegang koneksi 40 milidetik. Di instance yang sama ada fitur laporan bulanan
  yang memegang koneksi 5 menit, dan kadang lima petugas menekannya bersamaan.
  Database mengizinkan 30 koneksi untuk pengguna biasa. Rancang pengaturan
  koneksinya.
- **Kriteria tuntas:** (1) Kebutuhan layanan biasa sekitar 1,8 koneksi sibuk per
  instance, ditambah ruang lonjakan. (2) Laporan dipisahkan (pool sendiri yang
  kecil, atau antrean) agar tidak menghabiskan pool layanan. (3) Total semua pool
  x 3 instance di bawah 30 dengan cadangan. (4) Batas tunggu pendek untuk layanan
  biasa dan batas query yang berbeda untuk laporan. (5) Menyebut apa yang
  dipantau.

Bila mentee buntu, pecah menjadi satu pertanyaan per butir.

## Kriteria tuntas
- Menjelaskan biaya koneksi dan cara kerja pool.
- Memperkirakan ukuran pool dengan hukum Little dan membuktikannya dengan uji.
- Membaca metrik dan pesan error pool, serta menemukan leak.
- Menghitung total koneksi dari banyak instance.
