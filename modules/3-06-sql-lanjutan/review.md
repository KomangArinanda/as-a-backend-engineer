# Review hasil

Dijalankan pada folder `~/labs/db` (laptop atau VPS). Semua perintah hanya
membaca: `SELECT` dan `EXPLAIN`. Database harus sedang jalan, dan fungsi `pl`
sudah didefinisikan (lihat `index.md`). Angka waktu milik mentee berbeda-beda.
Yang dinilai: hasil query benar, penalaran di `SQL.md`, dan kondisi akhir
database. Angka yang tertulis berlaku untuk seed 3-01 yang sama persis.

## Persiapan review (sekali per terminal)

Fungsi ini membungkus query dari berkas mentee, lalu membandingkannya dengan
hitungan pembanding yang ditulis dengan cara lain.
```
cd ~/labs/db
bungkus() { sed -e '$ s/;[[:space:]]*$//' "$1"; }
q1() { pl -At -c "WITH m AS ($(bungkus sql/t1.sql)), r AS (SELECT p.payment_method, t.user_id, t.total_spent FROM (SELECT DISTINCT payment_method FROM transactions) p CROSS JOIN LATERAL (SELECT user_id, sum(amount) AS total_spent FROM transactions WHERE status = 'COMPLETED' AND payment_method = p.payment_method GROUP BY user_id ORDER BY 2 DESC, 1 LIMIT 3) t) SELECT (SELECT count(*) FROM m), (SELECT count(*) FROM (SELECT payment_method, user_id, total_spent FROM m EXCEPT SELECT * FROM r) a), (SELECT count(*) FROM (SELECT * FROM r EXCEPT SELECT payment_method, user_id, total_spent FROM m) b)"; }
q2() { pl -At -c "WITH m(id, depth) AS ($(bungkus sql/t2.sql)) SELECT count(*), max(depth), count(*) FILTER (WHERE depth = 1), (SELECT string_agg(id::text, ',') FROM (SELECT id FROM m LIMIT 7) f) FROM m"; }
q2b() { pl -At -c "WITH m(id, depth) AS ($(bungkus sql/t2.sql)), o AS (SELECT id, row_number() OVER () AS rn FROM m) SELECT count(*) FROM o JOIN categories c USING (id) JOIN o p ON p.id = c.parent_id WHERE p.rn > o.rn"; }
q3() { pl -At -c "WITH m AS ($(bungkus sql/t3.sql)) SELECT count(*), count(DISTINCT user_id), count(*) FILTER (WHERE selisih IS NULL), (SELECT count(*) FROM (SELECT user_id, max(running_total) AS mx, sum(amount) AS s FROM m GROUP BY 1) q WHERE mx <> s), sum(selisih) FROM m"; }
q3b() { pl -At -c "WITH m AS ($(bungkus sql/t3.sql)), a AS (SELECT user_id, array_agg(amount ORDER BY created_at) AS am, array_agg(ma3 ORDER BY created_at) AS ma FROM m GROUP BY 1), x AS (SELECT ma[i] AS got, round((SELECT avg(v) FROM unnest(am[greatest(1, i - 2):i]) v), 2) AS want FROM a, generate_subscripts(am, 1) i) SELECT count(*), count(*) FILTER (WHERE got <> want) FROM x"; }
```

## Catatan di `SQL.md` dan berkas query
| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas ada | `ls SQL.md sql/t1.sql sql/t2.sql sql/t3.sql` | Keempat nama tercetak, tanpa `No such file` |
| Panjang catatan | `wc -l SQL.md` | 8 sampai 60 baris |
| Tiga tugas tercatat | `for n in 1 2 3; do grep -c "t$n.sql" SQL.md; done` | Tiga angka, masing-masing 1 atau lebih |
| Alat disebut | `grep -ciE 'window\|cte\|recursive\|lateral' SQL.md` | 3 atau lebih |
| Keputusan nilai seri | `grep -ciE 'seri\|tie' SQL.md` | 1 atau lebih |
| Proteksi siklus | `grep -ciE 'cycle\|siklus\|<> *all' SQL.md sql/t2.sql` | Dua angka, masing-masing 1 atau lebih |
| Frame eksplisit | `grep -ciE 'rows (between\|unbounded)' sql/t3.sql` | 1 atau lebih |
| Ranking di CTE bukan WHERE | `grep -ciE 'dense_rank\|rank\|row_number' sql/t1.sql` | 1 atau lebih |
| Pohon rekursif | `grep -ci 'recursive' sql/t2.sql` | 1 atau lebih |

## Hasil query mentee
| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Tugas 1 cocok dengan pembanding | `q1` | `15\|0\|0` (jumlah baris, selisih dua arah) |
| Tugas 2 jumlah dan bentuk | `q2` | `85\|4\|5\|1,6,26,66,27,7,28` |
| Tugas 2 induk sebelum anak | `q2b` | `0` |
| Tugas 3 bentuk dan total | `q3` | `33971\|1000\|1000\|0\|23029764.48` |
| Tugas 3 moving average benar | `q3b` | `33971\|0` |
| Turunan `Elektronik` | `pl -At -c "WITH RECURSIVE t AS (SELECT id FROM categories WHERE id = 1 UNION ALL SELECT c.id FROM categories c JOIN t ON c.parent_id = t.id) SELECT count(*) - 1 FROM t"` | `16` |

## Bukti di database
| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Data tidak rusak | `pl -At -c "SELECT count(*) FROM transactions"` | `2000000` |
| Hanya primary key | `pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"` | `transactions_pkey` saja |
| Tidak ada index tidak valid | `pl -At -c "SELECT count(*) FROM pg_index WHERE NOT indisvalid"` | `0` |
| Tabel categories | `pl -At -c "SELECT count(*), count(*) FILTER (WHERE parent_id IS NULL), max(id) FROM categories"` | `85\|5\|85` |
| Tidak ada siklus | `pl -At -c "WITH RECURSIVE naik AS (SELECT id AS mulai, id AS cur FROM categories UNION ALL SELECT n.mulai, c.parent_id FROM naik n JOIN categories c ON c.id = n.cur WHERE c.parent_id IS NOT NULL) CYCLE cur SET is_cycle USING jejak SELECT count(*) FROM naik WHERE is_cycle"` | `0` |
| Tabel sisa dihapus | `pl -At -c "SELECT to_regclass('public.categories_rusak') IS NULL, to_regclass('public.kel') IS NULL, to_regclass('public.v_refunded') IS NULL"` | `t\|t\|t` |
| Hanya dua tabel di skema | `pl -At -c "SELECT string_agg(tablename, ',' ORDER BY tablename) FROM pg_tables WHERE schemaname = 'public'"` | `categories,transactions` |
| Tidak ada view sisa | `pl -At -c "SELECT count(*) FROM pg_views WHERE schemaname = 'public'"` | `0` |
| Opsi tabel tidak diubah | `pl -At -c "SELECT reloptions IS NULL FROM pg_class WHERE relname = 'transactions'"` | `t` |
| Tidak ada transaksi menggantung | `pl -At -c "SELECT count(*) FROM pg_stat_activity WHERE datname = 'idplab' AND state LIKE 'idle in transaction%'"` | `0` |

## Catatan untuk mentor
- `grep` hanya memeriksa bentuk. Buka `SQL.md` dan minta mentee menunjuk
  baris query untuk tiap klaim. Tolak "window lebih modern" sebagai alasan
  memilih alat: alasannya harus soal kebutuhan (baris asal tetap ada, urutan
  dalam kelompok, grup sedikit atau banyak).
- Tugas 1: tanya "kalau tiga user seri di peringkat 3, berapa baris yang
  keluar dari query-mu, dan siapa yang memutuskan?" Jawaban bagus menyebut
  keputusan bisnis dan fungsi yang sesuai, bukan `LIMIT`.
- Tugas 2: proteksi siklus harus ada walau data bersih. Tanya "apa yang
  terjadi kalau besok ada yang membuat `parent_id` berputar?" Periksa
  indentasi menurut `depth`.
- Tugas 3: cek frame ditulis eksplisit (`ROWS`), `id` sebagai pembeda urutan,
  dan penjelasan skala: window atas seluruh tabel mengurutkan jutaan baris
  (`Sort Method: external merge`), jadi laporan nyata menyaring dulu.
- `q1` dan `q3` membaca ulang `transactions` beberapa kali: butuh beberapa
  detik, itu normal.
