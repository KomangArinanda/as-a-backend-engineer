# Review hasil

Dijalankan pada folder `~/labs/spring/7-09` (laptop atau VPS). Semua perintah **hanya membaca** kode, berkas, tabel,
daftar topik, dan metadata. Keadaan akhir lab: tugas mandiri selesai (langkah 10 sudah jalan, `uji.sh` sepuluh `ok`) dan
Break-it sudah dipulihkan. `A`, `S`, `kc`, `pm` dari Persiapan harus terdefinisi. `C=src/main/resources/application.properties`.

| Poin | Perintah | Hasil yang diharapkan |
|---|---|---|
| Mode outbox tidak mengirim ke Kafka | `awk '/case "outbox"/,/matiBilaCrash/' $S/OrderService.java \| grep -cE 'kafka.send\|kirim\('` | `0` |
| Outbox ditulis dalam transaksi order | `grep -c 'outbox.tulis' $S/OrderService.java` | `1` |
| Poller menandai terkirim | `grep -c 'sent_at = now()' $S/OutboxPoller.java` | minimal `1` |
| Kirim sebelum tandai | `awk '/kafka.send/ {s=NR} /sent_at = now/ {t=NR} END {print (t > s)}' $S/OutboxPoller.java` | `1` |
| Poller memakai `SKIP LOCKED` | `grep -c 'SKIP LOCKED' $S/OutboxPoller.java` | minimal `1` |
| Ack sesudah service, tiga listener | `grep -c 'ack.acknowledge()' $S/SagaListeners.java` | `3` atau lebih (satu per listener, refund boleh listener tersendiri) |
| `processed_event` di tiap langkah saga | `grep -c 'baru(e' $S/SagaService.java` | `3` atau lebih (satu per langkah saga) |
| Kompensasi ada | `grep -c 'CANCELLED' $S/SagaService.java` | minimal `1` |
| Refund ada | `grep -c 'PaymentRefunded' $S/SagaService.java` | minimal `2` |
| Retensi hanya baris terkirim | `grep -c 'sent_at IS NOT NULL' $S/OutboxRetensi.java` | `1` |
| Berkas bantu utuh | `grep -c '@EnableScheduling' $S/Outbox.java` | `1` |
| Commit manual | `grep -cE '^[^#]*ack-mode=manual_immediate' $C` | `1` |
| Trusted packages bukan `*` | `grep -E 'trusted.packages' $C \| grep -c '\*'` | `0` |
| Tabel lab kosong | `pm -c "SELECT (SELECT count(*) FROM orders) + (SELECT count(*) FROM outbox) + (SELECT count(*) FROM processed_event)"` | `0` (kalau `15`, `uji.sh` meninggalkan baris outbox: bersihkan tabel lagi seperti langkah 10 lab) |
| Topik lab bersih | `kc kafka-topics.sh --list --bootstrap-server kafka:9092 \| grep -cE '^(lab\|uji)-'` | `0` |
| Grup lab bersih | `kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list \| grep -cE '^(g\|uji)-'` | `0` |
| Log tidak membengkak | `ls -l app.log 2>/dev/null \| awk '{print ($5 < 10000000)}'` | `1` (atau kosong kalau `app.log` sudah dihapus) |
| Dokumen | `grep -cE '^## (Dual-write\|Poller\|Urutan\|Saga)' HASIL.md` | `4` |

Reviewer juga membaca `HASIL.md`, `OutboxPoller`, dan `SagaService`, lalu bertanya: kenapa mode `langsung` dengan
`gagal=true` meninggalkan event tanpa order, dan kenapa mode `setelah` dengan `crash=true` meninggalkan order tanpa event;
kenapa baris outbox tidak boleh ditulis di transaksi terpisah; kenapa poller mengirim dulu baru menandai, dan apa
yang terjadi kalau urutannya dibalik; kenapa `--lab.gagal-tandai=1` menghasilkan dua event tetapi satu efek bisnis;
apa bedanya hasil `lock=tunggu` dengan `skip`, dan kenapa `tidak` menghasilkan lebih dari 300; kenapa kunci `id` baris
merusak urutan walau tabel berurutan; apa yang membuat order `c-habis` akhirnya `CANCELLED`, dan siapa yang mengubah
status `pembayaran`; kenapa saga tidak punya isolasi; kenapa satu baris racun menghentikan seluruh outbox.
