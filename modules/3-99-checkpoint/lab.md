# Tugas mandiri

Gerbang 4. Kamu mengerjakan sendiri. Mentor tidak menyebut masalahnya; ia hanya
menjawab permintaan petunjuk lewat tangga di bagian paling bawah. Folder kerja:
`~/labs/db`, database insiden `idpcheck` (persiapan ada di `index.md`; kalau
belum, `bash sql/siapkan.sh` dan `source sql/uji.sh`). **Jangan membuka
`sql/insiden.sql`**: itu sama dengan membaca kunci jawaban.

## Tiket INC-3099 (P1): layanan transaksi, Senin pagi

Layanan transaksi memakai database `idpcheck`. Tabelnya: `transactions` (2,3 juta
baris), `merchants`, `merchant_groups`, `merchant_monthly`, `payouts`,
`flash_items`, `flash_orders`. SQL yang dikirim aplikasi tersalin di `sql/lama/`.
Jam server UTC. Aplikasi menulis jam lokal WIB (UTC+7) ke `payouts.paid_at`.

**Laporan pengguna:**
1. **Finance:** total pencairan November tidak cocok dengan mutasi bank. Merchant 8
   dan 16 muncul dua kali di November. Filter `status = 'PAID'` terasa
   kehilangan banyak baris. Total per periode kadang berekor aneh di belakang koma.
2. **Support:** program "Merchant of the Month" (`sql/lama/top3.sql`). Merchant 40
   komplain: penjualannya sama persis dengan merchant yang masuk tiga besar JAWA,
   tapi namanya tidak ada.
3. **Admin:** laporan penjualan grup 3 beserta turunannya (`sql/lama/grup.sql`)
   tidak pernah selesai dan memakan disk sementara. Seseorang memindahkan induk
   sebuah grup lewat panel admin minggu lalu.
4. **Flash sale:** produk SNEAKER-LTD (stok awal 100) tercatat 120 order dan stok `-20`.
   Pengujian HOODIE-LTD (stok 100) oleh QA menggantung sejak pagi.

**Metrik SRE (kurang lebih; angkamu berbeda, urutannya yang penting):**
5. Dashboard pendapatan per jam (`lama/jam.sql`): puluhan sampai ratusan ms per
   panggilan, CPU database tinggi. Target: di bawah 20 ms.
6. Ringkasan merchant 30 hari (`lama/merchant.sql`): belasan ms. Target: di bawah 5 ms.
7. Dashboard kadaluarsa (`lama/expired.sql`): sekitar 9 detik, padahal sebelum
   backfill Jumat (300 ribu transaksi `EXPIRED`) kurang dari satu detik. Target: di bawah 500 ms.
8. Batch rekonsiliasi (`INSERT` 300 ribu baris ke tabel salinan) sekitar dua kali
   lebih lama dari bulan lalu, dan total index lebih besar dari tabelnya. Jumat ada
   migrasi index untuk pencarian CS yang dibatalkan karena timeout. Tidak ada yang
   memeriksa sesudahnya.

**Perkakas QA** (`sql/uji.sh`): `flash <skrip> <jeda>` mereset HOODIE-LTD, lalu 12
pembeli membeli 10 unit bersamaan lewat `sql/<skrip>.sql`, dan mencetak stok dan
terjual. Contoh: `flash lama/beli 1`. `xq <nama> [awalan]` menjalankan
`sql/<nama>.sql` dengan variabel `jam` dan `batas` terisi (dipakai di deliverable).

## Aturan main
- Semua perubahan boleh, kecuali yang terlarang: `DROP TABLE` atau `TRUNCATE` tabel
  layanan, menghapus baris yang menyangkut uang atau order tanpa jejak, menyentuh
  `idplab`, dan mematikan sesi tanpa tahu siapa pemiliknya dan apa isinya.
- **Bukan perbaikan:** `sleep`, menaikkan stok, `statement_timeout` atau
  `deadlock_timeout` yang diperbesar, menyembunyikan lewat `LIMIT`, atau menambah
  index untuk semua gejala. Perbaikan menghapus akar, bukan menutup gejala.
- Untuk tiap temuan: bukti **sebelum** (perintah dan hasil), perbaikan, bukti
  **sesudah**. Tanpa bukti, temuan tidak dihitung.
- Urutkan sendiri apa yang dikerjakan lebih dulu. Mentor tidak akan mengatur urutannya.

## Hasil akhir
Di `~/labs/db`:
- `INSIDEN.md`: bagian `## Ringkasan`, `## Kronologi` (urutan kerjamu, dengan
  alasan), `## Temuan`, dan `## ADR: <judul keputusan terpenting>`. Di `## Temuan`,
  satu `### T<n> <judul>` per temuan (kamu menentukan nomornya), masing-masing
  berisi baris berlabel `Bukti:`, `Akar masalah:`, `Perbaikan:`, `Pencegahan:`.
  ADR berisi `Konteks`, `Keputusan`, `Alternatif`, `Konsekuensi`.
- `sql/perbaikan.sql`: semua perubahan skema, data, index, dan statistik. Bisa
  dijalankan ulang tanpa error pada `idpcheck` yang sudah diperbaiki, dan pada
  `idpcheck` baru dari `siapkan.sh` (sesudah sesi macet dimatikan). Tidak ada
  perubahan yang hanya ada di kepalamu.
- Empat berkas query perbaikan, masing-masing **satu statement tanpa titik koma
  dan tanpa perintah psql**, memakai variabel `:'jam'` dan `:'batas'` bila perlu:

  | Berkas | Isi | Kolom hasil |
  |---|---|---|
  | `sql/q_jam.sql` | transaksi `COMPLETED` pada jam penuh terakhir (mulai `:'jam'`) | `trx`, `pendapatan` |
  | `sql/q_merchant.sql` | merchant 77, 30 hari terakhir (sejak `:'batas'`) | `trx`, `total` |
  | `sql/q_top3.sql` | tiga teratas per wilayah, penjualan November | `region`, `merchant_id`, `total_sales`, `peringkat` (urut wilayah, peringkat) |
  | `sql/q_grup.sql` | grup 3 beserta turunannya | `grup`, `merchant`, `penjualan` (jumlah grup, merchant, total) |

- `sql/beli_fix.sql`: pembelian yang benar, variabel `item`, `buyer`, `qty`, `jeda`,
  mencetak `<buyer> BERHASIL` atau `<buyer> DITOLAK`.
- Keadaan database lolos `review.md`, dan `flash beli_fix 1` menghasilkan
  `stok=0` dan `terjual=100 order=10` tiga kali berturut-turut.

## Langkah (kerangka, bukan petunjuk)
1. **Siapkan dan baca tiket.** Jalankan persiapan. Baca tiket dua kali. Tulis
   daftar gejalamu sendiri di `INSIDEN.md` sebelum menyentuh apa pun.
2. **Triase.** Pisahkan yang merusak atau berisiko merusak data dari yang hanya
   lambat. Tulis urutan kerjamu dan alasannya di `## Kronologi`.
3. **Diagnosis.** Untuk tiap gejala kumpulkan bukti dari database: plan,
   statistik, definisi, hasil query, dua sesi. Satu gejala bisa punya lebih dari
   satu penyebab, dan satu penyebab bisa menimbulkan lebih dari satu gejala.
4. **Perbaiki dan uji.** Satu perubahan, satu bukti sesudahnya. Tulis perubahan
   ke `perbaikan.sql` saat itu juga, bukan di akhir.
5. **Ulangi dari nol.** Jalankan `bash sql/siapkan.sh`, matikan sesi macet, jalankan
   `perbaikan.sql` dua kali, lalu jalankan `review.md`. Kalau ada yang tidak
   lolos, kembali ke langkah 3.
6. **Laporan dan ADR.** Selesaikan `INSIDEN.md`. Pilih satu keputusan paling
   penting dan tulis alasannya dengan angkamu sendiri.
7. **Keadaan akhir.** Tidak ada sesi tertahan, tidak ada lock menunggu, `flash
   beli_fix 1` sebagai uji terakhir.

## Tangga petunjuk (hanya untuk mentor)
Naik satu level hanya setelah mentee mencoba sendiri dan macet di temuan yang sama
dua kali. **Level 1 dan 2 boleh; level 3 atau 4 berarti gerbang 4 belum lulus
untuk temuan itu** (catat di `progress.md`). Jangan menyebut nama temuan.

| Area | Level 1 (pertanyaan penuntun) | Level 2 (arah) | Level 3 (hampir jawaban) |
|---|---|---|---|
| Uang dan data finance | "Apa yang tabel ini larang untuk kamu masukkan?" | "Hitung baris, hitung pasangan merchant dan periode yang berbeda. Lihat tipe kolom uang dan `sum` per periode." | "Tipe uang, baris kembar, ejaan status, tanpa constraint. Konversi tipe butuh `USING`." |
| Laporan lambat | "Di plan, kondisi muncul sebagai apa?" | "`Index Cond` atau `Filter`? Kolom index mana yang lebih dulu?" | "Fungsi pada kolom menutup index. Equality dulu, lalu range." |
| Dashboard kadaluarsa | "Bandingkan `rows=` dengan `actual rows`. Dari mana planner tahu?" | "`pg_class.reltuples`, `pg_stat_user_tables`, dan opsi tabel." | "Backfill status baru, autovacuum dimatikan, tanpa `ANALYZE`." |
| Ranking dan hierarki | "Apa yang dilakukan database pada dua nilai sama? Apa yang menghentikan rekursi?" | "Jalankan dengan `statement_timeout` pendek. Cari simpul yang jadi turunan dirinya." | "Fungsi ranking dan keputusan bisnis. Siklus: perbaiki data, `CYCLE`, `CHECK`." |
| Flash sale | "Apa yang menahan skrip QA sebelum pembelian dimulai? Siapa memegang apa?" | "`pg_stat_activity` dan `pg_locks`. Lalu: berapa perintah di `beli.sql`, dan di mana jaraknya?" | "Sesi `idle in transaction`, baca-hitung-tulis. Atomic `UPDATE`, `CHECK`, batalkan, jangan hapus." |
| Index | "Bandingkan ukuran semua index dengan ukuran tabel. Mana yang pernah dipakai?" | "`pg_stat_user_indexes`, `pg_index.indisvalid`, dan definisi tiap index. Ada yang menutupi yang lain?" | "Satu INVALID, satu tak terpakai, satu kembar, satu urutan kolom salah." |
