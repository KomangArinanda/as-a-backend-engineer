# Petunjuk berjenjang 9-99 (hanya untuk mentor)

Berkas ini dibaca mentor (agen), bukan mentee. Buka satu tingkat saja, hanya sesudah mentee mencoba sendiri dan
macet dua kali. **Level 3 berarti gerbang 4 belum lulus untuk baris itu.** Jangan menyebut nama temuan.
Kalau mentee bingung sintaks Java atau SQL, bantu sintaksnya; itu bukan petunjuk berjenjang.

| Janji | Level 1 | Level 2 | Level 3 |
|---|---|---|---|
| J1 | "Sesudah harga diganti, bandingkan isi database dan jawaban aplikasi." | "Lihat `rc --scan`. Kunci mana yang dipakai, dan kunci mana yang dihapus?" | "`ubahHarga` harus menghapus `produk:{id}`." |
| J2 | "Panggil daftar pesanan lagi beberapa detik kemudian. Apa yang berubah?" | "Server database mana yang menjawab daftar itu? Baca isi jawabannya." | "Daftar milik pembeli dibaca dari primary, laporan tetap dari replica." |
| J3 | "Kirim banyak request serentak, lalu satu per satu. Bandingkan." | "Berapa langkah antara membaca hitungan dan menulisnya?" | "Pakai `increment` atau script Lua." |
| J4 | "Panggil rekap ke dua instance bersamaan untuk satu tanggal baru." | "Apa yang dilihat instance B saat instance A belum selesai menulis?" | "Constraint unik dengan `ON CONFLICT`, atau lock ber-TTL." |
| J5 | "Perlambat pembayaran, kirim beberapa pesanan, lalu panggil stok. Baca log." | "Selama menunggu pembayaran, apa yang sedang dipegang? Lihat `pg_stat_activity`." | "Panggil `tagih()` di luar `transaksi.execute`." |
| J6 | "Hapus satu kunci cache, kirim banyak request serentak, hitung baris `HITUNG`." | "Apa yang dilakukan request kedua bila request pertama belum selesai menghitung?" | "Satu penghitung per instance, lalu periksa cache lagi di dalamnya." |
| J7 gagal sesudah perbaikan | "Manfaat apa yang hilang?" | "Data mana yang boleh tertinggal?" | "Kembalikan cache dan baca laporan dari replica." |

Perbaikan lain yang memenuhi janji juga benar.
