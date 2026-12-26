# Debrief

## Jelaskan balik
1. Jelaskan dengan kata sendiri apa itu lambda dan kenapa variabel luar yang
   dipakainya harus effectively final.
2. Kenapa stream disebut "malas", dan apa yang terjadi kalau stream yang sama
   dipakai dua kali?
3. Apa beda `Instant` dan `LocalDate`, dan kenapa itu menentukan benar atau
   tidaknya laporan harian?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Job yang jalan pukul 06.00 WIB mengirim ringkasan "transaksi hari
  ini" ke pemilik toko. Kodenya memakai `LocalDate hariIni = LocalDate.now();` dan mengambil
  pemilik dengan `repo.cari(id).get()`. Server berzona UTC. Pemilik mengeluh isinya transaksi
  kemarin, dan job sering mati di tengah jalan. Jelaskan dua masalah, buktikan, dan perbaiki.
- **Kriteria tuntas:** (1) Pukul 06.00 WIB masih pukul 23.00 hari sebelumnya di UTC, jadi
  `LocalDate.now()` memberi tanggal kemarin. Bukti: cetak `LocalDate.now()` dan
  `LocalDate.now(ZoneId.of("Asia/Jakarta"))`. Perbaikan: zona bisnis yang eksplisit, dan
  tentukan hari mana yang dimaksud ringkasan itu. (2) `Optional.get()` pada data yang sudah
  dihapus melempar `NoSuchElementException` dan menghentikan batch: tangani per item dan
  laporkan yang gagal. Bonus: `Clock` supaya mudah dites.
