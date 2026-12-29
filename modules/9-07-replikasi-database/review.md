# Review hasil

Dijalankan di `~/labs/track9/9-07` sesudah tugas mandiri, sebelum Break-it.
Perintah hanya membaca. `J=src/main/java/lab/idp/toko/PesananRepository.java`.
Baris `curl` butuh aplikasi menyala (`nyala`).

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls HASIL.md $J` | keduanya tercetak |
| Dua baca ke replica | `grep -c 'JdbcTemplate jdbc = replica;' $J` | `2` |
| Tulis tetap ke primary | `grep -c 'return primary.queryForObject' $J` | `1` |
| Replica mengikuti | `pp -Atc "select application_name, state from pg_stat_replication"` | `replica1` dan `streaming` |
| Replica hanya baca | `pr -Atc "select pg_is_in_recovery()"` | `t` |
| Jawaban dari replica | `curl -s localhost:58970/api/menu` | memuat `"dari":"replica"` |
| Catatan | `grep -cE '^## (Pembagian\|Bukti\|Risiko)' HASIL.md` | `3` |

## Catatan untuk mentor
- Grep hanya petunjuk. Bukti utama adalah field `dari` pada jawaban.
- Di `## Risiko`, mentee perlu menyebut pesanan yang baru dibuat bisa belum ada
  di replica. Bila belum menyebutnya, jangan dikoreksi dulu: Break-it skenario 1
  akan memperlihatkannya.
