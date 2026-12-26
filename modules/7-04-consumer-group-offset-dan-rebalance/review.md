# Review hasil

Dijalankan pada folder `~/labs/spring/7-04` (laptop atau VPS). Semua perintah **hanya membaca**
kode, berkas, daftar topik, dan metadata. Keadaan akhir lab: tugas mandiri selesai (langkah 10 sudah
jalan, `uji.sh` delapan `ok`) dan Break-it sudah dipulihkan. `A`, `kc` dari Persiapan harus terdefinisi.
`S=src/main/java/lab/idp/checkout`, `C=src/main/resources/application.properties`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Ack setelah proses | `awk '/jejak.proses/ {p=NR} /ack.acknowledge\(\)/ {a=NR} END {print (a > p)}' $S/PemrosesPesanan.java` | `1` |
| Ack dijaga `ack != null` | `grep -c 'ack != null' $S/PemrosesPesanan.java` | minimal `2` |
| Mode manual | `grep -cE '^[^#]*ack-mode=manual_immediate' $C` | `1` |
| Tanpa auto-commit | `grep -cE '^[^#]*enable-auto-commit=true' $C` | `0` |
| Berhenti di antara record | `grep -cE '^[^#]*immediate-stop=true' $C` | `1` |
| Assignor cooperative | `grep -cE '^[^#]*CooperativeStickyAssignor' $C` | `1` |
| Alat uji tidak diubah | `grep -c 'halt(137)' $S/JejakLab.java` | `1` |
| Consumer 7-03 utuh | `grep -cE '^[^#]*ErrorHandlingDeserializer' $C` | `1` |
| Trusted packages bukan `*` | `grep -E 'trusted.packages' $C \| grep -c '\*'` | `0` |
| Topik lab bersih | `kc kafka-topics.sh --list --bootstrap-server kafka:9092 \| grep -cE '^(lab\|uji)-'` | `0` |
| Grup lab bersih | `kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list \| grep -cE '^(g\|uji)-'` | `0` |
| `order-events` tetap 3 partisi | `kc kafka-topics.sh --describe --topic order-events --bootstrap-server kafka:9092 \| head -1 \| grep -o 'PartitionCount: [0-9]*'` | `PartitionCount: 3` |
| `order-events` kosong | `kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic order-events \| awk -F: '{s+=$3} END {print s}'` | `0` |
| Log tidak membengkak | `ls -l app.log 2>/dev/null \| awk '{print ($5 < 10000000)}'` | `1` (atau kosong kalau `app.log` sudah dihapus) |
| Dokumen | `grep -cE '^## (Concurrency\|Commit\|Rebalance\|Timeout\|Shutdown)' HASIL.md` | `5` |

Reviewer juga membaca `HASIL.md` dan `application.properties`, lalu bertanya: kenapa `concurrency=5` tidak lebih
cepat dari 3 pada tiga partisi; berapa ganda dan hilang untuk tiap mode ack dan kenapa `RECORD` dan `BATCH`
berbeda; kenapa ack sebelum proses menghilangkan satu record tanpa error; apa beda `revoked` dan `lost` dan apa
yang dilepas consumer pertama pada eager dan cooperative; kenapa heartbeat tidak mencegah consumer yang lambat
dikeluarkan; berapa `max.poll.records` yang kamu pilih untuk gateway 3 detik dan kenapa; kenapa `SIGTERM` bawaan
menunggu batch dan apa yang diubah `immediate-stop`; dan kenapa `kill -9` menunda pemindahan partisi.
