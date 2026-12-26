# Debrief

## Jelaskan balik
1. Dengan kata sendiri: kenapa `BEGIN ... COMMIT` di sekeliling "baca, hitung, tulis"
   tidak mencegah oversell di isolation level bawaan, dan apa yang sebenarnya dijamin
   transaksi (ACID) dan tidak dijamin?
2. Bandingkan atomic `UPDATE` bersyarat, `SELECT ... FOR UPDATE`, dan optimistic locking
   dengan kolom `version`: apa yang masing-masing "bayar" (menunggu, kerja ulang, atau
   kompleksitas), dan kapan kamu memilih tiap-tiapnya?
3. Apa arti error `40001` dan `40P01`, apa yang aplikasi wajib lakukan, dan satu
   anomali yang tetap lolos di Repeatable Read PostgreSQL walau phantom tidak.

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Aplikasi pinjam ruang rapat: di satu transaksi, kode menghitung booking
  untuk ruang dan jam yang diminta, dan kalau nol ia `INSERT` booking baru. Semua sudah
  `@Transactional`, tetapi sesekali dua tim mendapat ruang yang sama di jam yang sama.
  Ada juga fitur tukar jadwal yang mengubah dua baris booking (milik peminta dulu), dan
  kadang gagal saat dua orang saling menukar." Jelaskan penyebab keduanya, cara kamu
  membuktikannya, kenapa resep atomic `UPDATE` tidak langsung bisa dipakai untuk masalah
  pertama, dua perbaikan yang mungkin, dan perbaikan untuk tukar jadwal.
- **Kriteria tuntas:** (1) Dua transaksi sama-sama menghitung nol sebelum salah satu
  `INSERT` disahkan. Belum ada baris booking yang bisa dikunci atau di-`UPDATE`.
  `@Transactional` hanya `BEGIN`/`COMMIT`. (2) Bukti: dua sesi bersamaan, atau query
  yang mencari ruang dan jam dengan lebih dari satu booking. (3) Perbaikan: kunci baris
  ruang (`SELECT ... FOR UPDATE`) sebelum menghitung, di Read Committed; atau
  Serializable dengan retry `40001`; constraint `UNIQUE (ruang, jam)` juga sah untuk slot
  tetap (tangani `23505`). Menaikkan ke Repeatable Read saja tidak menolong, juga kalau
  baris ruang dikunci, karena potretnya sudah diambil saat mulai menunggu. (4) Tukar
  jadwal: deadlock `40P01` karena dua jalur mengunci dalam urutan berlawanan; kunci kedua
  booking dalam urutan id, dengan retry sebagai jaring pengaman. (5) Pencegahan tim: tes
  konkurensi yang memeriksa aturan bisnis, bukan satu pengguna.
