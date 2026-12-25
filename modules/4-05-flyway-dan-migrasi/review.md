# Review hasil

Dijalankan pada folder `~/labs/spring/4-05` (laptop atau VPS). Semua perintah **hanya membaca**.
Keadaan akhir lab: tugas mandiri selesai, `export DB_NAME=idptoko`, Break-it belum atau sudah
dipulihkan. `pm` dan `riwayat` dari Persiapan harus terdefinisi. `M=src/main/resources/db/migration`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Lima versi berhasil | `pm -tAc "SELECT string_agg(version, ',' ORDER BY installed_rank), bool_and(success) FROM flyway_schema_history"` | `1,2,3,4,5\|t` |
| Nama berkas benar | `ls $M` | `V1__` sampai `V5__` dan satu `V5__...sql.conf` |
| Tiga tabel | `pm -tAc "SELECT count(*) FROM information_schema.tables WHERE table_name IN ('customers','orders','order_items')"` | `3` |
| Kolom telepon aditif | `pm -tAc "SELECT data_type, is_nullable FROM information_schema.columns WHERE table_name='customers' AND column_name='phone_number'"` | `character varying\|YES` |
| Backfill benar | `pm -tAc "SELECT count(*) FROM orders o WHERE o.total_amount <> (SELECT sum(quantity*unit_price) FROM order_items i WHERE i.order_id=o.id)"` | `0` |
| Index FK | `pm -tAc "SELECT count(*) FROM pg_indexes WHERE indexdef ~ '\((customer_id\|order_id)\)'"` | `2` atau lebih |
| Index email valid | `pm -tAc "SELECT indisvalid FROM pg_index WHERE indexrelid='idx_customers_email_lower'::regclass"` | `t` |
| Tidak ada index INVALID | `pm -tAc "SELECT count(*) FROM pg_index WHERE NOT indisvalid"` | `0` |
| `validate` dan tanpa saklar bahaya | `grep -rE 'ddl-auto=(update\|create)\|baseline-on-migrate=true\|clean-disabled=false\|out-of-order=true' src/main/resources` | Tidak ada baris |
| `ddl-auto=validate` | `grep -c 'ddl-auto=validate' src/main/resources/application.properties` | `1` |
| Insiden A tanpa mengedit riwayat | `diff db.git/migration/V2__tambah_telepon.sql $M/V2__tambah_telepon.sql && echo sama` | `sama` |
| `MIGRASI.md`: dua insiden | `grep -cE '^## Insiden' MIGRASI.md` | `2` |
| `MIGRASI.md`: aturan dan repair | `grep -ciE '^## Aturan tim\|repair' MIGRASI.md` | `2` atau lebih |
| Tidak ada proses milik lab | `pgrep -f '[l]ab.idp.toko.TokoApplication' \| wc -l \| tr -d ' '` | `0` |

Checksum boleh berbeda antar mentee, karena isi skripnya berbeda. Reviewer juga membaca `V3`:
`UPDATE`-nya harus punya syarat yang membuatnya aman diulang. Tanyakan kenapa `V5` hanya berisi
satu statement.
