#!/bin/sh
# Pemeriksaan lab 7-05. Jalankan dari ~/labs/spring/7-05 dengan konfigurasi akhir lab (application.properties, DedupRepo, PemrosesEvent)
# dan aplikasi sudah dikompilasi (nyala). Butuh Kafka di ~/labs/kafka, PostgreSQL di ~/labs/db (database idpevent), DB_PORT dan DB_PASSWORD diekspor.
# Memakai port APP_PORT (bawaan 58081), jadi matikan aplikasi dulu (mati). Membuat topik uji-*, grup uji-*, mengosongkan tabel lab, lalu menghapusnya.
# Lama kurang lebih tiga menit.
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
efek() { pe -At -c "SELECT 'fulfillment='||count(*)||' unik='||count(DISTINCT order_id)||' dedup='||(SELECT count(*) FROM processed_event) FROM fulfillment"; }
K="--lab.konsumen=true --spring.kafka.consumer.properties.session.timeout.ms=6000 --spring.kafka.consumer.properties.heartbeat.interval.ms=2000"

buat uji-$S-a 1; buat uji-$S-b 1; buat uji-$S-c 3; buat uji-$S-d 1
jalan; tunggu
for t in a b; do curl -s -X POST "localhost:$P/kirim?topik=uji-$S-$t&jumlah=20" > /dev/null; done
curl -s -X POST "localhost:$P/kirim-ganda?topik=uji-$S-c&jumlah=3&salinan=2" > /dev/null
curl -s -X POST "localhost:$P/kirim?topik=uji-$S-d&jumlah=5" > /dev/null; henti

# 1. mati paksa sesudah commit, sebelum ack: satu pengiriman ulang, tetapi efek sekali
kosong
jalan $K --lab.topik=uji-$S-a --lab.group=uji-$S-a --lab.proses-ms=50 --spring.kafka.consumer.max-poll-records=10 --lab.crash-setelah=7; sleep 8; henti
jalan $K --lab.topik=uji-$S-a --lab.group=uji-$S-a --lab.proses-ms=50 --spring.kafka.consumer.max-poll-records=10; sleep 14; henti
cek "crash sesudah commit: efek sekali" "$(efek)" '^fulfillment=20 unik=20 dedup=20$'
cek "pengiriman ulang tercatat, efek tidak" "$(cut -d' ' -f1 diproses.txt | sort | uniq -d | wc -l | tr -d ' ')" '^1$'

# 2. mati paksa sebelum commit: transaksi batal, efek sekali
kosong
jalan $K --lab.topik=uji-$S-b --lab.group=uji-$S-b --lab.proses-ms=50 --spring.kafka.consumer.max-poll-records=10 --lab.crash-setelah=7 --lab.crash-titik=sebelum; sleep 8; henti
jalan $K --lab.topik=uji-$S-b --lab.group=uji-$S-b --lab.proses-ms=50 --spring.kafka.consumer.max-poll-records=10; sleep 14; henti
cek "crash sebelum commit: efek sekali" "$(efek)" '^fulfillment=20 unik=20 dedup=20$'

# 3. salinan di dua partisi diproses bersamaan: satu efek per order
kosong
jalan $K --lab.topik=uji-$S-c --lab.group=uji-$S-c --lab.concurrency=3 --lab.proses-ms=1500; sleep 16; henti
cek "dua partisi bersamaan: efek sekali" "$(efek)" '^fulfillment=3 unik=3 dedup=3$'

# 4. replay: reset offset, tidak ada efek baru
kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --group uji-$S-c --topic uji-$S-c --reset-offsets --to-earliest --execute > /dev/null
jalan $K --lab.topik=uji-$S-c --lab.group=uji-$S-c --lab.concurrency=3; sleep 10; henti
cek "replay offset: tidak menggandakan" "$(efek)" '^fulfillment=3 unik=3 dedup=3$'

# 5. event gagal tidak meninggalkan catatan dedup (event masih bisa diproses ulang)
kosong
jalan $K --lab.topik=uji-$S-d --lab.group=uji-$S-d --lab.gagal-order=o-00003; sleep 14; henti
cek "efek gagal: tidak ada catatan dedup tanpa efek" "$(efek)" '^fulfillment=4 unik=4 dedup=4$'

# 6. skema dan kode
cek "skema: PRIMARY KEY (consumer_group, event_id)" "$(pe -At -c "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conrelid = 'processed_event'::regclass AND contype = 'p'")" '^PRIMARY KEY \(consumer_group, event_id\)$'
cek "kode: ON CONFLICT dan @Transactional" "$(grep -c 'ON CONFLICT (consumer_group, event_id) DO NOTHING' src/main/java/lab/idp/checkout/DedupRepo.java)$(grep -B1 'void proses' src/main/java/lab/idp/checkout/PemrosesEvent.java | grep -c '@Transactional')" '^11$'
cek "config: lab.dedup=unique, ack sesudah proses" "$(grep -cE '^[^#]*lab.dedup=unique' src/main/resources/application.properties)$(awk '/layanan.proses/ {p=NR} /ack.acknowledge\(\)/ {a=NR} END {print (a > p)}' src/main/java/lab/idp/checkout/PemrosesPesanan.java)" '^11$'

kosong
for t in a b c d; do kc kafka-topics.sh --delete --topic uji-$S-$t --bootstrap-server kafka:9092 > /dev/null; kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group uji-$S-$t > /dev/null; done
rm -f uji-app.log diproses.txt
exit $gagal
