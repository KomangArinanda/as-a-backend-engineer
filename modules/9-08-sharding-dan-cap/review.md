# Review hasil

Dijalankan di `~/labs/track9/9-08` sesudah tugas mandiri, sebelum Break-it.
Perintah hanya membaca. `D=src/main/java/lab/idp/toko`.
Baris `curl` butuh aplikasi menyala (`nyala`) dan simulasi sudah dijalankan mentee.

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls HASIL.md $D/ShardRouter.java` | keduanya tercetak |
| Router memakai kunci | `grep -cE 'kunci.*jumlahShard\|floorMod' $D/ShardRouter.java` | minimal `1` |
| Kedua shard terisi | `curl -s localhost:58980/api/sebaran` | `500` dan `500` |
| Baca satu shard | `curl -s localhost:58980/api/pembeli/7` | `"jumlah":5`, satu nomor shard |
| Total lintas shard | `curl -s localhost:58980/api/toko/1/total` | `8000000` |
| Replikasi promo | `q0 -Atc "select application_name, state, sync_state from pg_stat_replication"` | `salinan`, `streaming`, `async` |
| Catatan | `grep -cE '^## (Pembagian\|Bukti\|Risiko)' HASIL.md` | `3` |

## Catatan untuk mentor
- Grep hanya petunjuk. Bukti utama adalah jawaban aplikasi.
- Bila mentee sudah menambah pesanan sendiri, angka pada baris `sebaran` dan total
  berubah. Minta ia menjalankan simulasi ulang.
