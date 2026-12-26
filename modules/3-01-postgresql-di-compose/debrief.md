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
- **Skenario:** Seorang engineer memindahkan project tokonya ke VPS dengan
  membawa isi repo git saja. Di VPS sudah ada volume bernama sama, sisa
  percobaan bulan lalu. Sesudah `up`, tabel yang ia lihat adalah tabel
  percobaan lama. Sesudah dibereskan dan seed dijalankan, ada dua keluhan
  lagi: jumlah transaksi "7 hari terakhir" tidak sama dengan di laptop, dan
  beberapa baris yang dulu ia ketik manual lewat psql tidak ada. Jelaskan tiap
  gejala: mana yang wajar, mana yang masalah, bukti apa yang kamu kumpulkan
  sebelum menghapus apa pun, dan apa yang kamu ubah supaya pemindahan
  berikutnya tidak mengejutkan.
- **Kriteria tuntas:** (1) Volume lama dipakai lagi, jadi `initdb` dilewati
  dan tabel lama tetap ada. Bukti dulu: `docker volume ls`, mount container,
  `\l` dan `\dt`. Lalu pilih dengan sadar: pakai nama project/volume lain,
  atau hapus volume lama hanya setelah dipastikan isinya tidak diperlukan.
  (2) Beda "7 hari terakhir" wajar: `created_at` dihitung dari `now()` saat
  seed dijalankan, dan jendela query juga bergerak. Hitungan per status
  seharusnya sama. (3) Baris manual tidak ada di repo dan volume laptop tidak
  ikut pindah: datanya masih di laptop. Simpan sebagai berkas SQL di repo,
  atau ekspor/backup untuk data yang bukan seed. Volume bukan backup.
