# Review hasil

Dijalankan pada folder `~/labs/spring/4-08` (laptop atau VPS). Semua perintah **hanya membaca**
kode, database, dan keluaran yang sudah kamu simpan. Keadaan akhir lab: tugas mandiri selesai
(langkah 6 sudah jalan), Break-it belum atau sudah dipulihkan. `pm` dari Persiapan harus
terdefinisi. `S=src/main/java/lab/idp/toko`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Lima kasus benar | `grep -cE 'orders=\+0 items=\+0 stok=\+0 audit=\+1' sesudah.txt` | `2` |
| Order tetap ada saat poin gagal | `grep '^poin-gagal' sesudah.txt` | `201`, `orders=+1`, `poin=+0` |
| Pesanan banyak terpisah | `grep '^banyak' sesudah.txt` | `200`, `orders=+1`, `items=+1`, `audit=+2` |
| Audit transaksi baru | `grep -c 'REQUIRES_NEW' $S/checkout/AuditLogService.java` | minimal `1` |
| Rollback untuk checked | `grep -rhE 'rollbackFor\|StokHabisException extends RuntimeException' $S/checkout \| wc -l \| tr -d ' '` | minimal `1` |
| Transaksi di service | `grep -rl '@Transactional' $S/web \| wc -l \| tr -d ' '` | `0` |
| Tanpa trik diri sendiri | `grep -rnE 'this\.checkout\(\|CheckoutService self' $S \| wc -l \| tr -d ' '` | `0` |
| Tanpa `catch` kosong | `grep -rnE 'catch \(.*\) *\{ *\}' $S \| wc -l \| tr -d ' '` | `0` |
| Tidak ada order kosong | `pm -tAc "SELECT count(*) FROM orders o WHERE NOT EXISTS (SELECT 1 FROM order_items i WHERE i.order_id = o.id)"` | `0` |
| Stok cocok dengan item baru | `pm -tAc "SELECT (500 - (SELECT sum(sisa) FROM stok)) - (SELECT coalesce(sum(quantity),0) FROM order_items WHERE order_id > 50)"` | `0` |
| Jejak tiap percobaan | `pm -tAc "SELECT count(*) FROM audit_log WHERE aksi = 'CHECKOUT_DICOBA'"` | `6` |
| Dokumen | `grep -cE '^## (Hasil\|Keputusan\|Biaya koneksi)' TRANSAKSI.md` | `3` |

Reviewer juga membaca kode dan bertanya: di mana transaksi `checkout` mulai dan berakhir; apa yang
terjadi pada poin kalau commit order gagal (dengan cara yang dipilih); berapa koneksi dipakai satu
request; dan kenapa audit tidak punya foreign key ke `orders`.
