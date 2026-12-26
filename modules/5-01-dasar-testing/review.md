# Review hasil

Dijalankan pada folder `~/labs/spring/5-01` (laptop atau VPS), setelah tugas mandiri selesai.
`REPO` harus terisi. Perintah pada tabel hanya membaca. Dua blok "Jalankan" tidak mengubah
berkas milikmu: yang pertama menjalankan tes, yang kedua menjalankan tiga mutasi pada
**salinan sementara** di folder temporer (tidak menyentuh `src` milikmu).

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/5-01
./mvnw -q test -Dtest='HitungOrderTest*' > hasil-tes.log 2>&1; echo "kode keluar: $?"
```
Blok mutasi (salinan sementara):
```
W=$(mktemp -d); cp -R src pom.xml mvnw .mvn "$W"/
F=src/main/java/lab/idp/toko/HitungOrder.java
mut() { cp src/main/java/lab/idp/toko/HitungOrder.java "$W/$F"; (cd "$W" && sed -i.bak "$1" "$F" && ./mvnw -q test -Dtest='HitungOrderTest*' >/dev/null 2>&1 && echo "$2: LOLOS (tesmu kurang tajam)" || echo "$2: tertangkap"); }
mut 's/compareTo(BATAS_5_PERSEN) >= 0/compareTo(BATAS_5_PERSEN) > 0/' "mutasi batas 5%"
mut 's/divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)/divide(BigDecimal.valueOf(100), 2, RoundingMode.DOWN)/' "mutasi pembulatan"
mut 's/jumlah <= 0/jumlah < 0/' "mutasi jumlah nol"
rm -rf "$W"
```

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls src/test/java/lab/idp/toko/HitungOrderTest.java CATATAN.md` | Dua nama tercetak, tanpa `No such file` |
| Suite hijau | (keluaran `kode keluar` di atas) | `kode keluar: 0` |
| Jumlah kasus | `cat target/surefire-reports/TEST-lab.idp.toko.HitungOrderTest*.xml \| grep -c '<testcase'` | `12` atau lebih |
| Tanpa Spring | `grep -cE 'SpringBootTest\|@Autowired' src/test/java/lab/idp/toko/HitungOrderTest.java` | `0` |
| Dikelompokkan | `grep -c '@Nested' src/test/java/lab/idp/toko/HitungOrderTest.java` | `2` atau lebih |
| Hanya AssertJ | `grep -cE 'assert(Equals\|True\|False\|Null\|NotNull\|Same\|Throws)\(' src/test/java/lab/idp/toko/HitungOrderTest.java` | `0` |
| Uang dibandingkan benar | `grep -c 'isEqualByComparingTo' src/test/java/lab/idp/toko/HitungOrderTest.java` | `1` atau lebih |
| Ada tes parameter | `grep -c '@ParameterizedTest' src/test/java/lab/idp/toko/HitungOrderTest.java` | `1` atau lebih |
| Exception ditegaskan | `grep -c 'assertThatThrownBy' src/test/java/lab/idp/toko/HitungOrderTest.java` | `2` atau lebih |
| Batas tercakup | `for n in 499999.99 500000 999999.99 1000000; do grep -c "$n" src/test/java/lab/idp/toko/HitungOrderTest.java; done` | Empat angka, masing-masing `1` atau lebih |
| Deterministik | `grep -cE 'Thread\.sleep\|LocalDate\.now\|LocalDateTime\.now\|Instant\.now\|currentTimeMillis' src/test/java/lab/idp/toko/HitungOrderTest.java` | `0` |
| Mutasi tertangkap | (keluaran blok mutasi) | Tiga baris, semuanya berakhir `tertangkap` |
| Kode produksi utuh | `diff -q src/main/java/lab/idp/toko/HitungOrder.java $REPO/modules/5-01-dasar-testing/aset/HitungOrder.java; echo $?` | Tanpa keluaran `differ`, lalu `0` |
| Tidak ada sisa mutasi | `find src -name '*.bak' \| wc -l \| tr -d ' '` | `0` |
| Tabel level terisi | `grep -cE '^\| (Unit service\|Unit controller\|Unit repository\|Integration\|Automation API)' CATATAN.md` | `5` |
| Tabel tanpa sisa placeholder | `grep -c '\.\.\.' CATATAN.md` | `0` |
| Catatan mutasi dan coverage | `grep -ci 'mutasi' CATATAN.md; grep -ci 'coverage' CATATAN.md` | Dua angka, masing-masing `1` atau lebih |

Pemeriksaan ini mekanis. Mentor tetap membaca `HitungOrderTest.java` untuk tiga hal
yang tidak bisa di-grep: nama tes menyebut perilaku (bukan `test1`), Given/When/Then
terpisah, dan satu perilaku per tes. Bacalah juga isi tabel `CATATAN.md`: apakah kolom "yang
di-mock" dan "kapan dipakai" masuk akal, bukan salinan dari K1.
