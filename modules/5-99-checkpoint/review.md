# Review hasil

Dijalankan di `~/labs/spring/5-99` (laptop atau VPS) setelah mentee selesai. `REPO` harus terisi
dan Docker hidup. Perintah pada tabel hanya membaca. Blok "Jalankan" memanggil penilai, yang
membuang dan menaikkan Compose `idp-lab-5-99` milik mentee dan memakan beberapa menit.

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/5-99
bash $REPO/modules/5-99-checkpoint/aset/uji.sh > uji.log 2>&1; echo "uji: $?"
tail -12 uji.log
(cd toko && docker compose down -v > /dev/null 2>&1)
A=$REPO/modules/5-99-checkpoint/aset
```
`uji.sh` membaca anotasi tiap kelas `B<n>*Test`, menjalankannya pada salinan kode awal (harus merah)
dan pada kode mentee (harus hijau), lalu menjalankan tes acuan mentor pada kode mentee. Kolom `Level`
berisi `BENAR` atau `SALAH`. Pada `SALAH`, baris di bawahnya menyebut level tempat mentee menulis tes.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Penilai lolos | (keluaran `uji` di atas) | `uji: 0` dan baris terakhir `UJI LOLOS: ...` |
| Tiap bug di level benar | `grep -cE '^B[1-5] +BENAR' uji.log` | `5` |
| Merah sebelum | `grep -cE '^B[1-5] .* MERAH ' uji.log` | `5` |
| Hijau sesudah dan acuan lolos | `grep -cE '^B[1-5] .* HIJAU +LOLOS' uji.log` | `5` |
| Berkas lengkap | `ls PETA.md toko/compose.yaml toko/.env tes-api/pom.xml \| wc -l \| tr -d ' '` | `4` |
| Kelas per bug | `for n in 1 2 3 4 5; do find toko/src/test tes-api/src/test -name "B${n}*Test.java" \| wc -l \| tr -d ' '; done \| tr '\n' ' '` | Lima angka, masing-masing `1` atau lebih |
| Tersebar di lima level | `grep -hoE '@WebMvcTest\|@DataJpaTest\|MockitoExtension\|extends IntegrationTestBase\|extends ApiTestBase' toko/src/test/java/lab/idp/toko/B*Test.java tes-api/src/test/java/lab/idp/api/B*Test.java \| sort -u \| wc -l \| tr -d ' '` | `5` atau lebih |
| PETA.md lima baris | `grep -cE '^. *B[1-5] ' PETA.md` | `5` |
| Deterministik | `grep -rlE -e 'Thread\.sleep' -e 'Instant\.now' -e 'LocalDate\.now' -e 'currentTimeMillis' toko/src/test tes-api/src/test \| wc -l \| tr -d ' '` | `0` |
| Tes automation tanpa Spring dan database | `grep -rlE -e 'org\.springframework' -e 'lab\.idp\.toko' -e 'jdbc' tes-api/src/test \| wc -l \| tr -d ' '` | `0` |
| Tes awal tidak diubah | `for f in toko/src/test/java/lab/idp/toko/Awal*Test.java; do diff -q $f $A/tes-awal/$(basename $f); done` | Tanpa keluaran |
| Tidak ada kelas produksi baru | `ls toko/src/main/java/lab/idp/toko \| wc -l \| tr -d ' '` | `17` |
| Validasi tidak dibuang | `grep -c -e '@Min(1)' -e '@NotEmpty' toko/src/main/java/lab/idp/toko/BuatOrderRequest.java` | `2` |
| Constraint skema utuh | `grep -c 'CHECK' toko/src/main/resources/schema.sql` | `3` |
| Tidak ada sisa Compose | `docker ps -a -q --filter label=com.docker.compose.project=idp-lab-5-99 \| wc -l \| tr -d ' '` | `0` |
| Tidak ada sisa berkas | `find . -name '*.asli' -o -name '*.bak' \| grep -v target \| wc -l \| tr -d ' '` | `0` |

Pertanyaan lisan: minta mentee memilih satu bug dan menunjukkan di terminal pesan gagal tesnya pada
kode awal. Bila perlu, ulang dengan perintah sabotase di `break-it.md`.

## Kunci temuan (hanya mentor, jangan tunjukkan sebelum mentee selesai)

| Bug | Gejala | Lokasi di `aset/` | Akar masalah | Level tepat | Kenapa level lain buta | Perbaikan |
|---|---|---|---|---|---|---|
| B1 | Order Rp500.000 tanpa diskon | `app/OrderService.java:87` | `> 0` seharusnya `>= 0` pada batas | service | Controller meng-mock service, repository tidak punya rumus. Integration bisa melihat tetapi mahal | `>= 0` |
| B2 | `500` untuk item berjumlah 0 | `app/BuatOrderRequest.java:15` | `@Valid` hilang dari daftar `items`, validasi item tidak jalan | controller | Service dan repository tidak punya validasi. Tes service memanggil method langsung | tambah `@Valid` |
| B3 | Order `DIBAYAR` ikut dibatalkan | `app/OrderRepository.java:11` | Kondisi `status = BARU` hilang dari `@Query` | repository | Mock repository mengembalikan apa pun yang disuruh, SQL tidak jalan | tambah kondisi status |
| B4 | Order tertinggal setelah checkout gagal | `app/OrderService.java:44` | `noRollbackFor` membuat transaksi commit saat pembayaran gagal | integration | Mock tidak punya transaksi. Tes automation tidak punya id untuk order yang gagal dan tidak boleh membaca database | hapus `noRollbackFor` |
| B5 | Gateway lambat tetap sukses | `compose.yaml:41` | Nama variabel `PAYMENT_TIMEOUT` salah, seharusnya `PAYMENT_TIMEOUT_MS`, jatuh ke bawaan 2000 ms | automation API | Tes integration memakai properti tesnya sendiri (batas 500 ms), jadi tidak pernah membaca `compose.yaml` | perbaiki nama variabel |

Catatan penilai: bug B1 sampai B3 secara teori juga bisa dilihat tes di level lebih tinggi (mis. B1
lewat integration). Penilai sengaja hanya menghitung level termurah yang tidak memalsukan lapisan
bug. Mentee yang menulis di level lebih tinggi **dan** di level yang tepat mendapat kredit penuh. Mentee
yang hanya menulis di level lebih tinggi tidak lolos kriteria 1 di `debrief.md`.
