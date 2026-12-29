# Petunjuk berjenjang 10-99 (hanya untuk mentor)

Berkas ini dibaca mentor (agen), bukan mentee. Buka satu tingkat saja, hanya sesudah mentee mencoba sendiri dan
macet dua kali. **Level 3 berarti gerbang 4 belum lulus untuk baris itu.** Kalau mentee bingung sintaks Java atau
SQL, bantu sintaksnya; itu bukan petunjuk berjenjang.

| Tahap atau janji | Level 1 | Level 2 | Level 3 |
|---|---|---|---|
| Tahap 1 | "Bayangkan Anda mahasiswa pukul 08.00. Apa yang membuat Anda marah?" | "Ubah tiap keluhan menjadi kalimat berangka." | Contohkan satu mutu: p95 di bawah 1 detik. |
| Tahap 2 | "Satuan apa yang diminta tiap baris?" | "Berapa POST seluruhnya, dan dalam berapa detik?" | Tulis rumus satu angka bersama. |
| Tahap 3 dan 4 | "Telusuri satu klik tombol." | "Siapa pemilik angka `terisi`?" | Sebutkan satu mode kegagalan yang belum ada. |
| J1, J3 | "Dua orang membaca sisa satu kursi bersamaan. Apa yang terjadi?" | "Apa yang dipelajari di modul 3-07 tentang membaca lalu menulis?" | "Kunci baris kelas dengan `SELECT ... FOR UPDATE`, atau `UPDATE ... WHERE terisi < kuota`." |
| J2, J4 | "Kirim request yang sama dua kali. Apa yang seharusnya terjadi?" | "Pemeriksaan sudah terdaftar dilakukan sebelum atau sesudah mengunci? Apa jaminan di database?" | "Periksa sesudah baris kelas terkunci, tambah unique index `(mahasiswa, kelas_id)`." |
| J5 | "Berapa jawaban berbeda yang mungkin?" | "Bagaimana Anda tahu kelas itu ada?" | "Query kelas dulu; kosong berarti `TIDAK_ADA`." |
| J6 | "Baca `app.log`. Apa yang gagal?" | "Berapa lama sebuah transaksi memegang kunci?" | "Buang kerja yang tidak perlu dari dalam transaksi." |

Perbaikan lain yang memenuhi janji juga benar, misalnya `UPDATE` bersyarat yang dibatalkan bila sudah terdaftar.
