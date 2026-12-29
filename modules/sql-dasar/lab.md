# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder: `~/labs/db/sql-dasar`.

## Hasil akhir
Tujuh pertanyaan toko kampus terjawab, dan data berubah hanya sebanyak yang diminta.

## Persiapan
Database menyala (`docker compose up -d --wait`). Masuk ke `psql`, lalu kembalikan data ke kondisi awal:
```
\i /sql/data.sql
```

## Kerjakan
Buka `sql/tugas.sql` dengan `nano` di terminal kedua. Kerangkanya sudah lengkap; Anda hanya mengganti
setiap `___`. Untuk setiap nomor:

1. Tulis dahulu dalam satu kalimat apa yang Anda perkirakan muncul.
2. Salin **satu nomor saja** ke `psql` dan jalankan. Jangan menjalankan seluruh berkas sekaligus.
3. Bandingkan dengan perkiraan Anda.

Nomor 4 dan 5 berhenti sebelum `COMMIT`. Baca angka sesudah `UPDATE` atau `DELETE` dan hasil `SELECT`,
lalu putuskan sendiri. Jalankan nomor 3, 4, dan 5 **masing-masing satu kali**. Bila telanjur salah simpan,
jalankan `\i /sql/data.sql` lalu ulangi nomor 3 sampai 5.

## Petunjuk khusus modul
- `syntax error at or near`: "Masih ada `___`? Apakah teksnya diapit kutip tunggal?"
- `column "..." does not exist`: "Apakah teks ditulis dengan kutip ganda, atau nama kolomnya salah? Lihat `\d produk`."
- Prompt `idplab-#`: "Apakah titik koma sudah diketik?"
- Prompt `idplab=!#`: "Apa pesan galat pertama? Perintah apa yang masih diterima?"
- Nomor 6 menghasilkan terlalu banyak baris: "Untuk tiap `ON`, kolom mana menunjuk ke primary key mana?"
- Nomor 7: "Satu baris hasil mewakili apa?"
