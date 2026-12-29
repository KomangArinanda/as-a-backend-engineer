---
id: 9-02
title: "Redis dan Caching"
summary: Memakai struktur data Redis, mengatur TTL dan eviction, menerapkan cache-aside dan invalidasi di Spring, mencegah cache stampede, memahami persistence, serta membuktikan manfaat cache dengan pengukuran sebelum dan sesudah.
track: 9
level: W
env: any
est_time: 300m
prereqs: [9-01, 4-06]
status: draft
---

# Redis dan Caching

Folder modul: `modules/9-02-redis-dan-caching/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di
`README.MD`. Tag image Redis ada di `aset/versi.env`.

**Lingkungan:** `env: any`. Perlu JDK, `curl`, `unzip`, `python3`, bash, serta
Docker Engine dan Compose (Windows: WSL2). Folder kerja Anda
`~/labs/track9/9-02/`. Modul ini berdiri sendiri: PostgreSQL di port `56912`,
Redis di port `56922`, aplikasi di port `58920`. Unduhan Maven pertama bisa
memakan beberapa menit.

**Catatan untuk agen:** bahasa modul ini formal, sapa "Anda", istilah teknis
tetap bahasa Inggris. Blok kode ditulis menjorok, sajikan tanpa indentasi.
Mentee sudah menyelesaikan 4-06 (controller, service, repository) dan 9-01.
Jangan membuka `aset/rusak.sh` di depan mentee dan jangan membocorkan solusi
lab sebelum ia mencoba.

## Persiapan lab (sekali saja, sebelum K1)

Ganti `<repo>` dengan lokasi repo, `<PG_TAG>` dengan tag mayor PostgreSQL dari
tabel "Versi referensi", dan `<password-latihan>` dengan password acak milik Anda:
```
export REPO=<repo>
export A=$REPO/modules/9-02-redis-dan-caching/aset
mkdir -p ~/labs/track9/9-02/sql && cd ~/labs/track9/9-02
cp $A/compose.yaml $A/ukur.py $A/beban.py $A/rusak.sh .
cp $A/seed.sql sql/
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' '<PG_TAG>' '<password-latihan>' > .env
grep '^REDIS_TAG=' $A/versi.env >> .env
docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -q -f /sql/seed.sql
```
Buat proyek Spring dari Initializr, lalu salin kode awal. Isi kedua versi dari
tabel README:
```
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,jdbc,data-redis,postgresql -o x.zip
unzip -q x.zip && rm x.zip src/test/java/lab/idp/toko/TokoApplicationTests.java
cp $A/kode/*.java src/main/java/lab/idp/toko/
cp $A/kode/application.properties src/main/resources/
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru:**
```
cd ~/labs/track9/9-02
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)
export APP_PORT=58920
pm() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
rc() { docker compose exec -T redis redis-cli "$@"; }
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication "$@" > app.log 2>&1 &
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
Cek cepat: `nyala && api /api/produk/7` menjawab `"harga":10700.00,"terjual":1000`
dan `status 200`. Lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-struktur-data.md`, `k2-ttl-eviction.md`, `k3-cache-aside.md`, `k4-invalidasi.md`, `k5-stampede.md`, `k6-persistence.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Halaman produk dibuka ribuan kali per jam. Tiap pembukaan menghitung ulang total
terjual dari seluruh tabel penjualan, padahal angkanya jarang berubah. Database
sibuk mengerjakan jawaban yang sama berulang kali.

**Pertanyaan pemantik:** kalau sebuah jawaban disimpan agar tidak dihitung ulang,
siapa yang memberi tahu salinan itu bahwa data aslinya sudah berubah?

## Gambaran besar

```
  klien ──► aplikasi ──1. tanya──► Redis (salinan, di memori)     ← K1, K2
                │  hit: selesai
                │  miss ──2. baca──► PostgreSQL (sumber kebenaran) ← K3
                └──── 3. simpan salinan dengan TTL
  data berubah ──► salinan dibuang (invalidasi)                    ← K4
  salinan habis bersamaan ──► database diserbu (stampede)          ← K5
  Redis mati dan hidup lagi ──► apa yang tersisa? (persistence)    ← K6 [S]
```

Cache menambah satu salinan data yang harus Anda jaga. Sebelum memakainya,
pastikan query sudah wajar (lihat 3-04): index yang hilang lebih murah
diperbaiki daripada disembunyikan.

## Catatan mentor
TODO(mentor): cerita insiden nyata (harga lama tampil karena cache).

## Rujukan
- Dokumentasi Redis: Data types, Key eviction, Persistence, dan perintah `SET`.
  TODO(verify): URL
- Dokumentasi Spring Data Redis: "Working with Objects through RedisTemplate".
  TODO(verify): URL
