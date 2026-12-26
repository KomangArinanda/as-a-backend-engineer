# Review hasil

Dijalankan pada folder `~/labs/spring/7-02` (laptop atau VPS). Semua perintah **hanya membaca**
kode, berkas, daftar topik, dan endpoint `GET`. Keadaan akhir lab: tugas mandiri selesai
(langkah 9 sudah jalan, `uji.sh` sepuluh `ok`), Break-it sudah dipulihkan, aplikasi lab
sedang jalan (`nyala`). `A`, `kc`, `partisi` dari Persiapan harus terdefinisi.
`S=src/main/java/lab/idp/checkout`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Empat strategi ada | `grep -cE 'case "(order\|customer\|customer-bucket\|null)"' $S/KunciPemilih.java` | `4` |
| Bucket dari `orderId` | `grep -c 'orderId()' $S/KunciPemilih.java` | minimal `2` |
| Tanpa key konstan | `grep -cE 'return "[A-Za-z]+";' $S/KunciPemilih.java` | `0` |
| Tanpa partitioner kustom | `grep -rl 'partitioner.class' src/main \| wc -l \| tr -d ' '` | `0` |
| Hitungan sama dengan rumus | `partisi o3 6` | `key=o3 murmur2=-348840609 partisi=5` |
| Topik lab bersih | `kc kafka-topics.sh --list --bootstrap-server kafka:9092 \| grep -cE '^(latihan\|lab\|hot\|urut)-'` | `0` |
| `order-events` tetap 3 partisi | `kc kafka-topics.sh --describe --topic order-events --bootstrap-server kafka:9092 \| head -1 \| grep -o 'PartitionCount: [0-9]*'` | `PartitionCount: 3` |
| `order-events` kosong | `kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic order-events \| awk -F: '{s+=$3} END {print s}'` | `0` |
| Berkas sabotase hilang | `ls KunciPemilih.java.asli 2>&1 \| grep -c 'No such'` | `1` |
| Dokumen | `grep -cE '^## (Pemetaan\|Distribusi\|Keputusan)' HASIL.md` | `3` |

Reviewer juga membaca `HASIL.md` dan `KunciPemilih.java`, lalu bertanya: kenapa `customer` miring
walau key-nya "wajar" secara bisnis; berapa key yang pindah saat 3 menjadi 6 dan kenapa tidak
semuanya; kenapa producer yang sedang jalan tidak langsung memakai partisi baru; urutan apa yang
hilang pada `customer-bucket`; dan bagaimana ia menghitung jumlah partisi untuk 600 event per detik.
