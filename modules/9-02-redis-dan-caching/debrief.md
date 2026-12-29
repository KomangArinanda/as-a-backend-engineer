# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa yang terjadi saat data ada di cache, saat tidak ada,
   dan saat data diubah?
2. Mengapa salinan masih bisa lama walaupun sudah dibuang dengan benar, dan apa
   yang membatasinya?
3. Kapan Anda memakai jitter, dan kapan lock?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Layar informasi kampus dan ponsel mahasiswa menampilkan
  prakiraan cuaca per kota. Datanya diambil dari layanan milik pihak lain yang
  memungut biaya setiap kali ditanya, dan isinya diperbarui tiap jam. Layanan itu
  kadang tidak bisa dihubungi selama 20 menit. Kota kampus dibuka ratusan kali
  per detik, kota lain jarang. Tiap orang memilih satuan suhu sendiri. Rancang
  cachenya: apa key dan isinya, berapa umurnya, apa yang terjadi bila layanan
  itu atau Redis mati, dan bagaimana biaya ditekan.
- **Kriteria tuntas:** (1) Key per kota, bukan per orang; satuan diubah saat
  ditampilkan. (2) Data disimpan lebih lama daripada masa segarnya, sehingga data
  lama beserta jam pengambilannya bisa ditampilkan saat layanan mati. (3) Satu
  pengambil per key untuk kota ramai, dan jitter pada umur. (4) Saat Redis mati,
  panggilan ke layanan dibatasi, tidak diteruskan semuanya. (5) Menyebut berapa
  lama data lama masih dapat diterima.

Bila mentee buntu, pecah menjadi satu pertanyaan per butir, mulai dari key.

## Kriteria tuntas
- Memilih bentuk data dan TTL dengan alasan.
- Menerapkan cache-aside dengan invalidasi dan tetap menjawab saat Redis mati.
- Menunjukkan pengukuran sebelum dan sesudah beserta batasnya.
- Menjelaskan sebab data basi dan stampede beserta perbaikannya.
