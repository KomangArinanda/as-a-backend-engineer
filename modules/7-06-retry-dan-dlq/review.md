# Review hasil

Dijalankan pada folder `~/labs/spring/7-06` (laptop atau VPS). Semua perintah **hanya membaca** kode, berkas, tabel,
daftar topik, dan metadata. Keadaan akhir lab: tugas mandiri selesai (langkah 10 sudah jalan, `uji.sh` semua `ok`)
dan Break-it sudah dipulihkan. `A`, `kc`, `pe` dari Persiapan harus terdefinisi.
`S=src/main/java/lab/idp/checkout`, `C=src/main/resources/application.properties`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Backoff eksponensial | `grep -c 'ExponentialBackOff' $S/KonfigurasiError.java` | minimal `1` |
| Backoff punya batas | `grep -cE 'setMaxElapsedTime\|setMaxAttempts' $S/KonfigurasiError.java` | minimal `1` |
| Kelas not-retryable | `grep -c 'addNotRetryableExceptions' $S/KonfigurasiError.java` | minimal `1` |
| Offset record yang dipindahkan ter-commit | `grep -c 'setCommitRecovered(true)' $S/KonfigurasiError.java` | `1` |
| Recoverer ke `.DLQ` | `grep -cE 'DeadLetterPublishingRecoverer\|\.DLQ' $S/KonfigurasiError.java` | minimal `2` |
| Nilai `byte[]` tidak diubah | `grep -c 'byte\[\]' $S/KonfigurasiError.java` | minimal `1` |
| Retry topic | `grep -c '^ *@RetryableTopic' $S/PemrosesPesananRetry.java` | `1` |
| Handler DLT | `grep -c '^ *@DltHandler' $S/PemrosesPesananRetry.java` | `1` |
| Sufiks DLQ di retry topic | `grep -c 'dltTopicSuffix = ".DLQ"' $S/PemrosesPesananRetry.java` | `1` |
| Ack hanya di listener | `grep -c 'acknowledge' $S/PemrosesEvent.java` | `0` |
| Tanpa Redis | `cat pom.xml $C \| grep -ci 'redis'` | `0` |
| Alat uji tidak diubah | `grep -c 'halt(137)' $S/JejakLab.java` | `1` |
| Consumer 7-03 utuh | `grep -cE '^[^#]*ErrorHandlingDeserializer' $C` | `1` |
| Trusted packages bukan `*` | `grep -E 'trusted.packages' $C \| grep -c '\*'` | `0` |
| Tabel lab bersih | `pe -At -c "SELECT (SELECT count(*) FROM fulfillment) + (SELECT count(*) FROM processed_event)"` | `0` |
| `PRIMARY KEY` dedup utuh | `pe -At -c "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conrelid = 'processed_event'::regclass AND contype = 'p'"` | `PRIMARY KEY (consumer_group, event_id)` |
| Topik lab bersih | `kc kafka-topics.sh --list --bootstrap-server kafka:9092 \| grep -cE '^(lab\|uji)-'` | `0` |
| Grup lab bersih | `kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list \| grep -cE '^(g\|uji)-'` | `0` |
| `order-events` tidak tersentuh | `kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic order-events \| awk -F: '{s+=$3} END {print s+0}'` | `0` |
| Log tidak membengkak | `ls -l app.log 2>/dev/null \| awk '{print ($5 < 10000000)}'` | `1` (atau kosong kalau `app.log` sudah dihapus) |
| Dokumen | `grep -cE '^## (Bawaan\|Backoff\|DLQ\|Retry topic\|Replay)' HASIL.md` | `5` |
| Runbook | `grep -ciE 'redrive' RUNBOOK.md` | minimal `1` |

Reviewer juga membaca `HASIL.md`, `RUNBOOK.md`, `KonfigurasiError`, dan `PemrosesPesananRetry`, lalu bertanya: dari mana
lima detik retry bawaan dan bagaimana kamu membuktikannya; apa yang terjadi pada record sehat di belakang poison dengan
backoff 1, 2, 4 detik; exception mana yang tidak layak diulang dan kenapa; kenapa DLQ harus punya partisi minimal sama
dengan asal dan apa yang terjadi kalau tidak; kenapa record gagal deserialisasi rusak di DLQ kalau memakai satu
template dan apa perbaikannya; apa yang terjadi pada offset record terakhir tanpa `setCommitRecovered(true)`; apa harga
`@RetryableTopic` dibanding blocking retry; kapan kamu tidak boleh redrive; dan kenapa redrive dua kali tidak
menggandakan efek.
