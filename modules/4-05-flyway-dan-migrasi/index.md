---
id: 4-05
title: Migrasi Skema dengan Flyway: Versi, Checksum, dan Insiden
summary: Mengelola perubahan skema lewat skrip migrasi berversi di Spring Boot, menyusun migrasi aditif yang aman, membaca riwayat dan checksum, menangani checksum mismatch dan migrasi gagal, memahami bahaya baseline dan clean, serta membuat index online lewat migrasi.
track: 4
level: W
env: any
est_time: 240m
prereqs: [3-01, 4-03]
status: draft
---

# Migrasi Skema dengan Flyway: Versi, Checksum, dan Insiden

Folder modul: `modules/4-05-flyway-dan-migrasi/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan Docker Compose.
Windows: pakai WSL2. Modul ini butuh PostgreSQL dari 3-01 (folder `~/labs/db`). Semua percobaan
memakai **database baru** yang kamu buat sendiri (`fly_*` dan `idptoko*`), jadi data modul lain
tidak tersentuh. Dari 4-03 kamu sudah tahu entity dan `ddl-auto=validate`. Unduhan Maven pertama
bisa makan beberapa menit, jadi mulai dari Persiapan selagi kita ngobrol. Aplikasi lab tidak
membuka port: ia migrasi, mencetak satu baris, lalu berhenti.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan
tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan
membocorkan solusi lab dan Break-it sebelum ia mencoba. Koreksi terhadap slide: (1)
`baseline-on-migrate: true` bukan pengaturan standar, ia berbahaya (K5). (2) Di versi referensi
Flyway butuh **starter** Flyway dan modul database PostgreSQL terpisah (K2). (3) Index
`CONCURRENTLY` tidak cukup dengan `executeInTransaction=false`: tanpa
`spring.flyway.postgresql.transactional-lock=false` aplikasi menggantung (K6).
`TODO(mentor)`: cerita insiden nyata (deploy gagal gara-gara skrip lama diedit).

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
cd ~/labs/db
docker compose up -d --wait
mkdir -p ~/labs/spring/4-05 && cd ~/labs/spring/4-05
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=data-jpa,flyway,postgresql -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm -r src/test
cp $REPO/modules/4-05-flyway-dan-migrasi/aset/bantu/*.java $REPO/modules/4-05-flyway-dan-migrasi/aset/entitas/Customer.java src/main/java/lab/idp/toko/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=toko
spring.main.banner-mode=off
spring.main.web-application-type=none

spring.datasource.url=jdbc:postgresql://localhost:${DB_PORT}/${DB_NAME}
spring.datasource.username=${DB_USER:idp}
spring.datasource.password=${DB_PASSWORD}

spring.jpa.hibernate.ddl-auto=validate
logging.level.root=WARN
logging.level.org.flywaydb=INFO
logging.pattern.console=%msg%n
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Hasil: tanpa `BUILD FAILURE`. `Siap.java` hanya mencetak `>> aplikasi start: OK`.
`Perawatan.java` menjalankan `info`, `repair`, atau `clean` lewat `--perawatan=...`.

Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`DB_PORT` kosong di `.env`
berarti bawaan `55432`):
```
cd ~/labs/spring/4-05
export DB_PORT=$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2); export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)
pm() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d "$DB_NAME" -v ON_ERROR_STOP=1 "$@"); }
admin() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -q "$@"); }
dbbaru() { admin -c "DROP DATABASE IF EXISTS $1 WITH (FORCE)" -c "CREATE DATABASE $1" && export DB_NAME=$1; }
salin() { admin -c "DROP DATABASE IF EXISTS $2 WITH (FORCE)" -c "CREATE DATABASE $2 TEMPLATE $1" && export DB_NAME=$2; }
build() { rm -rf target/classes/db; ./mvnw -q -DskipTests compile; }
lari() { java -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication "$@" > run.log 2>&1; grep -E '^(>>|Migrating|Successfully (applied|repaired|baselined)|Schema "public"|Detected|Migration checksum|Migration of|Message|->|Invalid SQL)|Schema.validation|Flyway[A-Za-z]*Exception' run.log | sed 's/.*Exception: //' | awk '!ada[$0]++' | cut -c1-120; }
riwayat() { pm -c "SELECT installed_rank AS rank, version, description, type, checksum, success FROM flyway_schema_history ORDER BY installed_rank"; }
```
`dbbaru` membuat database kosong dan mengarahkan aplikasi ke sana. `salin` menyalin database
(untuk latihan insiden). Keduanya **menghapus** database tujuan, jadi hanya untuk nama `fly_*` dan
`idptoko*`. `build` membuang skrip lama di `target/` supaya berkas yang kamu hapus tidak ikut
jalan. `lari` menjalankan aplikasi, menyimpan log penuh di `run.log`, dan menampilkan baris penting.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-skema-sebagai-kode.md`, `k2-flyway-di-spring-boot.md`, `k3-migrasi-aman.md`, `k4-insiden.md`, `k5-baseline-dan-clean.md`, `k6-index-online.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Aplikasi jalan di laptop, lalu gagal start di staging: `missing column`. Ternyata seseorang
menambah kolom dengan tangan di laptopnya. Di tim lain, `ddl-auto=update` "membantu" selama
berbulan-bulan, dan sekarang tidak ada yang tahu persis bentuk skema produksi. Tidak ada riwayat,
tidak ada review, tidak bisa membuat ulang database dari nol.

**Pertanyaan pemantik:** kalau database produksi hilang dan kamu hanya punya repo kode, bisakah
kamu membangun skema yang **sama persis**? Dari mana kamu tahu perubahan mana yang sudah jalan?

## Gambaran besar

```
  V1__*.sql, V2__*.sql, R__*.sql  (di repo, di-review)          ← K1, K2
          │  saat start: bandingkan dengan flyway_schema_history
          ▼
  jalankan yang belum ──► catat versi + checksum ──► Hibernate validate
          │
  tambah, jangan ubah (expand lalu contract)                     ← K3
  checksum beda, skrip gagal, urutan terlambat ──► insiden       ← K4
  database berisi, atau perintah clean ──► hati-hati             ← K5
  index di tabel besar ──► CONCURRENTLY                          ← K6 [S]
```

Aturan emasnya satu: **skrip yang sudah jalan tidak diubah**. Perubahan berikutnya adalah skrip baru.

## Catatan mentor
TODO(mentor): cerita insiden nyata (`ddl-auto=update` atau skrip lama yang diedit).

## Rujukan
- Dokumentasi Flyway: "Migrations", "Commands" (`repair`, `baseline`, `clean`). TODO(verify): URL
- Dokumentasi Spring Boot: "Database Initialization", bagian Flyway. TODO(verify): URL
- Dokumentasi PostgreSQL: `CREATE INDEX`, bagian `CONCURRENTLY`. TODO(verify): URL
