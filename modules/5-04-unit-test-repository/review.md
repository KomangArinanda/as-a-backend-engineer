# Review hasil

Dijalankan pada folder `~/labs/spring/5-04` (laptop atau VPS), setelah tugas mandiri selesai.
`PG_TAG` dan `REPO` harus terisi, Docker hidup. Perintah pada tabel hanya membaca. Dua blok
"Jalankan" tidak mengubah berkas milikmu: yang pertama menjalankan tes, yang kedua menjalankan
empat mutasi pada **salinan sementara** di folder temporer (tidak menyentuh `src` milikmu).
Blok mutasi memakai empat kali start container, jadi makan beberapa menit.

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/5-04
./mvnw -q test -Dtest='OrderRepositoryTest*' > hasil-tes.log 2>&1; echo "kode keluar: $?"
```
Blok mutasi (salinan sementara):
```
W=$(mktemp -d); cp -R pom.xml mvnw .mvn "$W"/
mut() { rm -rf "$W/src"; cp -R src "$W/src"; (cd "$W" && sed -i.bak "$2" "$1" && ./mvnw -q test -Dtest='OrderRepositoryTest*' >/dev/null 2>&1 && echo "$3: LOLOS (tesmu kurang tajam)" || echo "$3: tertangkap"); }
R=src/main/java/lab/idp/toko/OrderRepository.java
mut $R 's/o.createdAt < :batas/o.createdAt > :batas/' "mutasi arah batas"
mut $R 's/join fetch o.items/join o.items/' "mutasi tanpa join fetch"
mut $R 's/ order by o.createdAt asc")/")/' "mutasi tanpa urutan"
mut src/test/resources/schema.sql 's/ CHECK (total_amount >= 0)//' "mutasi tanpa CHECK total"
rm -rf "$W"
```

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls src/test/java/lab/idp/toko/OrderRepositoryTest.java CATATAN.md` | Dua nama tercetak, tanpa `No such file` |
| Suite hijau | (keluaran `kode keluar` di atas) | `kode keluar: 0` |
| Jumlah kasus | `cat target/surefire-reports/TEST-lab.idp.toko.OrderRepositoryTest*.xml \| grep -c '<testcase'` | `10` atau lebih |
| Database nyata | `grep -cE '@ServiceConnection' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `1` atau lebih |
| DataSource tidak diganti | `grep -cE 'Replace.NONE\|replace *= *NONE' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `1` atau lebih |
| Image dari `PG_TAG` | `grep -c 'PG_TAG' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `1` atau lebih |
| Tanpa mock | `grep -cE 'Mockito\|@Mock\|MockitoBean\|mock\(' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `0` |
| Dikelompokkan | `grep -c '@Nested' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `4` atau lebih |
| Membaca dari database | `grep -c 'clear()' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `1` atau lebih |
| Constraint bernama | `grep -cE 'orders_order_no_key\|orders_total_amount_check\|orders_customer_id_fkey\|order_items_quantity_check' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `4` atau lebih |
| Exception constraint | `grep -c 'DataIntegrityViolationException' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `5` atau lebih (impor dan empat tes) |
| Optimistic lock | `grep -c 'ObjectOptimisticLockingFailureException' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `2` atau lebih (impor dan tes) |
| Paging | `grep -cE 'PageRequest\|getTotalElements\|getTotalPages' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `3` atau lebih |
| Relasi terisi | `grep -c 'isLoaded' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `1` atau lebih |
| Jumlah SQL | `grep -c 'getPrepareStatementCount' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `2` atau lebih |
| Isolasi | `grep -cE '@Commit\|deleteAll\|deleteAllInBatch\|DirtiesContext' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `0` |
| Deterministik | `grep -cE 'Thread\.sleep\|LocalDate\.now\|LocalDateTime\.now\|Instant\.now\|currentTimeMillis\|Clock\.system' src/test/java/lab/idp/toko/OrderRepositoryTest.java` | `0` |
| Mutasi tertangkap | (keluaran blok mutasi) | Empat baris, semuanya berakhir `tertangkap` |
| Kode produksi utuh | `for f in $REPO/modules/5-04-unit-test-repository/aset/main/*.java; do cmp "$f" src/main/java/lab/idp/toko/$(basename $f); done; echo selesai` | Tanpa keluaran `differ`, hanya `selesai` |
| Skema utuh | `diff -q src/test/resources/schema.sql $REPO/modules/5-04-unit-test-repository/aset/schema.sql; echo $?` | Tanpa keluaran `differ`, lalu `0` |
| Tidak ada sisa mutasi | `find src -name '*.bak' \| wc -l \| tr -d ' '` | `0` |
| Container bersih | `sleep 15; docker ps -a --filter label=org.testcontainers=true -q \| wc -l \| tr -d ' '` | `0` |
| Tabel level terisi | `grep -cE '^. (Unit service\|Unit controller\|Unit repository\|Integration\|Automation API)' CATATAN.md` | `5` |
| Tabel tanpa sisa placeholder | `grep -c '\.\.\.' CATATAN.md` | `0` |
| Catatan H2, mutasi, waktu | `grep -ci 'H2' CATATAN.md; grep -ci 'mutasi' CATATAN.md; grep -ci 'detik' CATATAN.md` | Tiga angka, masing-masing `1` atau lebih |

Pemeriksaan ini mekanis. Mentor tetap membaca `OrderRepositoryTest.java` untuk hal yang tidak
bisa di-grep: data jebakan benar-benar punya baris yang harus tidak ikut (bukan sekadar satu
baris yang cocok), `containsExactly` dipakai untuk isi dan urutan (bukan `isNotEmpty`), hasil dibaca
setelah `flush` dan `clear`, tiap tes menanam datanya sendiri, dan angka statement ditegaskan
persis. Bacalah juga `CATATAN.md`: apakah kolom "yang di-mock" dan "kapan dipakai" masuk akal,
apakah alasan menolak H2 menyebut contoh nyata, dan apakah kalimat "yang tidak dibuktikan"
menunjuk integration test (5-05) untuk lapisan yang tidak dijangkau slice data.
