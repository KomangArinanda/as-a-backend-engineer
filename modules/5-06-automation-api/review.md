# Review hasil

Dijalankan di `~/labs/spring/5-06/tes-api` (laptop atau VPS), setelah tugas mandiri selesai.
`REPO` harus terisi dan Docker hidup. Perintah pada tabel hanya membaca. Blok "Jalankan" membuang
lalu menaikkan lingkungan Compose milikmu, menjalankan suite dua kali, lalu membuangnya lagi.
Itu memakan beberapa menit pada run pertama.

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/5-06/toko
docker compose -p idp-lab-5-06 down -v > /dev/null 2>&1
docker compose -p idp-lab-5-06 up -d --build --wait > naik.log 2>&1; echo "naik: $?"
cd ../tes-api
export BASE_URL=http://127.0.0.1:58560 WM_URL=http://127.0.0.1:56457
for i in 1 2; do ./mvnw test > hasil-$i.log 2>&1; echo "suite $i: $?"; done
./mvnw test -Dgroups=smoke > hasil-smoke.log 2>&1; echo "smoke: $?"
./smoke.sh; echo "smoke.sh: $?"
BASE_URL=http://produksi.example.invalid:58560 ./smoke.sh > /dev/null 2>&1; echo "smoke.sh host asing: $?"
cd ../toko && docker compose -p idp-lab-5-06 down -v > /dev/null 2>&1; cd ../tes-api
```
Tabel memakai singkatan folder tes. Set dulu di terminal ini: `T=src/test/java/lab/idp/api`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `T=src/test/java/lab/idp/api; ls $T/ApiTestBase.java $T/AlurOrderTest.java $T/SmokeTest.java smoke.sh CATATAN.md ../toko/Dockerfile ../toko/compose.yaml ../toko/.env` | Delapan nama, tanpa `No such file` |
| Lingkungan naik | (keluaran `naik` di atas) | `naik: 0` |
| Suite hijau dua kali | (keluaran `suite 1`, `suite 2`) | Keduanya `: 0` |
| Smoke hijau | (keluaran `smoke`, `smoke.sh`) | `smoke: 0` dan `smoke.sh: 0` |
| Smoke menolak host asing | (keluaran `host asing`) | Bukan `0` |
| Jumlah skenario | `grep -c '@Test' $T/AlurOrderTest.java` | `3` atau lebih |
| Smoke ditandai | `cat $T/*.java \| grep -c '@Tag("smoke")'` | `2` atau lebih |
| Smoke hanya yang bertanda | `grep -E "Tests run:.*[0-9]$" hasil-smoke.log` | `Tests run: 2` atau lebih, dan lebih sedikit dari suite penuh |
| Alur lengkap | `grep -c '/bayar' $T/AlurOrderTest.java; grep -c '/batal' $T/AlurOrderTest.java` | Dua angka, masing-masing `1` atau lebih |
| Gateway gagal | `grep -cE 'stubGateway' $T/AlurOrderTest.java; grep -c 'finally' $T/AlurOrderTest.java` | Masing-masing `1` atau lebih |
| Hitungan panggilan | `grep -c 'jumlahPanggilanGateway' $T/AlurOrderTest.java` | `1` atau lebih |
| Konflik dan tidak ada | `grep -cE 'isEqualTo\(409\)' $T/AlurOrderTest.java; grep -cE 'isEqualTo\(404\)' $T/AlurOrderTest.java` | `2` atau lebih, dan `1` atau lebih |
| Bukan integration test | `cat $T/*.java \| grep -cE 'org\.springframework\|SpringBootTest\|lab\.idp\.toko'` | `0` |
| Tanpa akses database | `cat $T/*.java \| grep -ciE 'jdbc\|DriverManager\|DataSource\|SELECT '` | `0` |
| Deterministik | `cat $T/*.java \| grep -cE 'Thread\.sleep\|LocalDate\.now\|Instant\.now\|currentTimeMillis'` | `0` |
| Tanpa id tetap | `cat $T/AlurOrderTest.java \| grep -cE '/orders/[0-9]{1,6}[^0-9]'` | `0` |
| Tanpa urutan | `cat $T/AlurOrderTest.java \| grep -cE 'TestMethodOrder\|@Order'` | `0` |
| Data sendiri | `grep -c 'buatPelanggan()' $T/AlurOrderTest.java` | `3` atau lebih |
| Penjaga host | `grep -c 'HOST_DIIZINKAN' $T/ApiTestBase.java` | `1` atau lebih |
| Alamat dari env | `grep -cE 'getenv' $T/ApiTestBase.java; cat $T/*.java \| grep -c 'localhost:58560\|127.0.0.1:58560'` | `1` atau lebih, lalu `0` |
| Healthcheck | `grep -c 'healthcheck:' ../toko/compose.yaml` | `3` |
| Urutan start | `grep -c 'service_healthy' ../toko/compose.yaml` | `2` (app menunggu `db` dan `gateway`) |
| Port hanya lokal | `grep -c '127.0.0.1:\${' ../toko/compose.yaml` | `3` |
| Tanpa rahasia literal | `grep -cE 'PASSWORD: *[^$ ]' ../toko/compose.yaml` | `0` |
| `.env` tidak di-commit | `grep -cx '.env' ../toko/.gitignore` | `1` |
| Dockerfile | `grep -cE '^(FROM\|COPY\|USER\|ENTRYPOINT)' ../toko/Dockerfile` | `4` atau lebih |
| Kode produksi utuh | `for f in $REPO/modules/5-06-automation-api/aset/app/*.java; do cmp "$f" ../toko/src/main/java/lab/idp/toko/$(basename $f); done; echo selesai` | Tanpa keluaran `differ`, hanya `selesai` |
| Properti dan skema utuh | `for f in application.properties schema.sql; do cmp ../toko/src/main/resources/$f $REPO/modules/5-06-automation-api/aset/$f; done; echo selesai` | Tanpa `differ`, hanya `selesai` |
| Tidak ada sisa mutasi | `find .. -name '*.bak' -o -name '*.asli' \| wc -l \| tr -d ' '` | `0` |
| Lingkungan bersih | `docker ps -a --filter name=idp-lab-5-06 -q \| wc -l \| tr -d ' '; docker volume ls -q --filter name=idp-lab-5-06 \| wc -l \| tr -d ' '` | `0` dan `0` |
| Tabel level terisi | `grep -cE '^. (Unit service\|Unit controller\|Unit repository\|Integration\|Automation API)' CATATAN.md` | `5` |
| Tabel tanpa placeholder | `grep -c '\.\.\.' CATATAN.md` | `0` |
| Aturan memilih level | `grep -ciE 'logika\|kontrak\|SQL\|sambungan\|rilisan' CATATAN.md` | `5` atau lebih |
| Mutasi dan waktu dicatat | `grep -ci 'mutasi' CATATAN.md; grep -ci 'detik' CATATAN.md; grep -ci 'pipeline' CATATAN.md` | Tiga angka, masing-masing `1` atau lebih |

Pemeriksaan ini mekanis. Mentor tetap membaca `AlurOrderTest.java`, `smoke.sh`, dan `CATATAN.md`
untuk hal yang tidak bisa di-grep: tiap tes menegaskan hasil lewat HTTP (status dan satu field
bermakna), skenario gagal menegaskan status order tetap `BARU` lewat `GET` dan jumlah panggilan
gateway tepat dua, stub memakai jumlah unik dan dihapus di `finally`, `smoke.sh` menyentuh
database dan gateway lewat alurnya (bukan hanya health), dan kode keluarnya benar di tiga
keadaan (lolos, app mati, host asing). Baca `CATATAN.md`: apakah kolom "yang di-mock" untuk
automation API jujur ("tidak ada, atau stub outbound"), apakah hasil ketiga mutasi disertai
tes penangkapnya, dan apakah kalimat "yang tidak dibuktikan" menunjuk ke level di bawah
(5-02 sampai 5-05) untuk validasi dan aturan bisnis.
