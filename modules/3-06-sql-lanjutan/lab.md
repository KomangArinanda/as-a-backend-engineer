# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/db` (dari 3-01), database `idplab`, tabel `transactions`
berisi 2.000.000 baris dan **hanya primary key**. Ini Lab 3.6, 3.7, dan 3.16 di
draf, jadi tiga tugas. Fungsi `pl` dan `ex` dari `index.md` dipakai di semua
langkah. Tabel `categories` dibuat di K4 (`sql/categories.sql`). Kalau hilang,
jalankan ulang: `pl -f /sql/categories.sql`.

## Hasil akhir
`~/labs/db/SQL.md` berisi, untuk tiap tugas: **nama berkas query terbaik**
(`sql/t1.sql`, `sql/t2.sql`, `sql/t3.sql`), **alat yang dipakai**, dan **satu
kalimat kenapa alat itu**, ditambah keputusan tentang nilai seri (tugas 1) dan
proteksi siklus (tugas 2). Bukti di database: `transactions` tetap 2.000.000
baris dan hanya `transactions_pkey`, tabel `categories` berisi 85 baris, dan
tidak ada tabel atau view sisa (`categories_rusak`, `kel`, `v_refunded`).

Ketiga berkas `sql/t*.sql` berisi **satu statement** tanpa titik koma di
akhir dan tanpa perintah psql, supaya `review.md` bisa membungkusnya.

## Tiga tugas
| # | Cerita | Yang kamu buktikan |
|---|---|---|
| 1 (3.6) | Top 3 user per `payment_method` menurut total belanja status COMPLETED | CTE, window, filter lewat luar, keputusan nilai seri |
| 2 (3.7) | Menampilkan seluruh pohon `categories` dalam satu statement | Recursive CTE, kedalaman, jalur, proteksi siklus |
| 3 (3.16) | Per user: selisih dengan transaksi sebelumnya, running total, moving average 3 transaksi | `LAG`, frame `ROWS`, skala |

## Langkah
1. **Titik awal.** Periksa `transactions` hanya punya `transactions_pkey` dan
   `categories` berisi 85 baris. Buat `SQL.md` dengan tabel berkolom
   **Tugas, Berkas, Alat, Kenapa alat ini**.
2. **Tugas 1, `sql/t1.sql`.** Kolom hasil: `payment_method`, `user_id`,
   `total_spent`, lalu `peringkat` (boleh kolom lain sesudahnya). Hanya
   transaksi `COMPLETED`. Urut per metode, lalu peringkat. Verifikasi: jalankan
   dan hitung baris (15), lalu tulis user peringkat 1 tiap metode. Buktikan
   bahwa di data ini tidak ada seri di tiga teratas: query yang menunjukkan
   tiap `(payment_method, total_spent)` di peringkat 1 sampai 3 muncul sekali.
   Ganti fungsi ranking ke `ROW_NUMBER` dan `RANK`: apakah hasil berubah? Tulis
   di `SQL.md` apa yang kamu pilih kalau **ada** seri di peringkat 3 dan kenapa
   (keputusan bisnis, satu kalimat).
3. **Tugas 2, `sql/t2.sql`.** Kolom: `id`, `depth`, `pohon` (nama dengan indentasi
   dua spasi per tingkat, `Elektronik` rata kiri), lalu kolom jalur. Seluruh 85
   baris, **induk sebelum anak**, saudara menurut `id`. Query harus memuat
   proteksi siklus: pilih `CYCLE` atau array jalur, dan tulis alasannya di
   `SQL.md`. Verifikasi: 85 baris, kedalaman maksimum 4, lima root, tujuh
   baris pertama berurutan `1,6,26,66,27,7,28`. Lalu dua query tambahan (tidak
   dibungkus berkas): jumlah turunan `Elektronik` (hasilnya 16) dan
   breadcrumb untuk id 66.
4. **Tugas 3, `sql/t3.sql`.** Kolom: `user_id`, `created_at`, `amount`,
   `selisih`, `running_total`, `ma3`. Transaksi COMPLETED user dengan `user_id
   <= 1000`, urutan transaksi per user menurut `created_at` lalu `id`.
   `ma3` adalah rata-rata tiga transaksi terakhir (termasuk yang sekarang),
   dibulatkan dua desimal. Verifikasi: 33.971 baris, 1.000 user, tepat 1.000
   baris dengan `selisih` kosong, `max(running_total)` per user sama dengan
   `sum(amount)` user itu, dan total `selisih` seluruhnya `23029764.48`.
   Baris pertama user 1: `amount` 2265087.37, `selisih` kosong,
   `ma3` 2265087.37. Ukur dengan `ex`, lalu hapus filter `user_id <= 1000`
   dan ukur lagi. Catat kedua waktu dan metode sort di `SQL.md`, dan jelaskan
   kenapa laporan nyata sebaiknya tidak menjalankan window atas seluruh tabel.
5. **Alat.** Untuk tiap tugas, tulis di `SQL.md` satu alternatif yang
   kamu timbang dan tolak (misalnya tugas 1 dengan `LATERAL`, tugas 3 dengan
   self-join) dan satu kalimat alasannya, kalau perlu dengan angka plan.
6. **Bersih.** Pastikan tidak ada index percobaan (`DROP INDEX ...`), tidak
   ada `kel`, `v_refunded`, dan `categories_rusak`. Jalankan `review.md`.

## Petunjuk khusus modul
- Langkah 2 macet: "Berapa baris yang kamu butuhkan sebelum diberi
  peringkat: satu per transaksi atau satu per user dan metode? Tulis dulu langkah
  itu sebagai CTE sendiri."
- Langkah 2, `WHERE peringkat <= 3` error: "Pada urutan evaluasi SQL, window
  function dihitung sebelum atau sesudah `WHERE`? Di mana peringkat itu perlu
  sudah ada?"
- Langkah 2, jumlah baris bukan 15 padahal tidak ada seri: "Apakah `GROUP BY`
  kamu per `user_id` saja, atau per `user_id` dan `payment_method`? Dan
  apakah `status = 'COMPLETED'` ada di tempat yang benar?"
- Langkah 3 macet: "Tulis dulu hanya anchor dan lihat hasilnya. Lalu
  tambahkan satu langkah rekursif yang membawa `depth + 1`. Kolom apa lagi
  yang perlu ikut dibawa supaya hasil bisa diurutkan induk dulu?"
- Langkah 3, urutan salah (`Kategori 26` datang sebelum `Kategori 6`):
  "Kamu mengurutkan teks atau angka? Apa yang kamu bawa sepanjang rekursi
  yang bisa diurutkan sebagai angka?"
- Langkah 3, query tidak selesai: "Apakah ada proteksi? Jalankan dengan
  `SET statement_timeout = '3s'` di depan, lalu cek apakah data punya
  siklus."
- Langkah 4 macet: "Satu baris butuh tiga hal dari tetangganya:
  satu baris sebelum, semua baris sampai sini, dan dua baris sebelum. Mana
  yang butuh frame, dan mana yang tidak?"
- Langkah 4, `running_total` kecil di beberapa baris: "Berapa partisi yang
  kamu pakai? Tanpa `PARTITION BY user_id`, apa yang dijumlahkan?"
- Langkah 4, `selisih` baris pertama tiap user bukan kosong: "Apakah window-nya
  dipartisi per user? Tanpa partisi, apa 'baris sebelumnya' untuk baris pertama
  user 2?"
- Langkah 5 macet: "Apa yang akan terjadi pada alternatif itu kalau
  datanya sepuluh kali lebih besar?"
