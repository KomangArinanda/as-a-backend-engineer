# Review hasil

Dijalankan pada folder `~/labs/spring/5-02` (laptop atau VPS), setelah tugas mandiri selesai.
`REPO` harus terisi. Perintah pada tabel hanya membaca. Dua blok "Jalankan" tidak mengubah
berkas milikmu: yang pertama menjalankan tes, yang kedua menjalankan empat mutasi pada
**salinan sementara** di folder temporer (tidak menyentuh `src` milikmu).

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/5-02
./mvnw -q test -Dtest='OrderServiceTest*' > hasil-tes.log 2>&1; echo "kode keluar: $?"
```
Blok mutasi (salinan sementara):
```
W=$(mktemp -d); cp -R src pom.xml mvnw .mvn "$W"/
F=src/main/java/lab/idp/toko/OrderService.java
mut() { cp $F "$W/$F"; (cd "$W" && sed -i.bak "$1" "$F" && ./mvnw -q test -Dtest='OrderServiceTest*' >/dev/null 2>&1 && echo "$2: LOLOS (tesmu kurang tajam)" || echo "$2: tertangkap"); }
mut 's/repo.stok(item.kode()) < item.jumlah()/repo.stok(item.kode()) <= item.jumlah()/' "mutasi stok pas"
mut 's/repo.ubahStok(item.kode(), item.jumlah());/repo.ubahStok(item.kode(), -item.jumlah());/' "mutasi arah stok"
mut 's/catch (PembayaranGagalException e)/catch (RuntimeException e)/' "mutasi tangkap semua"
mut 's/payment.refund(pesanan.getReferensiBayar());//' "mutasi tanpa refund"
rm -rf "$W"
```

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls src/test/java/lab/idp/toko/OrderServiceTest.java CATATAN.md` | Dua nama tercetak, tanpa `No such file` |
| Suite hijau | (keluaran `kode keluar` di atas) | `kode keluar: 0` |
| Jumlah kasus | `cat target/surefire-reports/TEST-lab.idp.toko.OrderServiceTest*.xml \| grep -c '<testcase'` | `18` atau lebih |
| Tanpa Spring | `grep -cE 'SpringBootTest\|@Autowired' src/test/java/lab/idp/toko/OrderServiceTest.java` | `0` |
| Tanpa `@InjectMocks` | `grep -c '@InjectMocks' src/test/java/lab/idp/toko/OrderServiceTest.java` | `0` |
| Dikelompokkan | `grep -c '@Nested' src/test/java/lab/idp/toko/OrderServiceTest.java` | `4` atau lebih |
| Hanya AssertJ | `grep -cE 'assert(Equals\|True\|False\|Null\|NotNull\|Same\|Throws)\(' src/test/java/lab/idp/toko/OrderServiceTest.java` | `0` |
| Tipe milik sendiri tidak di-mock | `grep -cE '@Mock +(HitungOrder\|Clock\|Pesanan\|Item)\|mock\((HitungOrder\|Clock\|Pesanan)' src/test/java/lab/idp/toko/OrderServiceTest.java` | `0` |
| Memakai captor | `grep -c 'ArgumentCaptor' src/test/java/lab/idp/toko/OrderServiceTest.java` | `1` atau lebih |
| Jalur gagal dan error | `grep -c 'thenThrow' src/test/java/lab/idp/toko/OrderServiceTest.java` | `2` atau lebih |
| Tanpa efek samping ditegaskan | `grep -cE 'never\(\)\|verifyNoInteractions' src/test/java/lab/idp/toko/OrderServiceTest.java` | `3` atau lebih |
| Exception dan pesan | `grep -c 'assertThatThrownBy' src/test/java/lab/idp/toko/OrderServiceTest.java; grep -c 'hasMessage' src/test/java/lab/idp/toko/OrderServiceTest.java` | Dua angka: `5` atau lebih, dan `5` atau lebih |
| Uang dibandingkan benar | `grep -c 'isEqualByComparingTo' src/test/java/lab/idp/toko/OrderServiceTest.java` | `1` atau lebih |
| Waktu lewat `Clock` | `grep -c 'Clock.fixed' src/test/java/lab/idp/toko/OrderServiceTest.java` | `1` atau lebih |
| Deterministik | `grep -cE 'Thread\.sleep\|LocalDate\.now\|LocalDateTime\.now\|Instant\.now\|currentTimeMillis\|Clock\.system' src/test/java/lab/idp/toko/OrderServiceTest.java` | `0` |
| Mutasi tertangkap | (keluaran blok mutasi) | Empat baris, semuanya berakhir `tertangkap` |
| Kode produksi utuh | `diff -q src/main/java/lab/idp/toko/OrderService.java $REPO/modules/5-02-unit-test-service/aset/OrderService.java; echo $?` | Tanpa keluaran `differ`, lalu `0` |
| Tidak ada sisa mutasi | `find src -name '*.bak' \| wc -l \| tr -d ' '` | `0` |
| Tabel level terisi | `grep -cE '^\| (Unit service\|Unit controller\|Unit repository\|Integration\|Automation API)' CATATAN.md` | `5` |
| Tabel tanpa sisa placeholder | `grep -c '\.\.\.' CATATAN.md` | `0` |
| Catatan mutasi dan SQL | `grep -ci 'mutasi' CATATAN.md; grep -ci 'SQL' CATATAN.md` | Dua angka, masing-masing `1` atau lebih |

Pemeriksaan ini mekanis. Mentor tetap membaca `OrderServiceTest.java` untuk hal yang tidak
bisa di-grep: nama tes menyebut perilaku, Given/When/Then terpisah, satu perilaku per tes,
`verify` memakai argumen eksplisit (bukan `any()` yang membuatnya tidak membuktikan apa-apa),
dan tidak ada tes yang hanya me-verify tanpa hasil yang bisa dibaca padahal hasil itu ada.
Bacalah juga `CATATAN.md`: apakah kolom "yang di-mock" dan "kapan dipakai" masuk akal, dan
apakah baris (c) menunjuk 5-04 (atau level repository) untuk SQL, bukan "tambah tes service".
