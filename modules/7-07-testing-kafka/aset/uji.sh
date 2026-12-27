#!/bin/sh
# Pemeriksaan lab 7-07. Jalankan dari ~/labs/spring/7-07 setelah tugas mandiri selesai (suite tes kamu ada di src/test).
# Butuh Docker, PG_TAG dan KAFKA_TAG diekspor, A menunjuk folder aset modul. Tidak butuh Compose Kafka atau PostgreSQL lab.
# Memakai port acak (Testcontainers), jadi aman bersama Compose lab. Lama kurang lebih lima menit.
# Argumen "solusi" (khusus mentor): memasang suite acuan dari aset/solusi lebih dulu.
S=src/main/java/lab/idp/checkout
T=src/test/java/lab/idp/checkout
P=src/main/resources/application.properties
gagal=0
cek() { # nama, isi keluaran, pola
  if printf '%s' "$2" | grep -Eq -- "$3"; then echo "ok     $1"; else echo "GAGAL  $1   (dapat: $(printf '%s' "$2" | head -c 90))"; gagal=1; fi
}
tes() { ./mvnw test > mvn.log 2>&1; }
hasil() { grep -E 'Tests run:.*Skipped: [0-9]+$' mvn.log | tail -1 | sed -E 's/.*Tests run: ([0-9]+), Failures: ([0-9]+), Errors: ([0-9]+).*/\1 \2 \3/'; }
mutasi() { # berkas, pola sed
  cp "$1" "$1.asli"; sed -i.bak "$2" "$1"; rm -f "$1.bak"
  tes; r=$(grep -c 'BUILD FAILURE' mvn.log)
  cp "$1.asli" "$1"; rm -f "$1.asli"; touch "$1"
  echo "$r"
}
if [ "$1" = solusi ]; then
  cp "$A"/solusi/*.java $T/ # solusi sudah memuat semua berkas contoh
fi
docker ps -a -q | sort > uji-awal.txt

# 1. aturan statis
cek "tanpa Thread.sleep di tes" "$(grep -rl 'Thread.sleep' $T | wc -l | tr -d ' ')" '^0$'
cek "tanpa @DirtiesContext" "$(grep -rl 'DirtiesContext' $T | wc -l | tr -d ' ')" '^0$'
cek "tidak memakai port 59092 baku" "$(grep -rl '59092' $T src/test/resources | wc -l | tr -d ' ')" '^0$'
cek "Awaitility dipakai" "$(grep -rl 'Awaitility' $T | wc -l | tr -d ' ')" '^[1-9]'
cek "topik dan group unik (UUID)" "$(grep -c 'UUID.randomUUID' $T/BantuKafka.java)" '^[1-9]'
cek "src/main tidak diubah" "$(diff -rq "$A/app" $S 2>&1 | grep -v CheckoutApplication | wc -l | tr -d ' ')" '^0$'
cek "PemrosesEvent mode unique" "$(grep -c '^lab.dedup=unique' $P)" '^1$'
cek "tes unit dan integration ada (minimal 12 @Test)" "$(cat $T/*.java | grep -c '@Test\|@RepeatedTest')" '^(1[2-9]|[2-9][0-9])$'

# 2. suite hijau
tes
cek "suite hijau (minimal 12 tes, 0 gagal, 0 error)" "$(hasil)" '^(1[2-9]|[2-9][0-9]) 0 0$'

# 3. mutasi harus merah
cek "mutasi 1: lab.dedup=tanpa membuat suite merah" "$(mutasi $P 's/^lab.dedup=unique/lab.dedup=tanpa/')" '^[1-9]'
cek "mutasi 2: tanpa setCommitRecovered membuat suite merah" "$(mutasi $S/KonfigurasiError.java '/setCommitRecovered/d')" '^[1-9]'
cek "mutasi 3: nama topik DLQ salah membuat suite merah" "$(mutasi $S/KonfigurasiError.java 's/".DLQ"/".dead"/')" '^[1-9]'
tes
cek "setelah dipulihkan suite hijau lagi" "$(hasil)" '^(1[2-9]|[2-9][0-9]) 0 0$'

# 4. kebersihan
rm -f mvn.log diproses.txt
sleep 15
cek "tidak ada container sisa dari tes" "$(docker ps -a -q | sort | comm -13 uji-awal.txt - | wc -l | tr -d ' ')" '^0$'
rm -f uji-awal.txt
exit $gagal
