# Review hasil

Dijalankan pada `~/labs/track8/8-01` sesudah tugas mandiri selesai. Semua perintah **hanya membaca**
berkas yang sudah disimpan. `S=src/main/java/lab/idp/toko`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| ETag dan cache header | `grep '^awal' sesudah.txt` | `etag=ya cache-control=no-cache` |
| Revalidasi | `grep '^cocok' sesudah.txt` | `status=304 byte-body=0` |
| ETag mengikuti data | `grep '^ubah' sesudah.txt; grep '^etag-lama' sesudah.txt` | `etag=berubah`, `status=200` |
| Tidak basi | `grep '^katalog' sesudah.txt` | `harga=baru` |
| Jejak dua komponen | `grep -oE 'id=[0-9a-f]+\|^web[^\|]*\| [0-9a-f]+' jejak.txt \| grep -oE '[0-9a-f]{32}' \| sort \| uniq -c` | satu id dengan hitungan `2` |
| Fase TCP dan RTT | `grep '^tcp' fase-dekat.txt fase-jauh.txt` | jauh kurang lebih `0.05`, dekat jauh di bawahnya |
| Koneksi dipakai ulang | `grep '^tcp' fase-ulang.txt` | baris kedua `0.000000` |
| Tanpa nilai acak | `grep -cE 'currentTimeMillis\|nanoTime\|randomUUID' $S/ProdukController.java` | `0` |
| Laporan | `grep -cE '^## (Fase\|Jejak\|ETag)' LAPORAN.md` | `3` |

Reviewer juga membaca kode dan bertanya: dari apa `ETag` diturunkan, apakah aplikasi masih mengerjakan
sesuatu saat membalas `304`, dan fase mana yang hilang pada request kedua.
