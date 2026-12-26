#!/bin/sh
# Pemeriksaan lab 7-02. Aplikasi lab harus berjalan (port APP_PORT, bawaan 58081).
# Membuat topik uji-* lalu menghapusnya lagi. Jangan menjalankan ini bersamaan dengan sesi lain.
P=${APP_PORT:-58081}
S=$$
gagal=0
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@" 2>/dev/null); }
cek() { # nama, isi keluaran, pola
  if printf '%s' "$2" | grep -Eq -- "$3"; then echo "ok     $1"; else echo "GAGAL  $1   (dapat: $(printf '%s' "$2" | head -c 60))"; gagal=1; fi
}
topik() { kc kafka-topics.sh --create --topic "$1" --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092 > /dev/null; }
baca() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --max-messages "$2" --timeout-ms 20000 --formatter-property print.partition=true --formatter-property print.key=true; }
# persen partisi terbesar dari respons /kirim
terbesar() { printf '%s' "$1" | sed -n 's/^p[0-9]*=//p' | awk '{ if ($1 > m) m = $1; t += $1 } END { if (t) printf "%d", m * 100 / t }'; }
kirim() { curl -s -m 120 -X POST "localhost:$P/kirim?topik=$1&strategi=$2"; }

cek "app jalan" "$(curl -s -o /dev/null -w '%{http_code}' localhost:$P/partisi?key=o1\&n=3)" '^200$'
cek "order-events tetap 3 partisi" "$(kc kafka-topics.sh --bootstrap-server kafka:9092 --describe --topic order-events | head -1)" 'PartitionCount: 3'

for s in order customer customer-bucket null; do topik uji-$S-$s; done
o=$(kirim uji-$S-order order); c=$(kirim uji-$S-customer customer)
b=$(kirim uji-$S-customer-bucket customer-bucket); n=$(kirim uji-$S-null null)
cek "key order: tiga partisi, terbesar < 40%" "$(terbesar "$o")" '^([0-9]|[1-3][0-9])$'
cek "key customer: satu partisi >= 70%" "$(terbesar "$c")" '^([7-9][0-9]|100)$'
cek "key customer-bucket: terbesar < 40%" "$(terbesar "$b")" '^([0-9]|[1-3][0-9])$'
cek "strategi null: record tanpa key" "$(baca uji-$S-null 3 | cut -f2 | sort -u)" '^null$'
cek "strategi order: key = orderId" "$(baca uji-$S-order 3 | cut -f2 | grep -c '^o-[0-9]\{5\}$')" '^3$'

# pemetaan hitungan sendiri == pemetaan broker (20 record pertama)
beda=$(baca uji-$S-order 20 | while IFS="$(printf '\t')" read -r p k rest; do
  h=$(curl -s "localhost:$P/partisi?key=$k&n=3" | sed 's/.*partisi=//'); [ "Partition:$h" = "$p" ] || echo "beda $k"
done | wc -l | tr -d ' ')
cek "partisi hitungan = partisi broker" "$beda" '^0$'

for s in order null; do topik uji-$S-urut-$s; curl -s -X POST "localhost:$P/urut?topik=uji-$S-urut-$s&strategi=$s" > /dev/null; done
cek "urutan: key order, tiap order satu partisi" "$(baca uji-$S-urut-order 3000 | sh "$(dirname "$0")/cek-urut.sh")" 'mundur=0 order_di_lebih_dari_satu_partisi=0$'
cek "urutan: tanpa key, order tersebar" "$(baca uji-$S-urut-null 3000 | sh "$(dirname "$0")/cek-urut.sh")" 'partisi=[1-9][0-9]*$'

for s in order customer customer-bucket null; do kc kafka-topics.sh --delete --topic uji-$S-$s --bootstrap-server kafka:9092 > /dev/null; done
for s in order null; do kc kafka-topics.sh --delete --topic uji-$S-urut-$s --bootstrap-server kafka:9092 > /dev/null; done
exit $gagal
