# Review hasil

Dijalankan pada folder `~/labs/spring/7-05` (laptop atau VPS). Semua perintah **hanya membaca** kode, berkas, tabel,
daftar topik, dan metadata. Keadaan akhir lab: tugas mandiri selesai (langkah 10 sudah jalan, `uji.sh` sembilan `ok`)
dan Break-it sudah dipulihkan. `A`, `kc`, `pe` dari Persiapan harus terdefinisi.
`S=src/main/java/lab/idp/checkout`, `C=src/main/resources/application.properties`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Penjaga `ON CONFLICT` | `grep -c 'ON CONFLICT (consumer_group, event_id) DO NOTHING' $S/DedupRepo.java` | minimal `1` |
| Jumlah baris menentukan | `grep -c 'catatJikaBaru' $S/PemrosesEvent.java` | minimal `1` |
| Satu transaksi | `grep -B1 'void proses' $S/PemrosesEvent.java \| grep -c '@Transactional'` | `1` |
| Tanpa transaksi terpisah di jalur benar | `grep -c 'REQUIRES_NEW' $S/PemrosesEvent.java` | `0` |
| Ack hanya di listener | `grep -c 'acknowledge' $S/PemrosesEvent.java` | `0` |
| Ack sesudah proses | `awk '/layanan.proses/ {p=NR} /ack.acknowledge\(\)/ {a=NR} END {print (a > p)}' $S/PemrosesPesanan.java` | `1` |
| Mode benar jadi bawaan | `grep -cE '^[^#]*lab.dedup=unique' $C` | `1` |
| Tanpa Redis | `cat pom.xml $C \| grep -ci 'redis'` | `0` |
| `PRIMARY KEY` dedup utuh | `pe -At -c "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conrelid = 'processed_event'::regclass AND contype = 'p'"` | `PRIMARY KEY (consumer_group, event_id)` |
| Kunci bertipe `uuid` | `pe -At -c "SELECT data_type FROM information_schema.columns WHERE table_name = 'processed_event' AND column_name = 'event_id'"` | `uuid` |
| Indeks waktu ada | `pe -At -c "SELECT count(*) FROM pg_indexes WHERE tablename = 'processed_event' AND indexdef LIKE '%processed_at%'"` | `1` |
| Tabel lab bersih | `pe -At -c "SELECT (SELECT count(*) FROM fulfillment) + (SELECT count(*) FROM processed_event) + (SELECT count(*) FROM status_pesanan)"` | `0` |
| Alat uji tidak diubah | `grep -c 'halt(137)' $S/JejakLab.java` | `1` |
| Consumer 7-03 utuh | `grep -cE '^[^#]*ErrorHandlingDeserializer' $C` | `1` |
| Trusted packages bukan `*` | `grep -E 'trusted.packages' $C \| grep -c '\*'` | `0` |
| Topik lab bersih | `kc kafka-topics.sh --list --bootstrap-server kafka:9092 \| grep -cE '^(lab\|uji)-'` | `0` |
| Grup lab bersih | `kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list \| grep -cE '^(g\|uji)-'` | `0` |
| `order-events` tidak tersentuh | `kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic order-events \| awk -F: '{s+=$3} END {print s+0}'` | `0` |
| Log tidak membengkak | `ls -l app.log 2>/dev/null \| awk '{print ($5 < 10000000)}'` | `1` (atau kosong kalau `app.log` sudah dihapus) |
| Dokumen | `grep -cE '^## (Duplikasi\|Dedup\|Celah\|Retensi\|Alami)' HASIL.md` | `5` |

Reviewer juga membaca `HASIL.md`, `PemrosesEvent`, dan `DedupRepo`, lalu bertanya: kenapa kunci dedup `eventId` dan bukan
`offset` atau hash payload; kenapa `consumer_group` ikut dalam kunci; urutan apa yang commit dan di mana `acknowledge()`;
apa yang terjadi kalau efek gagal setelah catatan dedup commit di transaksi lain; kenapa `ON CONFLICT DO NOTHING` membuat
transaksi kedua menunggu dan apa yang terjadi kalau transaksi pertama rollback; berapa retensi dedup yang kamu pilih dan apa
yang pecah kalau terlalu pendek; dan kapan kamu memilih idempotensi alami dan apa syarat ketiganya.
