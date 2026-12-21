# Review hasil

Dijalankan pada folder `~/labs/db` (laptop atau VPS). Semua perintah hanya
membaca. `docker compose exec -T` dengan `SELECT` tidak mengubah data. Database
harus sedang jalan, dan fungsi `pl` sudah didefinisikan (lihat `index.md`).
Angka waktu, hit, dan read milik mentee berbeda-beda. Yang dinilai: bentuk
plan dan penalaran.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls PROFIL.md sql/q1.sql sql/q2.sql sql/q3.sql` | Keempat nama tercetak, tanpa `No such file` |
| Query memakai BUFFERS | `grep -il 'buffers' sql/q1.sql sql/q2.sql sql/q3.sql \| wc -l` | `3` |
| Panjang catatan | `wc -l PROFIL.md` | 10 sampai 40 baris |
| Jenis scan tercatat | `grep -ci 'seq scan' PROFIL.md; grep -ci 'index scan' PROFIL.md` | Dua angka, masing-masing 1 atau lebih |
| Hit dan read tercatat | `grep -ci 'hit' PROFIL.md; grep -ci 'read' PROFIL.md` | Dua angka, masing-masing 1 atau lebih |
| Eksperimen statistik tercatat | `grep -ci 'analyze' PROFIL.md; grep -ci 'estimasi' PROFIL.md` | Dua angka, masing-masing 1 atau lebih |
| Ada kesimpulan | `grep -c '^Bottleneck:' PROFIL.md` | `1` |
| Data tidak rusak | `pl -At -c "SELECT count(*) FROM transactions"` | `2000000` |
| Tidak ada index tambahan | `pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename='transactions'"` | `transactions_pkey` saja |
| Salinan sudah dihapus | `pl -At -c "SELECT to_regclass('public.trx_copy') IS NULL"` | `t` |
| Statistik tabel ada | `pl -At -c "SELECT last_analyze IS NOT NULL OR last_autoanalyze IS NOT NULL FROM pg_stat_user_tables WHERE relname='transactions'"` | `t` |
| Estimasi baris wajar | `pl -At -c "SELECT reltuples::bigint FROM pg_class WHERE relname='transactions'"` | `2000000` |
| Ukuran tabel tidak membengkak | `pl -At -c "SELECT pg_size_pretty(pg_relation_size('transactions'))"` | Kurang lebih 200 MB (ukuran mesin lain bisa sedikit berbeda) |

## Catatan untuk mentor
- `grep` hanya memeriksa bentuk. Baca `PROFIL.md`: apakah estimasi dan
  kenyataan dikali `loops` (bukan `rows` mentah), dan apakah tiap angka masuk
  akal terhadap plan yang ia tempel (minta ia menunjukkan barisnya).
- Cek dingin vs hangat: mentee harus menunjuk bahwa total blok (`hit + read`)
  Q2 sama di dua jalan, hanya sumbernya berubah. Kalau ia hanya menyebut
  "lebih cepat", belum tuntas.
- Cek eksperimen statistik: estimasi sebelum `ANALYZE` harus jauh dari
  kenyataan (kurang lebih 1 vs ratusan ribu), sesudahnya mendekati. Kalau
  tidak terjadi, tanya apakah autovacuum untuk `trx_copy` sudah dimatikan.
- Kesimpulan `Bottleneck:` yang bagus menyebut persentase baris terbuang
  dan menyebut apa yang belum diketahui (frekuensi, beban nyata). Kalau
  mentee langsung bilang "tambah index", tanyakan: index di kolom apa, dan
  bagaimana kamu tahu itu cukup?
- Tolak jawaban yang menyalin angka dari modul. Angka mentee boleh beda.
