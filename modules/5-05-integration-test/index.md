---
id: 5-05
title: Integration Test: Semua Layer Nyata, Hanya Outbound di-Mock (WireMock)
summary: Menguji controller, service, repository, dan PostgreSQL asli berjalan bersama dalam satu aplikasi Spring Boot, dengan satu-satunya pihak luar (payment gateway HTTP) diganti WireMock, termasuk kegagalan outbound, rollback, dan isolasi data antar tes.
track: 5
level: W
env: any
est_time: 300m
prereqs: [5-02, 5-03, 5-04]
status: draft
---

# Integration Test: Semua Layer Nyata, Hanya Outbound di-Mock (WireMock)

Folder modul: `modules/5-05-integration-test/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, `awk`, dan **Docker yang
sedang berjalan** (Testcontainers memerlukan Docker daemon). Windows: pakai WSL2 dengan integrasi
Docker. Modul ini tidak butuh database dari 3-01 dan tidak menjalankan server sendiri: tiap run
tes membawa PostgreSQL-nya dan WireMock-nya, lalu membuangnya. Unduhan Maven dan image pertama
bisa makan beberapa menit, jadi mulai dari Persiapan. Dari 5-02 kamu tahu Mockito dan batasnya.
Dari 5-03 kamu tahu slice web. Dari 5-04 kamu tahu Testcontainers dan `@ServiceConnection`.

**Level tes modul ini:** integration. **Yang nyata:** controller, service, repository, transaksi,
mapping, konfigurasi, dan PostgreSQL asli. **Yang di-mock:** hanya outbound HTTP (`PaymentClient`
ke payment gateway), lewat WireMock. **Menjawab:** "Layer bekerja bersama?" Dipilih saat bug yang
dicari ada di sambungan antar layer: transaksi dan rollback, konfigurasi, serialisasi lintas
batas, dan reaksi aplikasi terhadap kegagalan pihak luar. Jumlahnya sedikit dan hanya jalur
penting, karena tiap tes lebih mahal (kurang lebih detik, bukan milidetik).

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Tes yang menjadi
target belajar ditulis mentee sendiri. Jangan membocorkan isi suite acuan lab sebelum ia mencoba.
Banyak tutorial memakai `TestRestTemplate` dari paket lama, `@MockBean`, WireMock lewat
`@Rule`, atau `@AutoConfigureWireMock`. Di versi referensi: `RestTestClient` ada di
`org.springframework.test.web.servlet.client` dan diaktifkan dengan `@AutoConfigureRestTestClient`
(`org.springframework.boot.resttestclient.autoconfigure`); `TestRestTemplate` pindah ke
`org.springframework.boot.resttestclient` dan butuh `@AutoConfigureTestRestTemplate`; kelas container
di `org.testcontainers.postgresql.PostgreSQLContainer`. Klien HTTP `RestClient` baru tersedia kalau
dependency `spring-restclient` ikut di Initializr (tanpanya bean `RestClient.Builder` tidak ada).
Initializr **tidak** punya WireMock: kita menambahkannya sendiri (lihat Persiapan). Jangan menyebut
versi library. Image PostgreSQL dari variabel lingkungan `PG_TAG`. Tes berjalan dengan `./mvnw`.

## Persiapan (sekali saja, sebelum K1)

Isi variabel dari tabel "Versi referensi" di `README.MD`. `REPO` adalah folder repo mentoring ini.
Docker harus hidup: `docker info` tidak boleh error.
```
mkdir -p ~/labs/spring/5-05 && cd ~/labs/spring/5-05
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README, versi PostgreSQL>
export REPO=<folder repo mentoring ini>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,spring-restclient,data-jpa,postgresql,validation,testcontainers -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm src/test/java/lab/idp/toko/*.java
A=$REPO/modules/5-05-integration-test/aset
cp $A/app/*.java src/main/java/lab/idp/toko/
cp $A/application.properties src/main/resources/application.properties
mkdir -p src/test/resources && cp $A/application-test.properties $A/schema.sql src/test/resources/
```
Langkah berikut memasang WireMock. Versi tidak dikelola BOM Boot, jadi kita cari sendiri versi
stabil terbaru dari Maven Central (pola ini membuang versi beta dan RC), lalu menyisipkan
dependency dari `aset/wiremock-dependency.xml` sebelum `</dependencies>`.
```
export WIREMOCK_VERSION=$(curl -s https://repo.maven.apache.org/maven2/org/wiremock/wiremock-standalone/maven-metadata.xml | grep -oE '<version>[0-9]+\.[0-9]+\.[0-9]+</version>' | tail -1 | sed 's/<[^>]*>//g')
echo "WireMock: $WIREMOCK_VERSION"
awk 'FNR==NR{s=s $0 "\n"; next} /<\/dependencies>/{printf "%s", s} {print}' $A/wiremock-dependency.xml pom.xml > pom.new && mv pom.new pom.xml
sed -i.bak "s/WIREMOCK_VERSION/$WIREMOCK_VERSION/" pom.xml && rm pom.xml.bak
docker image inspect postgres:$PG_TAG > /dev/null 2>&1 || docker pull postgres:$PG_TAG
./mvnw -q -DskipTests test-compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
tr ':' '\n' < cp.txt | grep -oE 'wiremock-standalone|spring-boot-resttestclient|spring-boot-testcontainers|testcontainers-postgresql|hibernate-core' | sort -u
```
Hasil: `WireMock:` diikuti nomor versi (bukan `beta`), tanpa `BUILD FAILURE`, lalu lima nama:
`hibernate-core`, `spring-boot-resttestclient`, `spring-boot-testcontainers`,
`testcontainers-postgresql`, `wiremock-standalone`. `PG_TAG` harus terisi di **tiap terminal**
tempat kamu menjalankan tes. TODO(verify): versi stabil WireMock yang cocok dengan Boot referensi
berubah dari waktu ke waktu. Kalau build gagal karena bentrok library, tulis di Catatan untuk maintainer.

`aset/app` adalah aplikasi lengkap yang kita uji: entity `Customer`, `Order`, `OrderItem`,
repository, `OrderService` (transaksi), `OrderController`, penanganan error, dan `PaymentClient`
(outbound HTTP dengan timeout dan retry). Baca `OrderService`, `PaymentClient`, dan `schema.sql`
sampai kamu bisa menceritakan alurnya. Tes bawaan Initializr kita hapus karena memakai image `latest`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-apa-yang-ditangkap.md`, `k2-springboottest-dan-container.md`, `k3-wiremock.md`, `k4-isolasi-data.md`, `k5-ketahanan-outbound.md`, `k6-profil-dan-kecepatan.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Semua tes hijau: service (Mockito), controller (slice web), repository (slice data). Rilis Jumat.
Senin ada dua laporan. Pelanggan membayar, gateway lambat dan timeout, lalu order muncul di
daftar dengan status `BARU` padahal tidak pernah selesai: order setengah jadi. Laporan kedua:
respons checkout bilang `DIBAYAR`, tetapi di database `BARU`. Tidak satu pun tes memanggil
service lewat transaksi sungguhan, jadi `@Transactional` yang tidak bekerja tidak terlihat.
Tidak satu pun tes membuat gateway lambat, jadi tidak ada yang tahu apa yang terjadi saat timeout.

Tiga level sebelumnya masing-masing benar di wilayahnya. Bug ini hidup di sambungan antar
layer dan di perbatasan dengan pihak luar.

**Pertanyaan pemantik:** kalau tiap layer sudah punya tesnya sendiri, bug apa yang masih bisa
lolos, dan bagaimana kamu menguji pihak luar tanpa memanggil pihak luar?

## Gambaran besar

```
  apa yang ditangkap integration test, dan berapa banyak yang cukup  ← K1
      ▼
  @SpringBootTest port acak, klien tes, container bersama            ← K2
      ▼
  WireMock: stub, verifikasi request, ganti URL klien                ← K3
      ▼
  isolasi data, bahaya @Transactional di tes                         ← K4
      ▼
  outbound gagal: 500, lambat, respons rusak, retry, rollback        ← K5  (lab)
      ▼
  profil tes, @DynamicPropertySource, Clock, kecepatan [S]           ← K6
```

Tabel level (sama di semua modul Track 5), dengan baris yang kita kerjakan di sini:

| Level | Nyata | Di-mock | Menjawab |
|---|---|---|---|
| Unit service (5-02) | logika service | repository, outbound | aturan bisnis |
| Unit controller (5-03) | routing, JSON, validasi, error | service | kontrak HTTP |
| Unit repository (5-04) | query, constraint, DB nyata | tidak ada | SQL dan skema |
| **Integration (modul ini)** | semua layer, DB nyata | hanya outbound | layer bekerja bersama |
| Automation API (5-06) | service di Compose, lewat HTTP | tidak ada (atau stub outbound) | rilisan memenuhi kontrak |

Catatan: "outbound" di tabel ini berarti pihak luar HTTP (WireMock di 5-05). Outbound Kafka tidak di-mock di integration test: ia memakai broker nyata (Testcontainers), lihat 7-07.

Tes integrasi yang baik memakai database dan konfigurasi yang sama dengan produksi, hanya
mengganti pihak luar, menyiapkan datanya sendiri, tidak bergantung pada tes lain, dan menegaskan
hasil di dua tempat: respons HTTP dan isi database.

## Catatan mentor
TODO(mentor): cerita insiden nyata (order setengah jadi karena timeout gateway, atau
`@Transactional` yang diam-diam tidak aktif).

## Rujukan
- Dokumentasi Spring Boot: "Testing", bagian `@SpringBootTest`, "Testing with a running
  server", dan "Testcontainers". TODO(verify): URL
- Dokumentasi Spring Framework: "Testing", bagian `RestTestClient` dan transaction management
  untuk tes. TODO(verify): URL
- Dokumentasi WireMock: stubbing, request verification, simulating faults, dan scenarios.
  TODO(verify): URL
