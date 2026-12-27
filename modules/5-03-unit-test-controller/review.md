# Review hasil

Dijalankan pada folder `~/labs/spring/5-03` (laptop atau VPS), setelah tugas mandiri selesai.
`REPO` harus terisi. Perintah pada tabel hanya membaca. Dua blok "Jalankan" tidak mengubah
berkas milikmu: yang pertama menjalankan tes, yang kedua menjalankan lima mutasi pada
**salinan sementara** di folder temporer (tidak menyentuh `src` milikmu).

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/5-03
./mvnw -q test -Dtest='OrderControllerTest*' > hasil-tes.log 2>&1; echo "kode keluar: $?"
```
Blok mutasi (salinan sementara):
```
W=$(mktemp -d); cp -R src pom.xml mvnw .mvn "$W"/
D=src/main/java/lab/idp/toko
mut() { cp $D/*.java "$W/$D/"; (cd "$W" && sed -i.bak "$2" "$D/$1" && rm -f $D/*.bak && ./mvnw -q test -Dtest='OrderControllerTest*' >/dev/null 2>&1 && echo "$3: LOLOS (tesmu kurang tajam)" || echo "$3: tertangkap"); }
mut OrderResponse.java 's/BigDecimal total,/BigDecimal totalHarga,/' "mutasi nama field"
mut GlobalExceptionHandler.java 's/HttpStatus.CONFLICT/HttpStatus.BAD_REQUEST/' "mutasi status 409"
mut OrderController.java 's|ResponseEntity.created(URI.create("/orders/" + o.id()))|ResponseEntity.ok()|' "mutasi 201 dan Location"
mut BuatOrderRequest.java 's/@NotEmpty @Valid/@Valid/' "mutasi validasi items"
mut OrderResponse.java 's/Instant dibuat) {/Instant dibuat, String catatanInternal) {/;s/o.dibuat())/o.dibuat(), o.catatanInternal())/' "mutasi kebocoran"
rm -rf "$W"
```

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls src/test/java/lab/idp/toko/OrderControllerTest.java CATATAN.md` | Dua nama tercetak, tanpa `No such file` |
| Suite hijau | (keluaran `kode keluar` di atas) | `kode keluar: 0` |
| Jumlah tes | `cat target/surefire-reports/TEST-lab.idp.toko.OrderControllerTest*.xml \| grep -c '<testcase'` | `10` atau lebih |
| Level slice | `grep -c '@WebMvcTest(OrderController.class)' src/test/java/lab/idp/toko/OrderControllerTest.java` | `1` |
| Bukan konteks penuh | `grep -cE '@SpringBootTest' src/test/java/lab/idp/toko/OrderControllerTest.java` | `0` |
| Service di-mock | `grep -c '@MockitoBean' src/test/java/lab/idp/toko/OrderControllerTest.java` | `1` atau lebih |
| Anotasi lama tidak dipakai | `grep -cE '@MockBean\|web.servlet.WebMvcTest' src/test/java/lab/idp/toko/OrderControllerTest.java` | `0` |
| Dikelompokkan | `grep -c '@Nested' src/test/java/lab/idp/toko/OrderControllerTest.java` | `3` atau lebih |
| Semua status | `for s in isCreated isBadRequest isNotFound isConflict isInternalServerError isUnsupportedMediaType; do grep -c "$s" src/test/java/lab/idp/toko/OrderControllerTest.java; done` | Enam angka, masing-masing `1` atau lebih |
| Header Location | `grep -c 'Location' src/test/java/lab/idp/toko/OrderControllerTest.java` | `1` atau lebih |
| Error per field | `grep -cE 'errors' src/test/java/lab/idp/toko/OrderControllerTest.java` | `2` atau lebih |
| Tidak bocor | `grep -cE 'doesNotExist\|hasKey\|not\(.*containsString' src/test/java/lab/idp/toko/OrderControllerTest.java` | `2` atau lebih |
| Service tidak disentuh | `grep -c 'verifyNoInteractions' src/test/java/lab/idp/toko/OrderControllerTest.java` | `1` atau lebih |
| Deterministik | `grep -cE 'Thread\.sleep\|LocalDate\.now\|Instant\.now\|currentTimeMillis' src/test/java/lab/idp/toko/OrderControllerTest.java` | `0` |
| Mutasi tertangkap | (keluaran blok mutasi) | Lima baris, semuanya berakhir `tertangkap` |
| Kode produksi utuh | `for f in $REPO/modules/5-03-unit-test-controller/aset/app/*.java; do diff -q $f src/main/java/lab/idp/toko/$(basename $f); done; echo $?` | Tanpa keluaran `differ`, lalu `0` |
| Tidak ada sisa mutasi | `find src -name '*.bak' \| wc -l \| tr -d ' '` | `0` |
| Tabel level terisi | `grep -cE '^\| (Unit service\|Unit controller\|Unit repository\|Integration\|Automation API)' CATATAN.md` | `5` |
| Tabel tanpa sisa placeholder | `grep -c '\.\.\.' CATATAN.md` | `0` |
| Catatan mutasi dan batas tes | `grep -ci 'mutasi' CATATAN.md; grep -ci 'service' CATATAN.md` | Dua angka, masing-masing `1` atau lebih |

Pemeriksaan ini mekanis. Mentor tetap membaca `OrderControllerTest.java` untuk hal yang
tidak bisa di-grep: nama tes menyebut perilaku dan status, Given/When/Then terpisah,
satu perilaku per tes, dan stub tidak memakai `any()` di mana-mana tanpa alasan. Baca
juga `CATATAN.md`: apakah baris (a) menyebut service sebagai yang di-mock dan baris (c)
menyebut logika bisnis service sebagai yang tidak dibuktikan, bukan salinan dari K1.
