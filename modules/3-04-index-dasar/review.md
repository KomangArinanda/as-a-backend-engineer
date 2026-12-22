# Review hasil

Dijalankan pada folder `~/labs/db` (laptop atau VPS). Semua perintah hanya
membaca. Database harus sedang jalan, dan fungsi `pl` sudah didefinisikan (lihat
`index.md`). Angka waktu, buffers, dan ukuran milik mentee berbeda-beda. Yang
dinilai: bentuk plan, penalaran, dan kondisi akhir database. Setelah lab,
`transactions` hanya boleh punya primary key.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls INDEX.md sql/l1.sql sql/l2.sql sql/l3.sql` | Keempat nama tercetak, tanpa `No such file` |
| Batas waktu tetap | `grep -l 'gset' sql/l1.sql sql/l2.sql sql/l3.sql \| wc -l` | `3` |
| Query memakai BUFFERS | `grep -il 'buffers' sql/l1.sql sql/l2.sql sql/l3.sql \| wc -l` | `3` |
| Panjang catatan | `wc -l INDEX.md` | 15 sampai 80 baris |
| Plan tercatat | `grep -ci 'seq scan' INDEX.md; grep -ci 'bitmap' INDEX.md; grep -ci 'index only scan' INDEX.md` | Tiga angka, masing-masing 1 atau lebih |
| Heap Fetches dan skip scan | `grep -ci 'heap fetches' INDEX.md; grep -ciE 'skip scan\|index searches' INDEX.md` | Dua angka, masing-masing 1 atau lebih |
| Ukuran index tercatat | `grep -c 'MB' INDEX.md` | 3 atau lebih |
| Ada rekomendasi | `grep -c '^Rekomendasi:' INDEX.md` | `1` |
| Data tidak rusak | `pl -At -c "SELECT count(*) FROM transactions"` | `2000000` |
| Hitungan laporan deterministik | `pl -At -c "SELECT count(*) FROM transactions WHERE status = 'COMPLETED' AND created_at >= (SELECT max(created_at) - interval '7 days' FROM transactions)"` | Kurang lebih 132 ribu (`132469` di seed contoh) |
| Hanya primary key | `pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"` | `transactions_pkey` saja |
| Daftar index di skema | `pl -c '\di+'` | Hanya `transactions_pkey` (kurang lebih 43 MB) |
| Statistik index bersih | `pl -At -c "SELECT indexrelname FROM pg_stat_user_indexes WHERE relname = 'transactions'"` | `transactions_pkey` saja |
| Tidak ada index tidak valid | `pl -At -c "SELECT count(*) FROM pg_index WHERE NOT indisvalid"` | `0` |
| Tabel bantu dihapus | `pl -At -c "SELECT to_regclass('public.trx_w') IS NULL, to_regclass('public.trx_copy') IS NULL"` | `t\|t` |
| VACUUM pernah jalan | `pl -At -c "SELECT last_vacuum IS NOT NULL OR last_autovacuum IS NOT NULL FROM pg_stat_user_tables WHERE relname = 'transactions'"` | `t` |
| Ukuran tabel tidak membengkak | `pl -At -c "SELECT pg_size_pretty(pg_relation_size('transactions'))"` | Kurang lebih 200 MB (mesin lain bisa sedikit berbeda) |

## Catatan untuk mentor
- `grep` hanya memeriksa bentuk. Buka `INDEX.md` dan minta mentee menunjuk plan
  yang ia tempel untuk tiap klaim. Tolak angka yang disalin dari modul.
- Cek penalaran sapuan rentang: mentee harus menyebut persen baris (bukan
  hanya "rentang besar") dan bahwa titik pindah ke `Seq Scan` bergantung pada
  mesin. Cek skip scan: ia harus menyebut `Index Searches` dan membedakan
  kolom pertama berkardinalitas rendah (`status`) dari tinggi (`user_id`).
- Cek urutan covering: terima hasil apa pun yang ia ukur, asal ada angka dan
  ukuran kedua urutan, dan penjelasan kenapa selisihnya kecil atau besar.
- Rekomendasi yang bagus menyebut harga (ukuran, tulis) dan satu kondisi yang
  mengubah keputusan. Kalau mentee langsung menulis "satu index untuk semua",
  tanyakan bukti dari langkah 6.
- Kalau `INDEX.md` lolos tetapi ada index sisa, jangan loloskan: 3-05 mulai
  dari kondisi hanya primary key.
