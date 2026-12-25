---
id: 5-04
title: Unit Test Repository: Slice Data dengan Database Nyata (Testcontainers)
summary: Menguji query, constraint, mapping, paging, dan jumlah SQL repository Spring Data di PostgreSQL asli yang berjalan di container (Testcontainers dan slice data), memahami kenapa H2 dan mock tidak cukup, dan menjaga data antar tes tetap terisolasi.
track: 5
level: W
env: any
est_time: 270m
prereqs: [5-01, 4-03, 3-02]
status: draft
---

# Unit Test Repository: Slice Data dengan Database Nyata (Testcontainers)

Folder modul: `modules/5-04-unit-test-repository/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan **Docker yang
sedang berjalan** (Testcontainers memerlukan Docker daemon). Windows: pakai WSL2 dengan
integrasi Docker. Modul ini **tidak** butuh database dari 3-01 dan tidak menjalankan
server: tiap tes membawa PostgreSQL-nya sendiri dan membuangnya sesudah selesai.
Unduhan Maven dan image PostgreSQL pertama bisa makan beberapa menit, jadi mulai dari
Persiapan. Dari 5-01 kamu sudah punya JUnit dan AssertJ. Dari 4-03 kamu tahu entity,
persistence context, dan lazy loading. Dari 3-02 kamu kenal skema `customers`, `orders`,
`order_items`. Modul 5-02 (K5) menjanjikan bahwa bug SQL yang lolos tes service ber-mock
tertangkap di sini. Kita tepati janji itu di Break-it.

**Level tes modul ini:** unit repository (slice data). **Yang nyata:** query, constraint,
mapping, dan database PostgreSQL asli di container. **Yang di-mock:** tidak ada. **Menjawab:**
"SQL dan skemanya benar?" Dipilih saat bug yang dicari ada di query, constraint, atau
pemetaan entity ke tabel. Tesnya lebih lambat dari tes service (kurang lebih detik, bukan
milidetik), tetapi satu-satunya yang menjalankan SQL kita.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin,
sajikan tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom
pertama). Tes yang menjadi target belajar ditulis mentee sendiri. Jangan membocorkan
isi suite acuan lab sebelum ia mencoba. Banyak tutorial memakai `@DataJpaTest` dengan H2
tertanam, `@Testcontainers` + `@DynamicPropertySource`, kelas dari paket lama, dan modul
Testcontainers dengan nama lama (`postgresql`). Di versi referensi: anotasi slice ada di paket
`org.springframework.boot.data.jpa.test.autoconfigure`, `@AutoConfigureTestDatabase` di
`org.springframework.boot.jdbc.test.autoconfigure`, `TestEntityManager` di
`org.springframework.boot.jpa.test.autoconfigure`, kelas container di
`org.testcontainers.postgresql.PostgreSQLContainer`, dan koneksi disambung dengan
`@ServiceConnection`. Jangan menyebut versi library. Image PostgreSQL diambil dari variabel
lingkungan `PG_TAG` (isi dari README). Tes berjalan di Maven dengan `./mvnw`.

## Persiapan (sekali saja, sebelum K1)

Isi tiga variabel dari tabel "Versi referensi" di `README.MD` dan lokasi repo, buat project,
lalu salin entity, repository, skema, dan properti tes. `REPO` adalah folder repo mentoring
ini. Docker harus hidup: `docker info` tidak boleh error.
```
mkdir -p ~/labs/spring/5-04 && cd ~/labs/spring/5-04
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README, versi PostgreSQL>
export REPO=<folder repo mentoring ini>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=data-jpa,postgresql,testcontainers,h2 -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm src/test/java/lab/idp/toko/*.java
cp $REPO/modules/5-04-unit-test-repository/aset/main/*.java src/main/java/lab/idp/toko/
mkdir -p src/test/resources
cp $REPO/modules/5-04-unit-test-repository/aset/schema.sql $REPO/modules/5-04-unit-test-repository/aset/application.properties src/test/resources/
docker image inspect postgres:$PG_TAG > /dev/null 2>&1 || docker pull postgres:$PG_TAG
./mvnw -q -DskipTests test-compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
tr ':' '\n' < cp.txt | grep -oE 'testcontainers-postgresql|spring-boot-data-jpa-test|spring-boot-testcontainers|hibernate-core' | sort -u
```
Hasil: tanpa `BUILD FAILURE`, lalu empat nama: `hibernate-core`, `spring-boot-data-jpa-test`,
`spring-boot-testcontainers`, `testcontainers-postgresql`. Variabel `PG_TAG` harus terisi di
**tiap terminal** tempat kamu menjalankan tes (tes membacanya lewat `System.getenv`).
Kita menghapus tes bawaan Initializr karena ia memakai image `latest` dan tidak kita perlukan.
Empat berkas di `aset/main` adalah kode produksi yang kita uji: `Customer`, `Order`,
`OrderItem` (entity), serta `CustomerRepository` dan `OrderRepository` (repository Spring Data
dengan query turunan, `@Query`, JOIN FETCH, paging, dan satu query native). `schema.sql` adalah
skema PostgreSQL yang sama dengan produksi, lengkap dengan UNIQUE, CHECK, dan FK.
Baca `OrderRepository` dan `schema.sql` sampai kamu bisa menceritakan tiap query dan constraint.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-kenapa-database-nyata.md`, `k2-testcontainers.md`, `k3-slice-data.md`, `k4-menguji-query.md`, `k5-ukur-n-plus-satu.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim punya tes service dengan Mockito, coverage tinggi, semuanya hijau. Rilis hari Jumat.
Senin ada tiga laporan. Scheduler membatalkan pesanan yang baru dibuat lima menit lalu dan
membiarkan pesanan tiga hari lalu. Pendaftaran pelanggan kedua dengan email yang sama
menghasilkan error 500, bukan pesan yang rapi, karena tidak ada yang tahu constraint mana yang
bereaksi. Dan halaman daftar pesanan lambat karena satu request menembak ratusan query kecil.
Developer menyalin query ke tes dengan H2 tertanam: hijau. Di PostgreSQL staging: gagal, karena
sintaks `interval` berbeda dan H2 tidak punya CHECK yang sama.

Tiga bug, satu akar: kita tidak pernah menjalankan SQL kita pada database yang sama dengan
produksi di dalam tes.

**Pertanyaan pemantik:** kalau tesmu tidak pernah menjalankan satu pun query, apa yang
sebenarnya sudah dibuktikan, dan database apa yang layak dipakai untuk membuktikan sisanya?

## Gambaran besar

```
  H2 dan mock vs PostgreSQL asli: apa yang berbeda, apa harganya   ← K1
      ▼
  Testcontainers: container per kelas, @ServiceConnection          ← K2
      ▼
  slice data: @DataJpaTest, skema, ddl-auto=validate, isolasi      ← K3
      ▼
  menguji query, constraint, paging, @Version                      ← K4  (lab)
      ▼
  mengukur jumlah SQL (N+1) sebagai tes regresi [S]                ← K5
```

Tabel level (sama di semua modul Track 5), dengan baris yang kita kerjakan di sini:

| Level | Nyata | Di-mock | Menjawab |
|---|---|---|---|
| Unit service (5-02) | logika service | repository, outbound | aturan bisnis |
| Unit controller (5-03) | routing, JSON, validasi, error | service | kontrak HTTP |
| **Unit repository (modul ini)** | query, constraint, DB nyata | tidak ada | SQL dan skema |
| Integration (5-05) | semua layer, DB nyata | hanya outbound | layer bekerja bersama |
| Automation API (5-06) | service di Compose, lewat HTTP | tidak ada (atau stub outbound) | rilisan memenuhi kontrak |

Satu tes repository yang baik memakai skema yang sama dengan produksi, menyiapkan datanya
sendiri, **tidak bergantung pada tes lain**, memaksa query benar-benar jalan (bukan dilayani
cache persistence context), dan menegaskan hasil yang bisa salah kalau SQL-nya salah.

## Catatan mentor
TODO(mentor): cerita insiden nyata (tes hijau di H2 tetapi gagal di staging, atau query
kedaluwarsa yang terbalik).

## Rujukan
- Dokumentasi Spring Boot: "Testing", bagian "Auto-configured Data JPA Tests" dan
  "Testcontainers". TODO(verify): URL
- Dokumentasi Testcontainers untuk Java: modul PostgreSQL dan siklus hidup container.
  TODO(verify): URL
- Dokumentasi Hibernate: bagian Statistics (`generate_statistics`). TODO(verify): URL
- Dokumentasi Spring Data JPA: query methods, `@Query`, dan paging. TODO(verify): URL
