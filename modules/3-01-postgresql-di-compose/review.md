# Review hasil

Dijalankan pada folder `~/labs/db` (laptop atau VPS). Semua perintah hanya
membaca. `docker compose exec -T` dengan `SELECT` tidak mengubah data. Database
harus sedang jalan.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls compose.yaml .env.example .gitignore sql/schema.sql sql/seed.sql HASIL.md` | Keenam nama tercetak, tanpa `No such file` |
| Konfigurasi valid | `docker compose config -q && echo ok` | `ok` |
| Tidak ada password literal | `grep -n 'POSTGRES_PASSWORD' compose.yaml` | Nilainya `${POSTGRES_PASSWORD...}`, bukan teks sandi |
| `.env` tidak masuk git | `grep -c '^\.env$' .gitignore` | `1` |
| `.env.example` tanpa rahasia | `cat .env.example` | Kunci ada, `POSTGRES_PASSWORD=` kosong |
| Port hanya lokal | `docker compose port db 5432` | Diawali `127.0.0.1:` |
| Service sehat | `docker compose ps --format '{{.Service}} {{.Status}}'` | `db Up ... (healthy)` |
| Volume bernama | `docker compose config --volumes` | `dbdata` |
| Jumlah baris | `docker compose exec -T db psql -U idp -d idplab -At -c "SELECT count(*) FROM transactions"` | `2000000` |
| Distribusi status | `docker compose exec -T db psql -U idp -d idplab -At -c "SELECT status, round(100.0*count(*)/sum(count(*)) OVER (),1) FROM transactions GROUP BY 1 ORDER BY 1"` | COMPLETED sekitar 85, PENDING 8, FAILED 5, REFUNDED 2 (selisih di bawah 0,5) |
| Distribusi metode | sama, dengan `payment_method` | QRIS 35, VA_BCA 25, EWALLET 20, CARD 15, VA_MANDIRI 5 (selisih di bawah 0,5) |
| Rentang kolom | `docker compose exec -T db psql -U idp -d idplab -At -c "SELECT min(user_id), max(user_id), min(merchant_id), max(merchant_id) FROM transactions"` | `1\|50000\|1\|500` |
| Kode benar | `docker compose exec -T db psql -U idp -d idplab -At -c "SELECT count(*) FROM transactions WHERE trx_code <> 'TRX' \|\| lpad(id::text, 10, '0')"` | `0` |
| Semua NOT NULL | `docker compose exec -T db psql -U idp -d idplab -At -c "SELECT count(*) FROM information_schema.columns WHERE table_name='transactions' AND is_nullable='YES'"` | `0` |
| Hanya index PK | `docker compose exec -T db psql -U idp -d idplab -At -c "SELECT indexname FROM pg_indexes WHERE tablename='transactions'"` | `transactions_pkey` saja |
| `ANALYZE` sudah jalan | `docker compose exec -T db psql -U idp -d idplab -At -c "SELECT reltuples::bigint FROM pg_class WHERE relname='transactions'"` | `2000000` |
| Seed idempoten dan deterministik | `grep -ciE 'truncate' sql/seed.sql; grep -ci 'setseed' sql/seed.sql; grep -ci 'analyze' sql/seed.sql` | Tiga angka, masing-masing 1 atau lebih |
| Catatan ditulis | `wc -l HASIL.md` | 5 sampai 8 baris |

## Catatan untuk mentor
- Hitungan persen mentee bisa sedikit berbeda dari angka K4 karena urutan
  `random()` berbeda. Itu wajar. Yang tidak wajar: selisih di atas 0,5 poin
  (tanda `random()` dipanggil berkali-kali di `CASE`).
- `grep` hanya memeriksa bentuk. Buka `seed.sql` dan pastikan `TRUNCATE` ada
  di dalam transaksi yang sama dengan `INSERT`, dan `setseed` dipanggil sebelum
  `INSERT`. Tanya: "Kalau seed ini gagal di tengah, apa isi tabel sesudahnya?"
- Kalau ada repo git di `~/labs/db`, tambahkan: `git ls-files | grep -x '.env'`
  tidak boleh mengeluarkan apa pun.
- Baca `HASIL.md`: apakah penjelasan `down` vs `down -v` di kata sendiri dan
  benar (volume tetap vs hilang), bukan salinan dari modul.
