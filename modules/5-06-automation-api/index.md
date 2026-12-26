---
id: 5-06
title: Automation API: Uji Black-Box ke Service yang Berjalan di Compose
summary: Menguji service yang dibangun sebagai image dan berjalan di Compose bersama PostgreSQL dan WireMock, lewat HTTP seperti klien sungguhan, dengan proyek tes terpisah, data tes yang unik, smoke dan regresi, serta penjaga agar tes tidak menembak lingkungan yang salah.
track: 5
level: W
env: any
est_time: 270m
prereqs: [5-05]
status: draft
---

# Automation API: Uji Black-Box ke Service yang Berjalan di Compose

Folder modul: `modules/5-06-automation-api/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan **Docker beserta
plugin Compose yang sedang berjalan**. Windows: pakai WSL2 dengan integrasi Docker. Modul ini
tidak memakai database dari 3-01. Compose milikmu membawa PostgreSQL, WireMock, dan service
sendiri, lalu `down -v` membuangnya. Unduhan Maven dan image pertama bisa makan beberapa menit,
jadi mulai dari Persiapan. Dari 5-05 kamu sudah kenal WireMock dan stub. Di sini WireMock berjalan
sebagai container, bukan di dalam JVM tes.

**Level tes modul ini:** automation API (black-box). **Yang nyata:** service yang dibangun sebagai
image dan dijalankan di Compose, database, jaringan antar container, konfigurasi dari variabel
lingkungan. **Yang di-mock:** tidak ada di dalam service. Pihak luar (payment gateway) boleh diganti
container WireMock. **Menjawab:** "Rilisan yang kita kirim memenuhi kontrak?" Dipilih saat bug yang
dicari hidup di artefak: image, konfigurasi, jaringan, migrasi. Jumlahnya paling sedikit dan
tiap tes paling lambat, jadi hanya jalur penting yang diuji.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Berkas yang menjadi
target belajar (Dockerfile, `compose.yaml`, kelas tes) ditulis mentee sendiri. Jangan membocorkan
solusi tiga skenario lab dan `smoke.sh` sebelum ia mencoba. Di versi referensi paket Jackson untuk
JSON adalah `tools.jackson.databind`, dan proyek tes memakai Spring Boot hanya sebagai `parent` untuk
mengelola versi JUnit, AssertJ, dan Jackson (tidak ada Spring di classpath tes). Image WireMock
bernama `wiremock/wiremock`, tagnya mengikuti nomor rilis. Healthcheck memakai `curl`, yang ada di
image `eclipse-temurin` dan image WireMock. Jangan menyebut versi library. Port: app `58560`, database
`56456`, WireMock `56457`, project Compose `idp-lab-5-06`.

## Persiapan (sekali saja, sebelum K1)

Isi variabel dari tabel "Versi referensi" di `README.MD`. `REPO` adalah folder repo mentoring ini.
Docker harus hidup: `docker info` tidak boleh error.
```
mkdir -p ~/labs/spring/5-06/toko && cd ~/labs/spring/5-06/toko
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README, versi PostgreSQL>
export REPO=<folder repo mentoring ini>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,spring-restclient,data-jpa,postgresql,validation,actuator -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm -rf src/test
A=$REPO/modules/5-06-automation-api/aset
cp $A/app/*.java src/main/java/lab/idp/toko/
cp $A/application.properties $A/schema.sql src/main/resources/
cp -R $A/wiremock .
./mvnw -q -DskipTests package
ls target/toko-*.jar
```
Image WireMock tidak ikut BOM Boot. Kita cari nomor rilis stabil terbaru dari Maven Central
(pola ini membuang versi beta dan RC), lalu memakainya sebagai tag image:
```
export WIREMOCK_TAG=$(curl -s https://repo.maven.apache.org/maven2/org/wiremock/wiremock-standalone/maven-metadata.xml | grep -oE '<version>[0-9]+\.[0-9]+\.[0-9]+</version>' | tail -1 | sed 's/<[^>]*>//g')
echo "WireMock: $WIREMOCK_TAG"
docker pull wiremock/wiremock:$WIREMOCK_TAG > /dev/null && echo "image gateway ok"
docker image inspect postgres:$PG_TAG > /dev/null 2>&1 || docker pull postgres:$PG_TAG
docker pull eclipse-temurin:$JAVA_VERSION-jre > /dev/null && echo "image runtime ok"
```
Hasil: `target/toko-0.0.1-SNAPSHOT.jar` (nama persis bisa berbeda), `WireMock:` dan nomor
versi stabil, `image gateway ok`, dan `image runtime ok`. TODO(verify): tag Docker WireMock
mengikuti nomor rilis Maven Central pada saat modul ini ditulis. Kalau `docker pull` gagal,
lihat daftar tag di Docker Hub dan tulis di Catatan untuk maintainer.

`aset/app` adalah service yang kita uji: aplikasi toko dari 5-05, ditambah `POST /customers`
dan `POST /orders/{id}/batal` supaya tes black-box bisa membuat datanya sendiri lewat HTTP.
Baca `application.properties`: semua rahasia dan alamat datang dari variabel lingkungan.
Skema (`schema.sql`) memakai `IF NOT EXISTS`, jadi service aman di-restart tanpa menghapus data.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-beda-dengan-integration.md`, `k2-lingkungan-compose.md`, `k3-proyek-tes-terpisah.md`, `k4-data-dan-idempotensi.md`, `k5-smoke-vs-regresi.md`, `k6-kontrak.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Semua level di bawah sudah hijau: tes service, controller, repository, dan integrasi dengan
WireMock. Rilis Jumat sore. Senin, tim operasi bilang: setiap pembayaran yang lambat terasa
menggantung dua detik penuh, padahal kita menetapkan batas setengah detik. Tidak ada tes yang
salah. Di Compose produksi, variabel lingkungan untuk timeout salah ketik, jadi service diam-diam
memakai nilai bawaan. Tes integrasi memakai `application-test.properties`, bukan konfigurasi yang
dikirim ke produksi, jadi ia tidak mungkin melihatnya.

Ada kelompok bug yang hanya hidup di **artefak yang dirilis**: nama variabel lingkungan, isi image,
port, urutan start, migrasi skema. Satu-satunya cara menangkapnya adalah menjalankan artefak itu
dan memanggilnya seperti klien.

**Pertanyaan pemantik:** kalau seluruh kode sudah punya tes, bug apa yang masih bisa lolos ke
produksi, dan bagaimana kamu menguji sesuatu yang kamu tidak boleh sentuh kodenya?

## Gambaran besar

```
  beda dengan integration test, tabel lima level lengkap             ← K1
      ▼
  Dockerfile, Compose, healthcheck, --wait, .env                      ← K2
      ▼
  proyek tes terpisah, URL dari env, alur buat-bayar-ambil-batalkan   ← K3
      ▼
  data unik tiap tes, bisa diulang, penjaga lingkungan                ← K4  (lab)
      ▼
  smoke kecil dan cepat, regresi lebih lebar, kode keluar             ← K5
      ▼
  bentuk respons sebagai kontrak [S]                                  ← K6
```

Tabel level (sama di semua modul Track 5), dengan baris yang kita kerjakan di sini:

| Level | Nyata | Di-mock | Menjawab |
|---|---|---|---|
| Unit service (5-02) | logika service | repository, outbound | aturan bisnis |
| Unit controller (5-03) | routing, JSON, validasi, error | service | kontrak HTTP |
| Unit repository (5-04) | query, constraint, DB nyata | tidak ada | SQL dan skema |
| Integration (5-05) | semua layer, DB nyata | hanya outbound | layer bekerja bersama |
| **Automation API (modul ini)** | service di Compose, lewat HTTP | tidak ada (atau stub outbound) | rilisan memenuhi kontrak |

Catatan: "outbound" di tabel ini berarti pihak luar HTTP (WireMock di 5-05). Outbound Kafka tidak di-mock di integration test: ia memakai broker nyata (Testcontainers), lihat 7-07.

Tes automation yang baik tidak tahu isi kode service. Ia hanya tahu URL dan kontrak. Ia membuat
datanya sendiri, tidak bergantung pada tes lain, bisa diulang pada lingkungan yang sama, dan
menolak jalan kalau diarahkan ke lingkungan yang bukan miliknya.

## Catatan mentor
TODO(mentor): cerita insiden nyata (variabel lingkungan salah nama di produksi, atau tes
regresi yang menulis data ke staging bersama).

## Rujukan
- Dokumentasi Docker Compose: `depends_on` dengan `condition`, `healthcheck`, dan
  `docker compose up --wait`. TODO(verify): URL
- Dokumentasi Spring Boot: "Externalized Configuration" (relaxed binding dari variabel
  lingkungan) dan Actuator health. TODO(verify): URL
- Dokumentasi WireMock: admin API (`/__admin/mappings`, `/__admin/requests/count`) dan
  `fixedDelayMilliseconds`. TODO(verify): URL
- Dokumentasi JUnit 5: `@Tag` dan filter lewat Surefire (`groups`). TODO(verify): URL
