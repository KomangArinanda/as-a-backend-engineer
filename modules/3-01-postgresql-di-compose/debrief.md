# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa yang hidup di container, apa yang hidup di volume,
   dan apa yang `docker compose down` dan `down -v` hapus masing-masing?
2. Kenapa `POSTGRES_PASSWORD` di `.env` tidak mengganti password database yang
   sudah ada, dan kenapa `docker compose exec db psql` tidak bisa dipakai untuk
   menguji password?
3. Apa arti seed yang deterministik dan idempoten, dan satu hal yang masih
   berubah antar run walau seed-nya sama?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Seorang engineer pindah laptop. Ia clone repo, jalankan
  `docker compose up -d`, dan database kosong tanpa tabel. Rekannya bilang
  "tenang, tinggal jalankan seed". Ia menjalankan skrip seed yang lama dua kali
  karena "sepertinya belum jalan", dan laporan pendapatan jadi dua kali lipat.
  Seminggu kemudian, tim merotasi password database: `.env` diganti, container
  di-restart, dan aplikasi ditolak "password authentication failed". Jelaskan
  penyebab ketiga kejadian, perbaikan masing-masing tanpa menghapus data yang
  tidak perlu dihapus, dan apa yang kamu ubah di tim supaya tidak terulang.
- **Kriteria tuntas:** (1) Database kosong karena volume tidak ikut pindah:
  data ada di volume laptop lama, bukan di repo atau image. Pemulihannya
  schema, seed, atau backup, bukan "container rusak". Pencegahan: skema dan
  seed sebagai berkas di repo, dan backup untuk data yang bukan seed. (2) Baris
  ganda karena seed tidak idempoten. Perbaikan: `TRUNCATE ... RESTART IDENTITY`
  dalam satu transaksi dengan `INSERT`, bukan menghapus baris manual.
  (3) Password: variabel lingkungan hanya dibaca saat inisialisasi volume
  kosong. Perbaikan: `ALTER USER` di dalam database, samakan `.env`, uji lewat
  jaringan (bukan socket lokal), bukan `down -v`. Bonus: menyebut bahwa
  rotasi harus mencakup semua klien yang memakai password itu, dan bahwa
  `down -v` adalah satu-satunya perintah yang menghapus data.
