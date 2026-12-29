# Review hasil

Dijalankan di `~/labs/track10/10-04` sesudah tugas mandiri, sebelum Break-it.
Perintah hanya membaca. Dua baris terakhir butuh aplikasi menyala
(`export POOL=<jatah mentee>; nyala`).

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas ada | `ls HASIL.md Estimasi.java` | Keduanya tercetak |
| Rumus benar | `java Estimasi.java \| head -1` | `qps_rata=69 qps_puncak=208 kapasitas_dibutuhkan=298` |
| Byte hasil ukur dipakai | `grep -E 'double byte(PerPesanan\|BadanJawaban)' Estimasi.java` | angka hasil ukur mentee (acuan 91 dan 258) |
| Catatan lengkap | `grep -cE '^## (Estimasi\|Hasil uji\|Bottleneck\|Headroom)' HASIL.md` | `4` |
| Pool terbaca | `curl -s localhost:59040/actuator/metrics/hikaricp.connections.max` | `"value"` sama dengan jatah mentee |
| Tidak ada yang tertahan | `curl -s localhost:59040/actuator/metrics/hikaricp.connections.pending` | `"value":0.0` |

## Catatan untuk mentor
- Grep hanya petunjuk. Baca `HASIL.md`: bukti bottleneck harus berupa angka
  (koneksi aktif sama dengan ukuran pool, antrean lebih dari 0, throughput tidak
  naik saat serentak dinaikkan).
- Minta mentee menunjukkan satu baris hukum Little: throughput x latency kira-kira
  sama dengan `serentak`.
- Di `## Headroom`: pemakaian = puncak / kapasitas terukur, sebaiknya tidak lebih
  dari 70%.
