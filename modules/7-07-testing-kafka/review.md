# Review hasil

Dijalankan pada folder `~/labs/spring/7-07` (laptop atau VPS). Semua perintah **hanya membaca** kode, berkas, dan daftar
container. Keadaan akhir lab: tugas mandiri selesai (langkah 10 sudah jalan, `uji.sh` semua `ok`) dan Break-it sudah dipulihkan.
`A` dari Persiapan harus terdefinisi. `S=src/main/java/lab/idp/checkout`, `T=src/test/java/lab/idp/checkout`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Tanpa `Thread.sleep` | `grep -rl 'Thread.sleep' $T \| wc -l` | `0` |
| Menunggu dengan Awaitility | `grep -rl 'Awaitility' $T \| wc -l` | minimal `2` |
| Sinyal selesai consumer | `grep -c 'terkomit(' $T/IdempotenTest.java $T/DlqTest.java` | tiap berkas minimal `2` |
| Broker Testcontainers lewat properti | `grep -c '^ *@DynamicPropertySource' $T/DasarTes.java` | `1` |
| `@ServiceConnection` hanya PostgreSQL | `grep -c '^ *@ServiceConnection' $T/DasarTes.java` | `1` |
| Tanpa port baku lab | `grep -rl '59092' $T src/test/resources \| wc -l` | `0` |
| Topik unik per tes | `grep -h 'topikBaru(' $T/*Test.java \| wc -l` | minimal `8` |
| Group unik per tes | `grep -h 'groupBaru()' $T/*Test.java \| wc -l` | minimal `6` |
| Tanpa `@DirtiesContext` | `grep -rl 'DirtiesContext' $T \| wc -l` | `0` |
| Mock hanya di tes unit | `grep -l 'mock(' $T/*.java \| grep -vc 'PemrosesEventTest\|ProduserControllerTest'` | `0` |
| Tes unit tanpa Spring | `grep -c 'SpringBootTest' $T/PemrosesEventTest.java` | `0` |
| Tes DLQ memeriksa `.DLQ` | `grep -l '\.DLQ' $T/*Test.java \| wc -l` | minimal `2` |
| Listener asli diuji | `grep -c '^ *@DynamicPropertySource' $T/ListenerAsliTest.java` | `1` |
| Retry topic diuji | `grep -c 'lab.retry=topik' $T/RetryTopicTest.java` | `1` |
| Kode produksi tidak berubah | `diff -rq $A/app $S \| grep -v CheckoutApplication \| wc -l` | `0` |
| Dedup tetap `unique` | `grep -c '^lab.dedup=unique' src/main/resources/application.properties` | `1` |
| Backoff tes pendek | `grep -h 'backoff-total-ms' $T/*Test.java \| grep -c '[0-9]\{3,4\}"'` | minimal `1` |
| Catatan lengkap | `grep -cE '^## (Level\|Broker\|Mutasi\|Celah)' CATATAN.md` | `4` |
| Berkas sementara bersih | `ls mvn.log diproses.txt *.asli 2>/dev/null \| wc -l` | `0` |
| Tanpa container sisa | `docker ps -a -q --filter label=org.testcontainers=true \| wc -l \| tr -d ' '` | `0` (tunggu kurang lebih 15 detik sesudah tes terakhir) |

Reviewer juga membaca `CATATAN.md` dan tes-tesmu, lalu bertanya: apa yang dibuktikan tes unit dan apa yang tidak; kenapa
sinyal selesai consumer adalah offset ter-commit, bukan baris di tabel; kenapa `@ServiceConnection` tidak cukup untuk broker;
angka apa yang membuatmu memilih Testcontainers atau `@EmbeddedKafka`; kenapa tes poison perlu urutan `[sehat, racun]`; apa
yang terjadi pada tes bila dua tes berbagi group; dan mutasi apa yang lolos di suite-mu dan tes apa yang kamu tambahkan.
