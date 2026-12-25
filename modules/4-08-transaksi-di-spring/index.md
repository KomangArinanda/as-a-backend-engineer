---
id: 4-08
title: "Transaksi di Spring: Proxy, Rollback, Propagation, dan Jebakan Produksi"
summary: Memahami @Transactional sebagai proxy, kapan rollback terjadi, propagation termasuk REQUIRES_NEW dan biayanya pada pool koneksi, self-invocation, dan locking lewat JPA, lalu membuktikannya pada layanan checkout.
track: 4
level: W
env: any
est_time: 300m
prereqs: [3-07, 4-03, 2-02]
status: draft
---

# Transaksi di Spring: Proxy, Rollback, Propagation, dan Jebakan Produksi

Folder modul: `modules/4-08-transaksi-di-spring/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan Docker Compose.
Windows: pakai WSL2. Butuh PostgreSQL dari 3-01 (folder `~/labs/db`). Database `idpspring`
**dibuat ulang** di Persiapan, jadi isi dari modul sebelumnya hilang. Aplikasi lab membuka port
`58080`. Unduhan Maven pertama bisa makan beberapa menit.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
solusi lab dan Break-it sebelum ia mencoba. Koreksi terhadap slide dan tutorial lama:
(1) contoh slide memakai `@Transactional` pada method `public` saja; pada versi referensi method
package-private juga ikut (K1). (2) Contoh slide menaruh audit `REQUIRES_NEW` tanpa menyebut
koneksi tambahan (K3, Break-it 2). (3) `NESTED` tidak jalan dengan JPA di versi referensi (K3).
Kode awal di `aset/awal/` sengaja penuh masalah transaksi.
`TODO(mentor)`: cerita insiden nyata.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/4-08-transaksi-di-spring/aset
cd ~/labs/db && docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -c "DROP DATABASE IF EXISTS idpspring WITH (FORCE)" -c "CREATE DATABASE idpspring"
mkdir -p ~/labs/spring/4-08 && cd ~/labs/spring/4-08
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,data-jpa,flyway,postgresql,lombok -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/toko/TokoApplicationTests.java
S=src/main/java/lab/idp/toko
mkdir -p $S src/main/resources/db/migration
cp -R $A/awal/. $S/
cp $A/db/*.sql src/main/resources/db/migration/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=toko
spring.main.banner-mode=off
server.port=${APP_PORT:58080}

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
cd ~/labs/spring/4-08
export A=$REPO/modules/4-08-transaksi-di-spring/aset
export DB_PORT=$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2); export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)
export APP_PORT=58080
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
Cek cepat: `nyala && api /checkout -H "$J" -d '{"customerId":1,"items":[]}'` menjawab
`status 201`, lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-proxy-transaksi.md`, `k2-aturan-rollback.md`, `k3-propagation.md`, `k4-self-invocation.md`, `k5-locking-jpa.md`, `k6-readonly-timeout-after-commit.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Checkout gagal, tetapi order separuh jadi tetap ada dan stok sudah berkurang. Catatan audit yang
dicari tim keamanan hilang tepat saat transaksinya gagal. Saat flash sale, tiket terjual lebih
banyak daripada kursinya. Semua method-nya "sudah `@Transactional`".

**Pertanyaan pemantik:** menurutmu, apa yang sebenarnya dilakukan satu anotasi itu, dan apa yang
tidak?

## Gambaran besar

```
  klien ─► controller ─► [proxy: BEGIN] ─► service asli ─► repository ─► database
                             │ K1 K4            │ exception keluar?  ─► K2: commit / rollback
                             │                  └─ service lain      ─► K3: ikut / transaksi baru
                             └─ COMMIT ─► efek ke luar (K6)     baris yang diperebutkan: K5
```

## Catatan mentor
TODO(mentor): cerita insiden nyata (data separuh jadi, atau pool habis).

## Rujukan
- Dokumentasi Spring Framework, "Transaction Management" (declarative, rollback, propagation).
  TODO(verify): URL
- Dokumentasi Hibernate ORM, bagian locking. TODO(verify): URL
