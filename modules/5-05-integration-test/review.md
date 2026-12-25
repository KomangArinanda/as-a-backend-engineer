# Review hasil

Dijalankan pada folder `~/labs/spring/5-05` (laptop atau VPS), setelah tugas mandiri selesai.
`PG_TAG` dan `REPO` harus terisi, Docker hidup. Perintah pada tabel hanya membaca. Dua blok
"Jalankan" tidak mengubah berkas milikmu: yang pertama menjalankan tes, yang kedua menjalankan
empat mutasi pada **salinan sementara** di folder temporer (tidak menyentuh `src` milikmu).
Blok mutasi memulai konteks Spring dan container empat kali, jadi makan beberapa menit.

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/5-05
./mvnw -q test -Dtest='CheckoutTest,BayarTest' > hasil-tes.log 2>&1; echo "kode keluar: $?"
```
Blok mutasi (salinan sementara):
```
W=$(mktemp -d); cp -R pom.xml mvnw .mvn "$W"/
mut() { rm -rf "$W/src"; cp -R src "$W/src"; (cd "$W" && sed -i.bak "$2" "$1" && ./mvnw -q test >/dev/null 2>&1 && echo "$3: LOLOS (tesmu kurang tajam)" || echo "$3: tertangkap"); }
P=src/main/java/lab/idp/toko
mut $P/OrderService.java 's/@Transactional$/@Transactional(noRollbackFor = RuntimeException.class)/' "mutasi tanpa rollback"
mut $P/PaymentClient.java 's/if (!e.bisaDiulang())/if (false)/' "mutasi retry semua error"
mut $P/PaymentClient.java 's/ *\.header("Idempotency-Key", orderNo)//' "mutasi tanpa Idempotency-Key"
mut src/test/resources/application-test.properties 's/payment.max-percobaan=2/payment.max-percobaan=1/' "mutasi tanpa retry"
rm -rf "$W"
```
Tabel memakai singkatan folder tes. Set dulu di terminal ini: `T=src/test/java/lab/idp/toko`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `T=src/test/java/lab/idp/toko; ls $T/IntegrationTestBase.java $T/CheckoutTest.java $T/BayarTest.java CATATAN.md` | Empat nama tercetak, tanpa `No such file` |
| Suite hijau | (keluaran `kode keluar` di atas) | `kode keluar: 0` |
| Jumlah kasus | `cat target/surefire-reports/TEST-lab.idp.toko.CheckoutTest.xml target/surefire-reports/TEST-lab.idp.toko.BayarTest.xml \| grep -c '<testcase'` | `6` atau lebih |
| Server nyata, port acak | `grep -c 'RANDOM_PORT' $T/IntegrationTestBase.java` | `1` atau lebih |
| Database nyata | `grep -c '@ServiceConnection' $T/IntegrationTestBase.java` | `1` atau lebih |
| Container dari `PG_TAG` | `grep -c 'PG_TAG' $T/IntegrationTestBase.java` | `1` atau lebih |
| WireMock port acak | `grep -c 'dynamicPort' $T/IntegrationTestBase.java` | `1` atau lebih |
| URL klien diarahkan | `grep -c 'DynamicPropertySource' $T/IntegrationTestBase.java` | `1` atau lebih |
| Stub dipakai | `cat $T/CheckoutTest.java $T/BayarTest.java \| grep -c 'stubFor'` | `6` atau lebih |
| Request diverifikasi | `cat $T/CheckoutTest.java $T/BayarTest.java \| grep -c 'verify('` | `4` atau lebih |
| Header idempotency | `grep -c 'Idempotency-Key' $T/CheckoutTest.java` | `1` atau lebih |
| Retry dengan scenario | `grep -cE 'Scenario' $T/CheckoutTest.java` | `1` atau lebih |
| Gateway lambat | `grep -c 'withFixedDelay' $T/CheckoutTest.java` | `1` atau lebih |
| Respons JSON ditegaskan | `grep -c 'jsonPath' $T/CheckoutTest.java` | `1` atau lebih |
| Database ditegaskan | `cat $T/CheckoutTest.java $T/BayarTest.java \| grep -ciE 'count\|queryFor'` | `6` atau lebih |
| Isolasi | `cat $T/*.java \| grep -cE '@Transactional\|@Commit\|DirtiesContext'` | `0` |
| Pembersihan eksplisit | `grep -cE 'TRUNCATE\|DELETE FROM\|deleteAll' $T/IntegrationTestBase.java` | `1` atau lebih |
| Tanpa mock internal | `cat $T/*.java \| grep -cE 'Mockito\|@Mock\|MockitoBean\|mock\('` | `0` |
| Deterministik | `cat $T/*.java \| grep -cE 'Thread\.sleep\|LocalDate\.now\|LocalDateTime\.now\|Instant\.now\|currentTimeMillis\|Clock\.system'` | `0` |
| Mutasi tertangkap | (keluaran blok mutasi) | Empat baris, semuanya berakhir `tertangkap` |
| Kode produksi utuh | `for f in $REPO/modules/5-05-integration-test/aset/app/*.java; do cmp "$f" src/main/java/lab/idp/toko/$(basename $f); done; echo selesai` | Tanpa keluaran `differ`, hanya `selesai` |
| Properti dan skema utuh | `for f in application-test.properties schema.sql; do cmp src/test/resources/$f $REPO/modules/5-05-integration-test/aset/$f; done; echo selesai` | Tanpa keluaran `differ`, hanya `selesai` |
| Tidak ada sisa mutasi | `find src -name '*.bak' \| wc -l \| tr -d ' '` | `0` |
| Container bersih | `sleep 15; docker ps -a --filter label=org.testcontainers=true -q \| wc -l \| tr -d ' '` | `0` |
| Tabel level terisi | `grep -cE '^. (Unit service\|Unit controller\|Unit repository\|Integration\|Automation API)' CATATAN.md` | `5` |
| Tabel tanpa sisa placeholder | `grep -c '\.\.\.' CATATAN.md` | `0` |
| Catatan transaksi, mutasi, waktu | `grep -ci 'transaksi' CATATAN.md; grep -ci 'mutasi' CATATAN.md; grep -ci 'detik' CATATAN.md` | Tiga angka, masing-masing `1` atau lebih |

Pemeriksaan ini mekanis. Mentor tetap membaca `CheckoutTest.java` dan `BayarTest.java` untuk hal
yang tidak bisa di-grep: asersi mencakup respons HTTP **dan** isi database (bukan hanya
status), tes kegagalan menghitung baris di `orders` dan `order_items`, jumlah panggilan ke
WireMock ditegaskan persis (dua, satu, atau nol), tes respons rusak menegaskan satu panggilan,
data awal ditanam di dalam tes yang membutuhkannya, dan tidak ada tes yang bergantung pada tes
lain. Bacalah juga `CATATAN.md`: apakah alasan menolak `@Transactional` menyebut contoh K4,
apakah kolom "yang di-mock" dan "kapan dipakai" masuk akal, dan apakah kalimat "yang tidak
dibuktikan" menunjuk automation API (5-06) untuk image, konfigurasi produksi, dan jaringan.
