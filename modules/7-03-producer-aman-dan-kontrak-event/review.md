# Review hasil

Dijalankan pada folder `~/labs/spring/7-03` (laptop atau VPS). Semua perintah **hanya membaca**
kode, berkas, daftar topik, dan metadata. Keadaan akhir lab: tugas mandiri selesai (langkah 9 sudah
jalan, `uji.sh` tujuh `ok`), Break-it sudah dipulihkan, dan aplikasi lab sedang jalan (`nyala`).
`A`, `kc` dari Persiapan harus terdefinisi. `S=src/main/java/lab/idp/checkout`,
`C=src/main/resources/application.properties`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Serializer JSON di producer | `grep -c 'JacksonJsonSerializer' $C` | `1` |
| Consumer dibungkus ErrorHandlingDeserializer | `grep -cE '^[^#]*ErrorHandlingDeserializer' $C` | `1` |
| Tipe default tetap, header tipe diabaikan | `grep -cE 'json.value.default.type=lab.idp.checkout.EventEnvelope\|use.type.headers=false' $C` | `2` |
| Trusted packages bukan `*` | `grep -E 'trusted.packages' $C \| grep -c '\*'` | `0` |
| Producer bawaan (tanpa acks atau idempotence di berkas) | `grep -cE '^[^#]*(producer\.acks\|idempotence)' $C` | `0` |
| Aplikasi memakai `acks=all` dan idempotence | `grep -E '^\s+(acks\|enable.idempotence) =' app.log \| sort -u \| tr -d '\t\n'` | `acks = -1enable.idempotence = true` |
| `eventId` stabil, bukan acak | `grep -c 'randomUUID' $S/EventEnvelope.java` | `0` |
| Versi 2 dan 3 ada | `grep -cE 'currency' $S/EventEnvelope.java` | minimal `2` |
| Topik lab bersih | `kc kafka-topics.sh --list --bootstrap-server kafka:9092 \| grep -cE '^(latihan\|lab\|pp\|dobel)-'` | `0` |
| `order-events` tetap 3 partisi | `kc kafka-topics.sh --describe --topic order-events --bootstrap-server kafka:9092 \| head -1 \| grep -o 'PartitionCount: [0-9]*'` | `PartitionCount: 3` |
| `order-events` kosong | `kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic order-events \| awk -F: '{s+=$3} END {print s}'` | `0` |
| Log tidak membengkak | `ls -l app.log \| awk '{print ($5 < 10000000)}'` | `1` |
| Dokumen | `grep -cE '^## (Delivery\|Benchmark\|Kontrak)' HASIL.md` | `3` |

Reviewer juga membaca `HASIL.md` dan `application.properties`, lalu bertanya: kenapa `acks=0` melaporkan
sukses untuk record yang ditolak broker; kenapa `min.insync.replicas=2` pada node tunggal tidak membuktikan
apa-apa; kenapa idempotence tidak mencegah event ganda setelah restart aplikasi; apa yang naik dan apa
yang turun saat `linger.ms` dinaikkan; kenapa consumer berhenti pada pesan yang bukan JSON dan apa yang
mengubahnya; kenapa `trusted.packages=*` berbahaya; dan kenapa menambah field aman sedangkan mengubah
tipe tidak, beserta urutan deploy yang kamu pilih.
