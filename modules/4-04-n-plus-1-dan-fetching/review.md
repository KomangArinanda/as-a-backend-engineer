# Review hasil

Dijalankan pada folder `~/labs/spring/4-04` (laptop atau VPS). Perintah pemeriksaan hanya
membaca. Blok "Jalankan" menjalankan `LabRunner` sekali (hanya membaca data). Keadaan akhir
lab: tugas mandiri selesai, data kecil (`reseed`), Break-it belum atau sudah dipulihkan.
`jalan`, `lari`, dan `pm` dari Persiapan harus terdefinisi.

## Jalankan (sekali, sebelum tabel)
  ```
  cd ~/labs/spring/4-04
  ./mvnw -q -DskipTests compile
  lari --latihan=lab > lab.log
  grep '^>>' lab.log
  ```

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls FETCH.md sebelum.txt sesudah.txt src/main/java/lab/idp/toko/{OrderRepository,OrderService}.java src/main/java/lab/idp/toko/latihan/{Ukur,LabRunner}.java` | Tujuh nama, tanpa `No such file` |
| `LabRunner` tidak diubah | `diff $REPO/modules/4-04-n-plus-1-dan-fetching/aset/lab/LabRunner.java src/main/java/lab/idp/toko/latihan/LabRunner.java && echo sama` | `sama` |
| S1: satu query | (`>> S1` dari blok Jalankan) | `SQL=1 \| entity=225`, `baris=50 item=125` |
| S2: satu query | (`>> S2`) | `SQL=1 \| entity=72`, `baris=16 item=40` |
| S3: query sedikit | (`>> S3`) | `SQL=` paling besar `4`, `entity=45`, `baris=10 item=25 pertama=ORD-00011/Pelanggan 11` |
| S4: proyeksi | (`>> S4`) | `SQL=1 \| entity=0`, `baris=50 total=4768000` |
| Paging di SQL | `grep -c 'HHH90003004' lab.log` | `0` |
| Tanpa EAGER | `grep -rc 'FetchType.EAGER' src/main/java \| grep -v ':0$'` | Tidak ada baris |
| Tanpa jalan pintas | `grep -rE 'open-in-view\|ddl-auto=(update\|create)\|cache' src/main/resources` | Tidak ada baris |
| Ukuran awal tercatat | `grep -c '^>> S' sebelum.txt` | `4` |
| Baseline memang boros | `grep -o 'SQL=[0-9]*' sebelum.txt \| tr '\n' ' '` | `SQL=101 SQL=33 SQL=22 SQL=51` |
| FETCH.md: tabel | `grep -cE '^\|' FETCH.md` | `6` atau lebih |
| FETCH.md: pilihan disebut | `grep -ciE 'join fetch\|entitygraph\|batch\|dua langkah\|proyeksi' FETCH.md` | `3` atau lebih |
| Data kembali ke seed | `pm -tAc "SELECT (SELECT count(*) FROM orders), (SELECT count(*) FROM order_items)"` | `50\|125` |
| Tidak ada proses milik lab | `pgrep -f '[l]ab.idp.toko.TokoApplication' \| wc -l \| tr -d ' '` | `0` |

Jumlah `SQL=` deterministik pada data seed, jadi boleh persis. Uji halaman pada data besar
dilakukan mentee di langkah 5 (`besar` mengubah data, jadi tidak diulang di sini). Kalau
reviewer ragu, minta mentee menjalankannya lagi.
