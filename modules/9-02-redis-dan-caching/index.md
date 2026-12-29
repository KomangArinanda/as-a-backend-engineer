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
Pembaca mengikuti `protocol/audience.md`. Walaupun 4-06 dan 9-01 adalah
prasyarat, ingatkan arti tiap istilah saat dipakai. Jangan membuka `aset/rusak.sh` di depan mentee dan jangan membocorkan solusi
lab sebelum ia mencoba.

## Persiapan lab (sekali saja, sebelum K1)

Jelaskan dulu dalam bahasa biasa, lalu kerjakan satu blok tiap kali:
- **Docker** menjalankan program siap pakai dalam kotak terpisah (*container*).
  **Compose** menyalakan beberapa kotak sekaligus. Di sini: `db` (database
  PostgreSQL) dan `redis`.
- **Port** adalah nomor pintu yang dipakai program untuk menerima sambungan.
- Blok 1 menyalin berkas dan menyalakan database serta Redis, lalu mengisi data
  contoh. Blok 2 membuat proyek aplikasi. Blok 3 membuat singkatan perintah.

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
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru.** Artinya:
`pm` bertanya ke database, `rc` memberi perintah ke Redis, `nyala` dan `mati`
menghidupkan dan mematikan aplikasi, `api` memanggil aplikasi.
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

Di warung, pembeli terus bertanya, "Sudah berapa porsi ayam geprek terjual hari
ini?" Penjual menghitung ulang semua nota setiap kali ditanya. Antrean makin
panjang, padahal jawabannya hampir selalu sama.

Toko daring latihan kita sama. Setiap halaman produk dibuka, *database* (tempat
data disimpan) menghitung ulang total terjual dari 100.000 catatan penjualan.
Penjual yang cerdik akan menulis hasil hitungan di papan kecil. Salinan seperti
itu disebut **cache**.

**Pertanyaan pemantik:** bila ada nota yang dibatalkan, apa yang harus terjadi
pada angka di papan?

## Gambaran besar

```
  pengunjung ─► aplikasi ─1. tanya─► Redis (salinan, cepat)          ← K1, K2
                   │  ada: langsung jawab
                   │  tidak ada ─2. hitung─► database (data asli)    ← K3
                   └─ 3. simpan salinan untuk sementara
  data asli berubah ─► salinan dibuang                               ← K4
  banyak salinan hilang serentak ─► database diserbu                 ← K5
  Redis mati lalu menyala ─► apa yang tersisa?                       ← K6 [S]
```

**Aplikasi** adalah program yang melayani pengunjung. **Redis** adalah program
penyimpan data yang sangat cepat. Cache menambah satu salinan yang harus Anda
jaga, sehingga manfaatnya perlu dibuktikan dengan pengukuran. Cache juga bukan
pengganti pencarian data yang dirancang baik (index, modul 3-04).

## Catatan mentor
TODO(mentor): cerita insiden nyata (harga lama tampil karena cache).

## Rujukan
- Dokumentasi Redis: Data types, Key eviction, Persistence, dan perintah `SET`.
  TODO(verify): URL
- Dokumentasi Spring Data Redis: "Working with Objects through RedisTemplate".
  TODO(verify): URL
