---
id: 4-04
title: N+1 Query dan Strategi Fetching: JOIN FETCH, EntityGraph, Batch, dan Proyeksi
summary: Mendeteksi N+1 dengan bukti (statistik Hibernate dan log SQL), memilih perbaikan yang tepat (JOIN FETCH, EntityGraph, batch, dua langkah, proyeksi), mengenali paging di memori pada fetch koleksi, dan memahami kenapa open-in-view menyembunyikan masalah.
track: 4
level: W
env: any
est_time: 270m
prereqs: [4-03, 3-03]
status: draft
---

# N+1 Query dan Strategi Fetching: JOIN FETCH, EntityGraph, Batch, dan Proyeksi

Folder modul: `modules/4-04-n-plus-1-dan-fetching/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan Docker Compose.
Windows: pakai WSL2. Modul ini butuh PostgreSQL dari 3-01 (folder `~/labs/db`) dan database
`idpspring` (sama dengan 4-03; isinya akan diganti). Dari 4-03 kamu sudah tahu entity, LAZY,
proxy, dan persistence context. Dari 3-03 kamu sudah bisa membaca `EXPLAIN`. Unduhan Maven
pertama bisa makan beberapa menit, jadi mulai dari Persiapan selagi kita ngobrol.
Aplikasi lab menjalankan satu runner lalu berhenti sendiri. Hanya K6 yang membuka port
(`58040`), dan perintahnya mematikan proses itu lagi.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin,
sajikan tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom
pertama). Jangan membocorkan solusi lab dan Break-it sebelum ia mencoba. Koreksi terhadap
slide: (1) `SELECT DISTINCT` pada `join fetch` tidak perlu lagi (K2). (2) "`join fetch` =
satu query" tidak cukup: perhatikan baris yang dikirim dan pagination (K4). (3) Pada versi
referensi, pagination bersama fetch koleksi biasanya sudah dikerjakan di SQL; paging di
memori masih terjadi kalau urutan memakai kolom koleksi.
`TODO(mentor)`: cerita insiden nyata (halaman daftar yang menghabiskan pool koneksi).

## Persiapan (sekali saja, sebelum K1)

Database dari 3-01 harus jalan. Skema sama dengan 4-03, datanya dari modul ini: 50 pelanggan,
50 order (tiap order pelanggan berbeda), 125 item. `REPO` adalah folder repo mentoring ini.
```
export REPO=<folder repo mentoring ini>
cd ~/labs/db
docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -c "CREATE DATABASE idpspring"
mkdir -p sql && cp $REPO/modules/4-03-jpa-internals/aset/skema.sql $REPO/modules/4-04-n-plus-1-dan-fetching/aset/seed*.sql sql/   # seed-4-04.sql dan seed-besar.sql; seed.sql milik 4-03 tidak tertimpa
pm() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpspring -v ON_ERROR_STOP=1 "$@"); }
reseed() { pm -f /sql/seed-4-04.sql > /dev/null; }
besar() { pm -f /sql/seed-besar.sql > /dev/null; }
pm -f /sql/skema.sql > /dev/null
reseed
pm -c "SELECT (SELECT count(*) FROM customers) AS customers, (SELECT count(*) FROM orders) AS orders, (SELECT count(*) FROM order_items) AS items"
```
`CREATE DATABASE` gagal dengan "already exists" kalau kamu sudah mengerjakan 4-03. Itu aman.
Hasil terakhir: `50`, `50`, `125`. Tiga baris `NOTICE: ... does not exist, skipping` di jalan pertama itu normal. `reseed` mengembalikan data kecil, `besar` mengisi
20 ribu order dan 50 ribu item (beberapa detik).

Lalu project Spring. Isi dua variabel dari tabel "Versi referensi" di `README.MD`.
```
mkdir -p ~/labs/spring/4-04 && cd ~/labs/spring/4-04
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=data-jpa,postgresql,lombok,web -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm -r src/test
cp $REPO/modules/4-03-jpa-internals/aset/entitas/*.java $REPO/modules/4-04-n-plus-1-dan-fetching/aset/Customer.java src/main/java/lab/idp/toko/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=toko
spring.main.banner-mode=off
spring.main.web-application-type=none

spring.datasource.url=jdbc:postgresql://localhost:${DB_PORT}/idpspring
spring.datasource.username=${DB_USER:idp}
spring.datasource.password=${DB_PASSWORD}

spring.jpa.hibernate.ddl-auto=validate
spring.jpa.properties.hibernate.generate_statistics=true
logging.level.root=WARN
logging.level.org.hibernate.SQL=DEBUG
logging.pattern.console=%msg%n
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
```
Hasil: tanpa `BUILD FAILURE`. Lalu variabel dan fungsi bantu. Ketik ulang di tiap terminal
baru (`DB_PORT` kosong di `.env` berarti bawaan `55432`):
```
export DB_PORT=$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2); export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)
lari() { java -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication "$@" 2>&1; }
jalan() { lari "$@" | grep -E '^(>>|select|insert|update|delete|HHH)' | cut -c1-130; }
pm() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpspring -v ON_ERROR_STOP=1 "$@"); }
reseed() { pm -f /sql/seed-4-04.sql > /dev/null; }
besar() { pm -f /sql/seed-besar.sql > /dev/null; }
```
`lari` menjalankan aplikasi dan mencetak semua. `jalan` hanya menampilkan baris `>>`, SQL,
dan peringatan Hibernate. Angka `ms=` di keluaran berbeda di tiap mesin.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-mengenali-n-plus-1.md`, `k2-join-fetch.md`, `k3-entity-graph.md`, `k4-pagination.md`, `k5-proyeksi.md`, `k6-open-in-view.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Halaman daftar pesanan cepat di laptop, lalu lambat di produksi. Tidak ada error. Kodenya
hanya `findAll` dan sebuah loop. Di log database, satu request mengirim lebih dari seratus
query yang hampir sama. Rekan mengusulkan tiga obat: ubah semua relasi ke EAGER, pasang
cache, atau tambah index.

**Pertanyaan pemantik:** dari mana seratus query itu datang, dan bagaimana kamu
**membuktikan** jumlahnya sebelum memilih obat?

## Gambaran besar

```
  findAll ──► 1 query order ──► loop: getCustomer (N query) + getItems (N query)
                                   │  ukur: SQL=, entity=            ← K1
                                   ▼
        join fetch (K2)   @EntityGraph (K3)   proyeksi (K5)
                                   │
          pagination + koleksi ──► subquery, dua langkah, batch        ← K4
                                   │
          web: open-in-view menyembunyikan semuanya                    ← K6 [S]
```

Tidak ada satu obat untuk semua. Kamu memilih per pemakaian: daftar lengkap, halaman,
atau laporan. Urutan kerjanya selalu sama: **ukur, ubah, ukur lagi**.

## Catatan mentor
TODO(mentor): cerita insiden nyata (N+1 yang baru terasa sesudah data tumbuh).

## Rujukan
- Dokumentasi Hibernate ORM: "User Guide", bab Fetching dan Pagination. TODO(verify): URL
- Dokumentasi Spring Data JPA: "Reference", bab Entity Graph dan Projections. TODO(verify): URL
- Dokumentasi Spring Boot: "Data", bagian Open EntityManager in View. TODO(verify): URL
