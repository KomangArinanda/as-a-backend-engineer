---
id: 5-02
title: Unit Test Service dengan Mockito: Mock Repository dan Outbound
summary: Menguji aturan bisnis service tanpa database dan tanpa HTTP, memakai Mockito dengan benar (mock, stub, verify, captor, strict stubs), merancang kode yang mudah diuji, menolak over-mocking, dan tahu persis apa yang tidak dibuktikan mock repository (SQL).
track: 5
level: W
env: any
est_time: 270m
prereqs: [5-01]
status: draft
---

# Unit Test Service dengan Mockito: Mock Repository dan Outbound

Folder modul: `modules/5-02-unit-test-service/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan `python3`.
Windows: pakai WSL2. Latihan dan tugas mandiri **tidak** butuh Docker dan tidak menjalankan
server. Hanya Break-it skenario 2 memakai Docker Compose untuk membuktikan satu query.
Unduhan Maven pertama bisa makan beberapa menit, jadi mulai dari Persiapan.
Dari 5-01 kamu sudah punya JUnit, AssertJ, Given/When/Then, dan `Clock`. Dari 4-01 kamu
tahu constructor injection. Di sini tidak ada konteks Spring: semua tes memakai JUnit
dan Mockito saja.

**Level tes modul ini:** unit service. **Yang nyata:** logika `OrderService` (dan
`HitungOrder`). **Yang di-mock:** `OrderRepository` dan `PaymentClient`. **Menjawab:**
"aturan bisnisnya benar?" Dipilih saat bug yang dicari ada di logika. Mock repository tidak
menguji SQL (K5, 5-04).

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin,
sajikan tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom
pertama). Tes yang menjadi target belajar ditulis mentee sendiri. Jangan membocorkan
isi suite acuan lab sebelum ia mencoba. Banyak tutorial memakai `@MockBean` (lama) dan
JUnit 4 (`@RunWith(MockitoJUnitRunner.class)`). Yang dipakai di sini adalah
`@ExtendWith(MockitoExtension.class)`. `@MockBean` tidak dipakai di modul ini karena tidak
ada konteks Spring (penggantinya, `@MockitoBean`, muncul di 5-03). Jangan menyebut versi
library: versinya dikelola Boot lewat starter test. Peringatan `Mockito is currently
self-attaching` dan `Java agent has been loaded dynamically` muncul di JDK baru: itu
peringatan, bukan kegagalan. TODO(verify): cara resmi memasang Mockito sebagai agent di Maven
supaya peringatan hilang.

## Persiapan (sekali saja, sebelum K1)

Isi tiga variabel dari tabel "Versi referensi" di `README.MD` dan lokasi repo, buat project,
lalu salin kelas yang akan kita uji (domain pesanan, repository, client pembayaran).
`REPO` adalah folder repo mentoring ini.
```
mkdir -p ~/labs/spring/5-02 && cd ~/labs/spring/5-02
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export REPO=<folder repo mentoring ini>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm -r src/test
mkdir -p src/test/java/lab/idp/toko src/test/java/lab/idp/latihan
cp $REPO/modules/5-02-unit-test-service/aset/*.java src/main/java/lab/idp/toko/
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
tr ':' '\n' < cp.txt | grep -oE 'mockito-core|mockito-junit-jupiter|assertj-core|junit-jupiter-api' | sort -u
```
Hasil: tanpa `BUILD FAILURE`, lalu empat nama: `assertj-core`, `junit-jupiter-api`,
`mockito-core`, `mockito-junit-jupiter`. Starter test dari Initializr sudah membawa semuanya.
Enam kelas di `aset/` adalah kode produksi yang kita uji: `HitungOrder` (dari 5-01),
`Pesanan`, `OrderRepository`, `PaymentClient`, `OrderService`, dan `JdbcOrderRepository`
(implementasi asli repository, yang **tidak** dijalankan di modul ini). Baca `OrderService`
sampai kamu bisa menceritakan tiap method tanpa melihatnya.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-test-double.md`, `k2-mockito.md`, `k3-aturan-bisnis.md`, `k4-desain-teruji.md`, `k5-mock-bukan-sql.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim menulis tes untuk `OrderService` dengan Mockito. Semua method tercakup, coverage tinggi,
dan setiap tes punya `verify`. Seminggu setelah rilis ada dua laporan. Stok barang terus
berkurang tiap pembayaran ditolak, padahal seharusnya kembali. Dan pesanan yang baru dibuat
ikut dibatalkan oleh scheduler kedaluwarsa. Developer membuka tesnya: untuk kasus pertama, tes
ada dan hijau, tetapi `verify`-nya menerima angka apa pun. Untuk kasus kedua, tesnya memang
benar: yang salah ada di SQL, dan SQL tidak pernah dijalankan di tes itu.

Dua kegagalan, dua akar berbeda: tes yang terlalu longgar di level yang tepat, dan level yang
salah untuk bug yang dicari.

**Pertanyaan pemantik:** kalau repository dan layanan pembayaran kamu ganti dengan tiruan,
apa yang masih kamu uji, dan apa yang tidak lagi?

## Gambaran besar

```
  test double: dummy, stub, spy, fake, mock; state vs interaksi    ← K1
      ▼
  Mockito: @Mock, when/thenReturn, verify, captor, strict stubs    ← K2
      ▼
  aturan bisnis OrderService: sukses, gagal, kompensasi, tepi      ← K3  (lab)
      ▼
  desain yang mudah diuji, dan kapan mock berlebihan               ← K4
      ▼
  kenapa mock repository tidak menguji SQL [S]                     ← K5
```

Tabel level (sama di semua modul Track 5), dengan baris yang kita kerjakan di sini:

| Level | Nyata | Di-mock | Menjawab |
|---|---|---|---|
| **Unit service (modul ini)** | logika service | repository, outbound | aturan bisnis |
| Unit controller (5-03) | routing, JSON, validasi, error | service | kontrak HTTP |
| Unit repository (5-04) | query, constraint, DB nyata | tidak ada | SQL dan skema |
| Integration (5-05) | semua layer, DB nyata | hanya outbound | layer bekerja bersama |
| Automation API (5-06) | service di Compose, lewat HTTP | tidak ada (atau stub outbound) | rilisan memenuhi kontrak |

Satu tes service yang baik cepat (milidetik, kurang lebih, bergantung mesinmu), menegaskan
**perilaku yang terlihat dari luar**, dan bisa gagal kalau aturan bisnisnya dilanggar.

## Catatan mentor
TODO(mentor): cerita insiden nyata (tes mock yang hijau padahal bug lolos, atau tes yang
merah di tiap refactor).

## Rujukan
- Dokumentasi Mockito: halaman kelas `Mockito`, `ArgumentCaptor`, dan `MockitoExtension`.
  TODO(verify): URL
- Dokumentasi AssertJ: "Core assertions guide". TODO(verify): URL
- Panduan pengguna JUnit: bab "Extension Model". TODO(verify): URL
- Martin Fowler, "Mocks Aren't Stubs" (pembeda jenis test double). TODO(verify): URL
