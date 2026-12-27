# Review hasil

Dijalankan pada folder `~/labs/spring/4-02` (laptop atau VPS). Perintah pemeriksaan hanya
membaca. Blok "Jalankan" menjalankan aplikasi lab sebentar di port `58020` lalu
menghentikannya, dan tidak mengubah apa pun di luar folder itu. Keadaan akhir lab (langkah 1
sampai 10 selesai) harus sudah tercapai. Perintah tidak menampilkan isi `.env`.

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/4-02
set -a; . ./.env; set +a
./mvnw -q -DskipTests package
A="java -jar target/gerbang-*-SNAPSHOT.jar --server.port=58020"
$A --spring.profiles.active=staging > run.log 2>&1 &
echo $! > run.pid; for i in $(seq 30); do curl -s -o /dev/null localhost:58020/konfigurasi && break; sleep 1; done
curl -s localhost:58020/konfigurasi; echo
kill $(cat run.pid); sleep 3
SPRING_PROFILES_ACTIVE=prod $A > prod.log 2>&1 &
echo $! > run.pid; for i in $(seq 30); do curl -s -o /dev/null localhost:58020/konfigurasi && break; sleep 1; done
curl -s localhost:58020/konfigurasi; echo
kill $(cat run.pid); sleep 3
(unset PAYMENT_API_KEY; $A --spring.profiles.active=staging > f1.log 2>&1; echo "f1 kode keluar: $?")
$A --spring.profiles.active=staging --app.payment-gateway.base-url=bukan-url > f2.log 2>&1; echo "f2 kode keluar: $?"
$A --spring.profiles.active=staging --app.payment-gateway.timeout-ms=500 > f3.log 2>&1; echo "f3 kode keluar: $?"
```
Dua `curl` harus menjawab `{"baseUrl":"https://staging-api.payment.id","apiKey":"` diikuti empat
huruf, `****`, `","timeoutMs":5000}` dan `{"baseUrl":"https://api.payment.id","apiKey":"` dan seterusnya
dengan `"timeoutMs":3000}`. Tiga baris terakhir mencetak `f1 kode keluar: 1`, `f2 kode keluar: 1`, `f3 kode keluar: 1`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls src/main/java/lab/idp/gerbang/{PaymentGatewayProperties,KonfigurasiController,PencatatGateway,GerbangApplication}.java src/main/resources/application{,-staging,-prod}.yml CATATAN.md` | Delapan nama tercetak, tanpa `No such file` |
| Berbentuk `record` | `javap -cp target/classes lab.idp.gerbang.PaymentGatewayProperties \| grep -c 'extends java.lang.Record'` | `1` |
| Terdaftar | `grep -cE '@ConfigurationPropertiesScan\|@EnableConfigurationProperties' src/main/java/lab/idp/gerbang/GerbangApplication.java` | `1` atau lebih |
| Tervalidasi | `grep -c '@Validated' src/main/java/lab/idp/gerbang/PaymentGatewayProperties.java` | `1` |
| Tanpa `@Configuration` pada properti | `grep -cE '^@Configuration$' src/main/java/lab/idp/gerbang/PaymentGatewayProperties.java` | `0` |
| Tanpa `@Value` di kode lab | `grep -rl '@Value' src/main/java/lab/idp/gerbang \| wc -l \| tr -d ' '` | `0` |
| Kunci dari env, bukan literal | `grep -c 'PAYMENT_API_KEY' src/main/resources/application-staging.yml src/main/resources/application-prod.yml` | Dua baris, masing-masing `:1` |
| Tidak ada kunci literal di kode | `grep -rnE 'sk_(live\|test)_' src \| wc -l \| tr -d ' '` | `0` |
| `.env` diabaikan Git | `git check-ignore .env` | `.env` |
| `.env` tidak ter-track | `git ls-files \| grep -c '^\.env$'` | `0` |
| Profile aktif tercatat | `grep -c 'The following 1 profile is active: "staging"' run.log` | `1` |
| Kunci tidak tercetak di log | `grep -c 'sk_test_abcdef1234' run.log prod.log` | `run.log:0` dan `prod.log:0` |
| Properti tercatat dengan aman | `grep -c 'Konfigurasi gateway dimuat' run.log` | `1` |
| Fail-fast A (kunci kosong) | `grep -c 'app.payment-gateway.apiKey' f1.log` | `1` atau lebih |
| Fail-fast B (bukan URL) | `grep -c 'must be a valid URL' f2.log` | `1` |
| Fail-fast C (timeout) | `grep -c 'greater than or equal to 1000' f3.log` | `1` |
| CATATAN.md 5 sampai 8 baris | `awk 'END{print (NR>=5 && NR<=8) ? "ok" : "baris=" NR}' CATATAN.md` | `ok` |
| Lab sudah di-commit | `git status --short \| wc -l \| tr -d ' '` | `0` |
| Port bebas | `lsof -ti tcp:58020 \| wc -l \| tr -d ' '` | `0` |
| Tidak ada proses milik lab | `pgrep -f 'gerbang-.*SNAPSHOT.jar' \| wc -l \| tr -d ' '` | `0` |

Kalau `lsof` tidak ada di VPS: `ss -ltn | grep -c ':58020 '` (hasil `0`). Pada baris "Lab sudah
di-commit", berkas `*.log` dan `*.pid` memang diabaikan lewat `.gitignore` dari Persiapan.
