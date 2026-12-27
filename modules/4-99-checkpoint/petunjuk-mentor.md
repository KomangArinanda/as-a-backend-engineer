# Petunjuk berjenjang 4-99 (hanya untuk mentor)

Berkas ini dibaca mentor (agen), bukan mentee. Mentee tidak membukanya sebelum selesai; mentor membuka satu tingkat
saja, hanya setelah mentee mencoba sendiri dan macet.

Naik satu level hanya setelah mentee mencoba sendiri dan macet di laporan yang sama dua
kali. **Level 1 dan 2 boleh; level 3 berarti gerbang 4 belum lulus untuk laporan itu**
(catat di `progress.md`). Jangan menyebut nama temuan.

| Laporan | Level 1 (pertanyaan penuntun) | Level 2 (arah) | Level 3 (hampir jawaban) |
|---|---|---|---|
| 1 | "Apa yang berubah sejak rilis yang jalan?" | "Bandingkan pesan error dengan riwayat `git` dan tabel riwayat migrasi." | "Kembalikan skrip lama, taruh perubahan di skrip baru." |
| 2 | "Apa beda satu pengguna dengan dua puluh?" | "Objek mana yang dipakai semua request, dan apa yang ia simpan?" | "Field di bean singleton." |
| 3 | "Nilai yang dipakai aplikasi datang dari mana?" | "Bandingkan kunci di kontrak, di berkas, dan di kode. Apa yang terjadi bila tidak ketemu?" | "Salah nama kunci ditutup nilai bawaan. Buat gagal start." |
| 4 | "Statement mana yang berulang?" | "Siapa yang menyentuh relasi, dan di mana persistence context berakhir?" | "Fetch per relasi dan batch, matikan open-in-view." |
| 5 | "Siapa yang memutuskan bentuk respons dan isi error?" | "Coba input buruk satu per satu. Di lapisan mana harusnya ditolak?" | "DTO, Bean Validation, problem details." |
| 6 | "Exception apa yang keluar dari method itu?" | "Apa yang dilakukan transaksi terhadap jenis itu? Lalu: jejaknya ikut transaksi siapa, dan berapa koneksi yang dipegang satu request?" | "`rollbackFor`, dan audit yang commit sendiri tanpa koneksi kedua di tengah transaksi." |
