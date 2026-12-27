---
id: 4-06
title: REST API, Layering, DTO, MapStruct, dan Penjaga Arsitektur
summary: Membangun REST API berlapis (controller, service, repository) dengan metode dan status HTTP yang tepat, memisahkan DTO dari entity, memetakan dengan MapStruct, menjaga arah dependensi lewat ArchUnit, dan memberi pagination dengan bentuk respons yang stabil.
track: 4
level: W
env: any
est_time: 300m
prereqs: [3-01, 4-03, 4-04, 4-05]
status: draft
---

# REST API, Layering, DTO, MapStruct, dan Penjaga Arsitektur

Folder modul: `modules/4-06-layering-rest-dto/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.
Versi MapStruct dan ArchUnit (tidak dikelola Spring Boot) ada di `aset/versi.env`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, `python3`, dan Docker
Compose. Windows: pakai WSL2. Butuh PostgreSQL dari 3-01 (folder `~/labs/db`). Database
`idpspring` **dibuat ulang** di Persiapan, jadi isi dari 4-03/4-04 hilang. Aplikasi lab membuka
port `58060`. Unduhan Maven pertama bisa makan beberapa menit.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
solusi lab dan Break-it sebelum ia mencoba. Jangan mengajarkan JUnit: tes ArchUnit sudah
disediakan (Track 5). Koreksi terhadap slide: (1) processor MapStruct harus dipasang **sesudah**
Lombok di `annotationProcessorPaths` (K4). (2) Contoh slide `toEntity` menyerahkan pembuatan
order ke mapper; aturan bisnis tempatnya di service. (3) Versi referensi memakai Jackson seri
baru (package `tools.jackson`, anotasi tetap `com.fasterxml.jackson.annotation`).
`TODO(mentor)`: cerita insiden nyata (field internal bocor lewat API).

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/4-06-layering-rest-dto/aset
cd ~/labs/db && docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -c "DROP DATABASE IF EXISTS idpspring WITH (FORCE)" -c "CREATE DATABASE idpspring"
mkdir -p ~/labs/spring/4-06 && cd ~/labs/spring/4-06
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,data-jpa,flyway,postgresql,lombok -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/toko/TokoApplicationTests.java
S=src/main/java/lab/idp/toko
mkdir -p $S/entity $S/repository $S/controller src/main/resources/db/migration
cp $A/entity/*.java $S/entity/
cp $A/repository/*.java $S/repository/
cp $A/awal/OrderController.java $S/controller/
cp $A/db/*.sql src/main/resources/db/migration/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=toko
spring.main.banner-mode=off
server.port=${APP_PORT:58060}

spring.datasource.url=jdbc:postgresql://localhost:${DB_PORT}/idpspring
spring.datasource.username=${DB_USER:idp}
spring.datasource.password=${DB_PASSWORD}

spring.jpa.open-in-view=false
spring.jpa.hibernate.ddl-auto=validate
logging.level.org.hibernate.SQL=DEBUG
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` dan `A` juga; `DB_PORT`
kosong di `.env` berarti bawaan `55432`):
```
cd ~/labs/spring/4-06
export DB_PORT=$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2); export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)
export APP_PORT=58060
pm() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpspring -v ON_ERROR_STOP=1 "$@"); }
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  java -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    curl -s -o /dev/null localhost:$APP_PORT && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
```
`nyala` mengompilasi dari nol lalu menjalankan aplikasi di latar belakang (log di `app.log`),
`mati` menghentikan **hanya** proses itu, `api` mencetak body dan status. Cek cepat:
`nyala && api /api/v1/orders/1` menjawab `status 200`, lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-rest-dasar.md`, `k2-layering.md`, `k3-dto-vs-entity.md`, `k4-mapstruct.md`, `k5-archunit.md`, `k6-pagination.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Endpoint order "cuma 100 baris" dan jalan. Sebulan kemudian ada endpoint impor yang menyimpan
order tanpa batas nilai, aplikasi mobile menampilkan catatan internal pelanggan, dan mengganti
nama satu kolom database mematahkan klien.

**Pertanyaan pemantik:** kalau satu class menerima HTTP, memutuskan aturan, dan menulis ke
database, di mana aturanmu berlaku saat ada pintu masuk kedua?

## Gambaran besar

```
  klien ──HTTP/JSON──► controller ──► service ──► repository ──► database     ← K1, K2
                          │ DTO           │ entity tinggal di sini
                          └───────────────┴── mapper (dibangkitkan)           ← K3, K4
  arah panah dijaga tes: controller ✗ repository/entity, service ✗ controller ← K5
  daftar panjang ──► Pageable + bentuk halaman milik kita                     ← K6 [S]
```

## Catatan mentor
TODO(mentor): cerita insiden nyata (pintu masuk kedua yang melewati aturan).

## Rujukan
- Dokumentasi Spring Framework: "Annotated Controllers". TODO(verify): URL
- Dokumentasi MapStruct: "Configuration options" dan "Lombok". TODO(verify): URL
- ArchUnit User Guide. TODO(verify): URL
- RFC 9110 (semantik HTTP: metode dan status).
