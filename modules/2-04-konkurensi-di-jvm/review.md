# Review hasil

Dijalankan pada folder `~/labs/jvm-lab` (laptop atau VPS). Perintah pemeriksaan
hanya membaca. Baris yang menjalankan program lab aman dan tidak mengubah apa
pun di luar folder itu.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Tidak ada thread manual | `grep -c 'new Thread(' StokService.java` | `0` |
| Pool terukur dan berbatas | `grep -E 'ThreadPoolExecutor\|ArrayBlockingQueue' StokService.java` | Ada keduanya. Tidak ada `LinkedBlockingQueue` tanpa kapasitas |
| Kebijakan saat penuh | `grep -c 'CallerRunsPolicy' StokService.java` | `1` atau lebih |
| Cek-ubah atomik | `grep -E 'compareAndSet\|synchronized\|AtomicInteger' StokService.java` | Minimal satu baris |
| ThreadLocal dibersihkan | `grep -n 'remove()' StokService.java` | Ada, di dalam blok `finally` (cek isi berkas) |
| Timeout dan fallback | `grep -E 'orTimeout\|completeOnTimeout\|exceptionally\|\.get\(.*(MILLISECONDS\|SECONDS)' StokService.java` | Minimal satu baris (timeout lewat `get` dengan batas waktu juga sah) |
| Hasil benar | `java StokService.java \| tail -1` | `berhasil=100 gagal=400 stok=0 fallback=<angka>` |
| Konsisten antar jalan | `for i in 1 2 3 4 5; do java StokService.java \| tail -1 \| cut -d' ' -f1-3; done` | Lima baris identik: `berhasil=100 gagal=400 stok=0` |
| Catatan ditulis | `wc -l NOTES.md` | Sekitar 5 baris atau lebih |

## Catatan untuk mentor
- Poin "ThreadLocal dibersihkan" tidak bisa dipastikan hanya dengan `grep`.
  Buka berkas dan lihat apakah `remove()` ada di `finally`.
- Hasil kelima jalan harus identik. Satu saja berbeda berarti masih ada race.
- Jangan loloskan kalau antrean tanpa batas dipakai, walau hasilnya benar.
- Langkah 7 (virtual thread) [S]: kalau tidak dikerjakan, catat sebagai utang.
