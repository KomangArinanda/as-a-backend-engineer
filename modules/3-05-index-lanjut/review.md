# Review hasil

Dijalankan pada folder `~/labs/db` (laptop atau VPS). Semua perintah hanya
membaca. Database harus sedang jalan, dan fungsi `pl` sudah didefinisikan (lihat
`index.md`). Angka waktu dan ukuran milik mentee berbeda-beda. Yang dinilai:
bentuk plan, penalaran, dan kondisi akhir database. Setelah lab, `transactions`
hanya boleh punya primary key.

## Catatan di `INDEX2.md`
| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas ada | `ls INDEX2.md` | `INDEX2.md` |
| Panjang catatan | `wc -l INDEX2.md` | 10 sampai 80 baris |
| Kepala tabel | `grep -c 'Skenario.*Solusi.*Trade-off' INDEX2.md` | `1` |
| Empat skenario | `for s in A B C D; do grep -c "^. *$s" INDEX2.md; done` | Empat angka, masing-masing 1 atau lebih |
| Plan dicatat | `grep -ci 'seq scan' INDEX2.md; grep -ci -e 'index only scan' -e 'index scan' -e 'bitmap' INDEX2.md` | Dua angka, masing-masing 1 atau lebih |
| Sargability | `grep -ci -e 'rentang' -e 'expression' -e 'sargable' INDEX2.md` | 1 atau lebih |
| Partial dan keyset | `grep -ci 'partial' INDEX2.md; grep -ci 'keyset' INDEX2.md` | Dua angka, masing-masing 1 atau lebih |
| Biaya tulis | `grep -ci -e 'hot' -e 'idx_scan' -e 'insert' INDEX2.md` | 1 atau lebih |
| Ukuran tercatat | `grep -c -e 'MB' -e 'kB' INDEX2.md` | 3 atau lebih |
| Ada rekomendasi | `grep -c '^Rekomendasi:' INDEX2.md` | `1` |

## Bukti di database
| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Data tidak rusak | `pl -At -c "SELECT count(*) FROM transactions"` | `2000000` |
| Distribusi utuh | `pl -At -c "SELECT count(*) FROM transactions WHERE status = 'PENDING'"` | `160022` (seed 3-01) |
| Hanya primary key | `pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"` | `transactions_pkey` saja |
| Daftar index di skema | `pl -c '\di+'` | Hanya `transactions_pkey` (kurang lebih 43 MB) |
| Statistik index bersih | `pl -At -c "SELECT indexrelname FROM pg_stat_user_indexes WHERE relname = 'transactions'"` | `transactions_pkey` saja |
| Tidak ada index tidak valid | `pl -At -c "SELECT count(*) FROM pg_index WHERE NOT indisvalid"` | `0` |
| Tabel bantu dihapus | `pl -At -c "SELECT to_regclass('public.trx_w') IS NULL, to_regclass('public.trx_copy') IS NULL, to_regclass('public.merchants') IS NULL"` | `t\|t\|t` |
| Hanya satu tabel di skema | `pl -At -c "SELECT count(*) FROM pg_tables WHERE schemaname = 'public'"` | `1` |
| Tidak ada foreign key sisa | `pl -At -c "SELECT count(*) FROM pg_constraint WHERE conrelid = 'transactions'::regclass AND contype = 'f'"` | `0` |
| Opsi tabel tidak diubah | `pl -At -c "SELECT reloptions IS NULL FROM pg_class WHERE relname = 'transactions'"` | `t` |
| Tidak ada transaksi menggantung | `pl -At -c "SELECT count(*) FROM pg_stat_activity WHERE datname = 'idplab' AND state LIKE 'idle in transaction%'"` | `0` |
| Ukuran tabel tidak membengkak | `pl -At -c "SELECT pg_size_pretty(pg_relation_size('transactions'))"` | Kurang lebih 200 MB (mesin lain bisa sedikit berbeda) |

## Catatan untuk mentor
- `grep` hanya memeriksa bentuk. Buka `INDEX2.md` dan minta mentee menunjuk plan
  untuk tiap baris. Tolak angka yang disalin dari modul.
- Skenario A: tiap baris harus menyebut **kenapa** index tidak dipakai (apa yang
  disimpan index vs apa yang dibandingkan query), dan bahwa hitungan baris
  sebelum dan sesudah sama. Tolak jawaban "tambah index".
- Skenario B: ia harus menyebut ukuran kedua pilihan (partial kurang lebih
  puluhan kali lebih kecil) dan bahwa kecepatannya hampir sama. Cek ia tahu
  `IN` dengan status lain dan generic plan tidak memakai partial index.
- Skenario C: cek tie-breaker `id`, arah `DESC`, bukti halaman keyset sama
  dengan halaman OFFSET, dan jawabannya soal apa yang hilang (lompat halaman).
  Untuk join, cek ia menyebut laporan total per wilayah tidak memakai index.
- Skenario D: cek ia mengukur dua kali, menyebut bahwa kolom `INCLUDE` ikut
  menggagalkan HOT, dan tidak membuang `PRIMARY KEY`/`UNIQUE` hanya karena
  `idx_scan` nol.
- Rekomendasi yang bagus menyebut harga (ukuran, tulis) dan satu kondisi yang
  mengubah keputusan. Kalau ada index sisa, jangan loloskan: 3-06 dan 3-07
  mulai dari kondisi hanya primary key.
