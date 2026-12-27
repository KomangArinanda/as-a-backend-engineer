---
id: 4-07
title: Validasi Input dan Error Handling Terpusat dengan Problem Details
summary: Memvalidasi input di batas sistem dengan Bean Validation dan validator kustom, memetakan exception domain ke status HTTP yang tepat lewat satu handler Problem Details yang tidak membocorkan isi internal, dan mengubah API tanpa mematahkan klien.
track: 4
level: W
env: any
est_time: 270m
prereqs: [4-06]
status: draft
---

# Validasi Input dan Error Handling Terpusat dengan Problem Details

Folder modul: `modules/4-07-validasi-dan-error-handling/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, `python3`, dan Docker
Compose. Windows: pakai WSL2. Butuh PostgreSQL dari 3-01 (folder `~/labs/db`). Database
`idpspring` **dibuat ulang** di Persiapan, jadi isi dari modul sebelumnya hilang. Aplikasi lab
membuka port `58070`. Unduhan Maven pertama bisa makan beberapa menit.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
solusi lab dan Break-it sebelum ia mencoba. Koreksi terhadap slide: (1) standar yang berlaku
**RFC 9457**, menggantikan RFC 7807. (2) Contoh slide menyalin error ke `Map` per field, jadi
pesan kedua untuk field yang sama hilang; modul ini memakai daftar. (3) Contoh slide hanya
menangani dua exception; bawaan MVC diurus class dasar `ResponseEntityExceptionHandler`.
Proyek awal ada di `aset/awal/`: hasil 4-06 dengan mapper manual (tanpa MapStruct dan ArchUnit),
ditambah `GET /nomor/{orderNo}` dan `PUT /{id}/status` yang belum divalidasi.
`TODO(mentor)`: cerita insiden nyata (stack trace atau SQL bocor ke klien).

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/4-07-validasi-dan-error-handling/aset
cd ~/labs/db && docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -c "DROP DATABASE IF EXISTS idpspring WITH (FORCE)" -c "CREATE DATABASE idpspring"
mkdir -p ~/labs/spring/4-07 && cd ~/labs/spring/4-07
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,data-jpa,flyway,postgresql,lombok,validation -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/toko/TokoApplicationTests.java
S=src/main/java/lab/idp/toko
mkdir -p $S src/main/resources/db/migration
cp -R $A/awal/. $S/
cp $A/db/*.sql src/main/resources/db/migration/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=toko
spring.main.banner-mode=off
server.port=${APP_PORT:58070}

spring.datasource.url=jdbc:postgresql://localhost:${DB_PORT}/idpspring
spring.datasource.username=${DB_USER:idp}
spring.datasource.password=${DB_PASSWORD}

spring.jpa.open-in-view=false
spring.jpa.hibernate.ddl-auto=validate
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga; `DB_PORT` kosong
di `.env` berarti bawaan `55432`):
```
cd ~/labs/spring/4-07
export A=$REPO/modules/4-07-validasi-dan-error-handling/aset
export DB_PORT=$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2); export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)
export APP_PORT=${APP_PORT:-58070}
J='Content-Type: application/json'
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
Cek cepat: `nyala && api /api/v1/orders/1` menjawab `status 200`, lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-bean-validation.md`, `k2-validator-kustom.md`, `k3-problem-details.md`, `k4-status-dan-kebocoran.md`, `k5-evolusi-api.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Order berharga negatif masuk ke laporan keuangan. Aplikasi mobile menampilkan pesan error
berisi potongan SQL. Tiap endpoint menjawab kegagalan dengan bentuk berbeda, sehingga klien
menebak-nebak.

**Pertanyaan pemantik:** kalau permintaan ditolak, apa minimal yang harus diketahui klien supaya
bisa memperbaikinya, dan apa yang tidak boleh ia ketahui?

## Gambaran besar

```
  klien ──► controller ──────────► service ──────────► database
              │ @Valid: bentuk       │ aturan & keadaan    │ constraint: jaring terakhir
              │ (K1, K2)             │ (exception domain)  │
              └──────── exception ───┴──► @RestControllerAdvice ──► problem+json (K3, K4)
  kontrak yang sudah dipakai klien ──► ubah dengan hati-hati, /api/v2 (K5 [S])
```

## Catatan mentor
TODO(mentor): cerita insiden nyata (data buruk lolos atau detail internal bocor).

## Rujukan
- RFC 9457, "Problem Details for HTTP APIs" (menggantikan RFC 7807):
  https://www.rfc-editor.org/rfc/rfc9457
- RFC 9110, semantik status HTTP: https://www.rfc-editor.org/rfc/rfc9110
- Dokumentasi Spring Framework: "Validation" dan "Error Responses". TODO(verify): URL
- Spesifikasi Jakarta Validation. TODO(verify): URL
