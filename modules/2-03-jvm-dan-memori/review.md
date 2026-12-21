# Review hasil

Dijalankan pada folder `~/labs/jvm-lab` (laptop atau VPS). Perintah pemeriksaan
hanya membaca. Baris yang menjalankan program lab aman dan tidak mengubah apa
pun di luar folder itu.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Bukti crash tersimpan | `ls dumps/*.hprof` | Minimal satu berkas `.hprof` |
| Cache berbatas | `grep -n 'removeEldestEntry' Layanan.java` | Ada, dengan batas 1000 |
| ThreadLocal dibersihkan | `grep -n 'remove()' Layanan.java` | Ada, di dalam blok `finally` (cek isi berkas) |
| Tidak mengakali heap | `grep -c 'Xmx' Layanan.java` | `0` (batas heap hanya lewat perintah, bukan di kode) |
| Hasil benar | `java -Xmx64m Layanan.java \| tail -1` | `selesai request=4000 cache=1000` |
| Log GC dihasilkan | `java -Xmx64m -Xlog:gc:file=gc.log Layanan.java > /dev/null; wc -l gc.log` | Lebih dari 0 baris |
| Catatan ditulis | `wc -l NOTES.md` | Sekitar 5 baris atau lebih |

## Catatan untuk mentor
- Poin "ThreadLocal dibersihkan" tidak bisa dipastikan hanya dengan `grep`.
  Buka berkas dan lihat apakah `remove()` ada di `finally`.
- Tanya lisan: "Area memori mana yang habis, dan siapa GC root-nya?" Kalau
  jawabannya "memori kurang", belum lolos.
- Jangan loloskan kalau `-Xmx` dinaikkan untuk membuatnya lolos.
