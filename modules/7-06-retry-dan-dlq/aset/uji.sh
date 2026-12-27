#!/bin/sh
# Pemeriksaan lab 7-06. Jalankan dari ~/labs/spring/7-06 dengan konfigurasi akhir lab (KonfigurasiError, PemrosesPesananRetry)
# dan aplikasi sudah dikompilasi (nyala). Butuh Kafka di ~/labs/kafka, PostgreSQL di ~/labs/db (database idpevent), DB_PORT dan DB_PASSWORD diekspor.
# Memakai port APP_PORT (bawaan 58081), jadi matikan aplikasi dulu (mati). Membuat topik uji-*, grup uji-*, mengosongkan tabel lab, lalu menghapusnya.
# Lama kurang lebih lima menit. Memakai jeda tetap: kalau mesin sibuk, baris bisa GAGAL acak. Ulangi saat mesin sepi sebelum menyimpulkan kodemu salah.
P=${APP_PORT:-58081}
S=$$
gagal=0
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@" 2>/dev/null); }
pe() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpevent -v ON_ERROR_STOP=1 "$@"); }
cek() { # nama, isi keluaran, pola
  if printf '%s' "$2" | grep -Eq -- "$3"; then echo "ok     $1"; else echo "GAGAL  $1   (dapat: $(printf '%s' "$2" | head -c 90))"; gagal=1; fi
}
jalan() { java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=$P "$@" > uji-app.log 2>&1 & JPID=$!; }
henti() { kill $JPID 2>/dev/null; wait $JPID 2>/dev/null; }
tunggu() { for i in $(seq 60); do curl -s -o /dev/null localhost:$P && return 0; sleep 1; done; return 1; }
buat() { kc kafka-topics.sh --create --topic "$1" --partitions "$2" --replication-factor 1 --bootstrap-server kafka:9092 > /dev/null; }
kosong() { pe -q -c "TRUNCATE fulfillment, processed_event, status_pesanan RESTART IDENTITY"; rm -f diproses.txt; }
efek() { pe -At -c "SELECT 'fulfillment='||count(*)||' dedup='||(SELECT count(*) FROM processed_event) FROM fulfillment"; }
telat() { awk -v a="$1" -v b="$2" '$2==a {x=$4} $2==b {y=$4} END {if (x=="" || y=="") print "belum-diproses"; else print y-x}' diproses.txt; }
rusak() { echo 'k1|{bukan json' | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic "$1" --reader-property parse.key=true --reader-property key.separator='|'; }
K="--lab.konsumen=true --spring.kafka.consumer.properties.session.timeout.ms=6000 --spring.kafka.consumer.properties.heartbeat.interval.ms=2000"

for t in a b c d e; do buat uji-$S-$t 1; done
buat uji-$S-d.DLQ 1; buat uji-$S-c.DLQ 1; buat uji-$S-f 3; buat uji-$S-f.DLQ 1
jalan; tunggu
for t in a b c d e; do curl -s -X POST "localhost:$P/kirim?topik=uji-$S-$t&jumlah=8" > /dev/null; done
curl -s -X POST "localhost:$P/kirim?topik=uji-$S-f&jumlah=12" > /dev/null
rusak uji-$S-c; henti

# 1. bawaan: record sehat di belakang poison menunggu, lalu poison hilang tanpa jejak selain satu ERROR
kosong
jalan $K --lab.topik=uji-$S-a --lab.group=uji-$S-a --lab.gagal-order=o-00003; sleep 14; henti
cek "bawaan: record sehat tertahan 3 sampai 8 detik" "$(telat o-00002 o-00004)" '^[3-7][0-9]{3}$|^8000$'
cek "bawaan: poison hilang (7 efek, satu ERROR exhausted)" "$(efek) $(grep -c 'exhausted for' uji-app.log)" '^fulfillment=7 dedup=7 1$'

# 2. blocking dengan ExponentialBackOff: empat percobaan, tertahan kurang lebih 7 detik
kosong
jalan $K --lab.topik=uji-$S-b --lab.group=uji-$S-b --lab.gagal-order=o-00003 --lab.retry=blocking; sleep 16; henti
cek "blocking: empat percobaan untuk satu event" "$(grep -c 'MASUK.*924eb89c' uji-app.log)" '^4$'
cek "blocking: record sehat tertahan 7 sampai 10 detik" "$(telat o-00002 o-00004)" '^(7|8|9)[0-9]{3}$|^10000$'

# 3. DLQ: poison bisnis dan poison deserialisasi masuk .DLQ dengan header, partisi lain tidak berhenti
kosong
jalan $K --lab.topik=uji-$S-c --lab.group=uji-$S-c --lab.gagal-order=o-00003 --lab.retry=dlq; sleep 16
R=$(curl -s "localhost:$P/dlq?topik=uji-$S-c.DLQ"); henti
cek "DLQ: dua record dengan asal topik, partisi, offset" "$(printf '%s' "$R" | grep -c "asal=uji-$S-c-0@")" '^2$'
cek "DLQ: ringkasan per kelas exception" "$R" 'DeserializationException=1.*IllegalStateException=1|IllegalStateException=1.*DeserializationException=1'
cek "DLQ: byte asli poison tidak berubah" "$R" 'nilai=\{bukan json'
cek "DLQ: efek bisnis 7 (poison tidak memblokir selamanya)" "$(efek)" '^fulfillment=7 dedup=7$'
cek "DLQ: offset record yang dipindahkan ter-commit (lag 0)" "$(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group uji-$S-c | awk '$3 == 0 {print $6}')" '^0$'

# 4. exception permanen tidak diulang
kosong
jalan $K --lab.topik=uji-$S-d --lab.group=uji-$S-d --lab.gagal-order=o-00003 --lab.gagal-jenis=permanen --lab.retry=dlq; sleep 10
R=$(curl -s "localhost:$P/dlq?topik=uji-$S-d.DLQ"); henti
cek "tidak-retryable: satu percobaan lalu DLQ" "$(grep -c 'MASUK.*924eb89c' uji-app.log) $(printf '%s' "$R" | grep -c DataTidakValidException)" '^1 [1-2]$'

# 5. @RetryableTopic: topik retry terbentuk, record sehat tidak tertahan, urutan berubah
kosong
jalan $K --lab.topik=uji-$S-e --lab.group=uji-$S-e --lab.gagal-order=o-00003 --lab.gagal-sampai=2 --lab.retry=topik; sleep 14
T=$(kc kafka-topics.sh --list --bootstrap-server kafka:9092 | grep -c "^uji-$S-e-retry-"); henti
cek "retry topic: tiga topik retry terbentuk" "$T" '^3$'
cek "retry topic: record sehat tertahan kurang dari 2 detik" "$(telat o-00002 o-00004)" '^[0-9]{1,3}$|^1[0-9]{3}$'
cek "retry topic: poison sukses di urutan terakhir" "$(sort -k4 -n diproses.txt | tail -1 | cut -d' ' -f2) $(efek)" '^o-00003 fulfillment=8 dedup=8$'

# 6. redrive idempotent: dua kali redrive, efek sekali
kosong
jalan $K --lab.topik=uji-$S-c --lab.group=uji-$S-c2 --lab.gagal-order=o-00003 --lab.retry=blocking; sleep 16; E1=$(efek); henti
redrive() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --timeout-ms 5000 --formatter-property print.key=true --formatter-property key.separator='|' | grep -a "^$3|" | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic "$2" --reader-property parse.key=true --reader-property key.separator='|'; }
redrive uji-$S-c.DLQ uji-$S-c o-00003; redrive uji-$S-c.DLQ uji-$S-c o-00003
jalan $K --lab.topik=uji-$S-c --lab.group=uji-$S-c2; sleep 8; henti
cek "redrive dua kali: efek tetap sekali" "$E1 $(efek) $(grep -c 'DEDUP duplikat' uji-app.log)" '^fulfillment=7 dedup=7 fulfillment=8 dedup=8 1$'

# 7. reset offset: grup tidak aktif bisa, grup aktif ditolak
kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --group uji-$S-c2 --topic uji-$S-c --reset-offsets --to-offset 2 --execute > /dev/null
cek "reset offset: grup nonaktif berpindah ke offset 2" "$(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group uji-$S-c2 | awk '$3 == 0 {print $4}')" '^2$'
kosong
jalan $K --lab.topik=uji-$S-f --lab.group=uji-$S-f; sleep 8
cek "reset offset: grup aktif ditolak" "$(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --group uji-$S-f --topic uji-$S-f --reset-offsets --to-earliest --execute 2>&1)" 'inactive'
henti

# 8. kode dan konfigurasi
cek "kode: ExponentialBackOff, maxElapsedTime, DLQ, tidak-retryable" "$(grep -c 'ExponentialBackOff' src/main/java/lab/idp/checkout/KonfigurasiError.java)$(grep -c 'setMaxElapsedTime' src/main/java/lab/idp/checkout/KonfigurasiError.java)$(grep -c 'DeadLetterPublishingRecoverer' src/main/java/lab/idp/checkout/KonfigurasiError.java)$(grep -c 'addNotRetryableExceptions' src/main/java/lab/idp/checkout/KonfigurasiError.java)" '^[1-9][1-9][1-9][1-9]$'
cek "kode: .DLQ, byte[], RetryableTopic, DltHandler" "$(grep -c '\.DLQ' src/main/java/lab/idp/checkout/KonfigurasiError.java)$(grep -c 'byte\[\]' src/main/java/lab/idp/checkout/KonfigurasiError.java)$(grep -c '@RetryableTopic' src/main/java/lab/idp/checkout/PemrosesPesananRetry.java)$(grep -c '@DltHandler' src/main/java/lab/idp/checkout/PemrosesPesananRetry.java)" '^[1-9][1-9][1-9][1-9]$'

kosong
for t in a b c d e f; do kc kafka-topics.sh --delete --topic "uji-$S-$t" --bootstrap-server kafka:9092 > /dev/null; kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group "uji-$S-$t" > /dev/null; done
kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group uji-$S-c2 > /dev/null
for t in $(kc kafka-topics.sh --list --bootstrap-server kafka:9092 | grep "^uji-$S-"); do kc kafka-topics.sh --delete --topic "$t" --bootstrap-server kafka:9092 > /dev/null; done
for gg in $(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list | grep "^uji-$S-"); do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group "$gg" > /dev/null; done
rm -f uji-app.log diproses.txt
exit $gagal
