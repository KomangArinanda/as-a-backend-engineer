# Review hasil

Dijalankan di `~/labs/track9/9-06` sesudah tugas mandiri, sebelum Break-it.
Perintah hanya membaca. `R=src/main/resources/application.properties`,
`J=src/main/java/lab/idp/kasir/LaporanService.java`. Dua baris terakhir butuh
aplikasi menyala (`nyala`).

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls HASIL.md $R $J` | Ketiganya tercetak |
| Batas tunggu diisi | `grep -c '^spring.datasource.hikari.connection-timeout=1000' $R` | `1` |
| Leak detection diisi | `grep -c '^spring.datasource.hikari.leak-detection-threshold=2000' $R` | `1` |
| Koneksi dikembalikan | `grep -A1 'try (' $J` | terlihat `Connection` di dalam `try (` |
| Catatan | `grep -cE '^## (Ukuran pool\|Leak\|Jatah)' HASIL.md` | `3` |
| Pool terbaca | `curl -s localhost:58960/actuator/metrics/hikaricp.connections.max` | `"value":10.0` |
| Tidak ada yang tertahan | `curl -s localhost:58960/actuator/metrics/hikaricp.connections.active` | `"value":0.0` |

## Catatan untuk mentor
- Grep hanya petunjuk. Bukti leak sudah hilang adalah langkah 3 yang diulang:
  12 kali `200` dan tidak ada peringatan.
- Di `## Ukuran pool`, minta penjelasan: `produk` naik karena koneksi hanya
  menunggu; `hitung` tidak naik karena CPU database yang menjadi batas.
- Di `## Jatah`, hitungan yang benar: (20 - 3 - 3) / 2 = 7 per instance.
