# Debrief

## Jelaskan balik
1. Jelaskan dengan kata sendiri apa itu lambda dan kenapa variabel luar yang
   dipakainya harus effectively final.
2. Kenapa stream disebut "malas", dan apa yang terjadi kalau stream yang sama
   dipakai dua kali?
3. Apa beda `Instant` dan `LocalDate`, dan kenapa itu menentukan benar atau
   tidaknya laporan harian?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Job harian mengirim email ulang tahun. Kodenya:
  `LocalDate hariIni = LocalDate.now();` lalu untuk tiap pengguna dicek
  `ulangTahun.equals(hariIni)`, dengan pengguna dicari lewat
  `repo.cari(id).get()`. Server berjalan di zona UTC, pengguna berada di
  Jakarta. Pengguna melapor email datang sehari lebih awal untuk sebagian
  orang, dan job sering mati di tengah jalan. Jelaskan dua masalah, bagaimana
  kamu membuktikannya, dan bagaimana kamu memperbaikinya.
- **Kriteria tuntas:** Dua masalah terpisah. (1) `LocalDate.now()` memakai
  zona sistem server (UTC), sedangkan "hari ini" bagi pengguna menurut
  Jakarta. Menjelang tengah malam UTC dan Jakarta tanggalnya berbeda.
  Pembuktian: cetak `LocalDate.now()` dan `LocalDate.now(ZoneId.of("Asia/Jakarta"))`
  pada jam berbeda. Perbaikan: berikan zona eksplisit (zona bisnis atau zona
  pengguna) dan jangan bergantung pada zona mesin. (2) `Optional.get()` pada
  pengguna yang sudah dihapus melempar `NoSuchElementException` dan
  menghentikan seluruh batch. Perbaikan: `ifPresent`/`orElseThrow` dengan
  penanganan per item, hitung dan laporkan yang gagal. Bonus: menyebut `Clock`
  supaya mudah dites dengan tanggal tertentu.
