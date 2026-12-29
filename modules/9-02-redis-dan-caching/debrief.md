# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa yang terjadi pada cache-aside saat hit, saat miss,
   dan saat data diubah?
2. Mengapa invalidasi yang benar masih bisa meninggalkan data basi, dan apa yang
   membatasinya?
3. Kapan Anda memakai jitter, dan kapan lock?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Aplikasi cuaca mengambil prakiraan per kota dari penyedia luar
  yang menagih per panggilan dan memperbarui data tiap jam. Penyedia kadang tidak
  bisa dihubungi 20 menit. Ibu kota diminta ratusan kali per detik, ribuan kota
  kecil jarang. Tiap pengguna memilih satuan suhu sendiri. Rancang cachingnya:
  isi key, umur, perilaku saat penyedia atau Redis mati, dan cara membatasi
  biaya panggilan.
- **Kriteria tuntas:** (1) Key per kota, bukan per pengguna; satuan dikonversi
  saat membaca. (2) Data disimpan lebih lama daripada masa segarnya, sehingga
  data lama beserta waktu pengambilannya bisa disajikan saat penyedia mati.
  (3) Satu pemuat per key untuk kota ramai dan jitter pada umur. (4) Saat Redis
  mati, panggilan ke penyedia dibatasi, bukan diteruskan semuanya. (5) Menyebut
  berapa lama data lama masih dapat diterima.

## Kriteria tuntas
- Memilih struktur data dan TTL dengan alasan.
- Menerapkan cache-aside dengan invalidasi dan tetap melayani saat Redis mati.
- Menunjukkan pengukuran sebelum dan sesudah beserta batasnya.
- Menjelaskan akar masalah data basi dan stampede beserta perbaikannya.
