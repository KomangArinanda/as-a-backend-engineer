# Review hasil

Dijalankan pada folder `~/labs/spring/7-08` (laptop atau VPS). Semua perintah **hanya membaca** kode, berkas,
daftar topik dan group, dan metadata. Keadaan akhir lab: tugas mandiri selesai (`uji.sh` sepuluh `ok`), Break-it
sudah dipulihkan, dan aplikasi lab sudah dimatikan, topik dan group `lab-*` sudah dihapus (langkah 7). `A`,
`kc` dari Persiapan harus terdefinisi. `S=src/main/java/lab/idp/checkout`,
`C=src/main/resources/application.properties`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Endpoint metrik diekspos | `grep -cE '^management.endpoints.web.exposure.include=.*metrics' $C` | `1` |
| Pola log memuat id | `grep -E '^logging.pattern.level' $C \| grep -c 'correlationId.*traceId'` | `1` |
| `Jejak` terisi | `grep -c 'TODO(lab)' $S/Jejak.java` | `0` |
| Format `traceparent` W3C | `grep -c '"00-"' $S/Jejak.java` | minimal `1` |
| MDC dibersihkan di `Jejak` | `grep -c 'MDC.remove' $S/Jejak.java` | minimal `2` |
| Interceptor membersihkan sesudah record | `grep -A2 'afterRecord' $S/JejakInterceptor.java \| grep -c 'bersihkanMdc'` | `1` |
| Tidak ada sisa berkas Break-it | `find . -name '*.asli' -not -path './target/*' \| wc -l \| tr -d ' '` | `0` |
| `alert-lag.sh` membedakan tiga keadaan | `grep -cE 'exit [123]' alert-lag.sh` | minimal `3` |
| Galat tidak dibuang menjadi 0 | `sh alert-lag.sh grup-review-tidak-ada 50 2 1 > /dev/null 2>&1; echo $?` | `3` |
| `-` ditangani (bukan dijumlahkan 0) | `grep -c 'LOG-END\|\$5' alert-lag.sh` | minimal `1` |
| `order-events` tidak tersentuh | `kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic order-events 2>/dev/null \| awk -F: '{s+=$3} END {print s+0}'` | `0` |
| Topik lab bersih | `kc kafka-topics.sh --list --bootstrap-server kafka:9092 \| grep -cE '^(lab\|uji)-'` | `0` |
| Group lab bersih | `kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list \| grep -cE '^(pemroses\|hot\|met\|al\|jejak\|bi\|bi2\|uji-.*)$'` | `0` |
| Log tidak membengkak | `ls -l app.log consumer.log 2>/dev/null \| awk '{print ($5 < 10000000)}' \| sort -u` | `1` atau kosong (log sudah dibersihkan) |
| Dokumen | `grep -cE '^## (Lag\|Metrik\|Alert\|Jejak)' HASIL.md` | `4` |

Reviewer juga membaca `HASIL.md`, `alert-lag.sh`, dan `Jejak.java`, lalu bertanya: kenapa lag diukur dari offset
commit dan bukan dari yang sudah dibaca; kenapa satu partisi bisa tertinggal sementara total lag kecil; kenapa
`records.lag.max` tetap tinggi setelah consumer mengejar; kenapa consumer yang mati tidak menghasilkan alert
kalau alert hanya memakai metrik aplikasi; kenapa skrip tidak boleh mencetak `OK` ketika grup tidak
terbaca; kenapa `eventId` tidak bisa dipakai sebagai correlation id; dan kenapa MDC harus dibersihkan di thread
consumer yang dipakai ulang.
