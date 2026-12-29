---
id: 9-03
title: "MongoDB: Model Dokumen"
summary: Memahami dokumen dan koleksi, memilih embed atau reference, membuat index dan membaca explain, menyusun aggregation pipeline, mengenal write dan read concern serta transaksi, lalu membangun katalog produk dengan Spring Data MongoDB.
track: 9
level: W
env: any
est_time: 300m
prereqs: [9-01]
status: draft
---

# MongoDB: Model Dokumen

Folder modul: `modules/9-03-mongodb/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.
Tag image MongoDB ada di `aset/versi.env`.

**Lingkungan:** `env: any`. Perlu JDK, `curl`, `unzip`, bash, serta Docker Engine
dan Compose (Windows: WSL2). Folder kerja Anda `~/labs/track9/9-03/`. MongoDB
memakai port `56913`, aplikasi port `58930`. Server lab tidak memakai password
dan hanya boleh dipakai untuk latihan di mesin sendiri; jangan memakai
pengaturan ini untuk data sungguhan. Unduhan image dan Maven pertama bisa
memakan beberapa menit.

**Catatan untuk agen:** bahasa modul ini formal, sapa "Anda", istilah teknis
tetap bahasa Inggris. Blok kode ditulis menjorok, sajikan tanpa indentasi.
Mentee belum tentu pernah memakai Spring; jelaskan anotasi saat muncul. Jangan
membuka `aset/rusak.sh` di depan mentee dan jangan membocorkan solusi lab
sebelum ia mencoba.

## Persiapan lab (sekali saja, sebelum K1)

Ganti `<repo>` dengan lokasi repo:
```
export REPO=<repo>
export A=$REPO/modules/9-03-mongodb/aset
mkdir -p ~/labs/track9/9-03/js && cd ~/labs/track9/9-03
cp $A/compose.yaml $A/rusak.sh .
cp $A/seed.js $A/alat.js js/
grep '^MONGO_TAG=' $A/versi.env > .env
docker compose up -d --wait
docker compose exec -T db mongosh --quiet "mongodb://localhost:27017/toko" --file /js/seed.js
```
Baris terakhir mencetak `produk=100000 ulasan=20000`. Menjalankannya lagi
menghapus database `toko` lalu mengisinya ulang.

Buat proyek Spring dari Initializr, lalu salin kode awal. Isi kedua versi dari
tabel README:
```
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=katalog -d packageName=lab.idp.katalog -d dependencies=web,data-mongodb -o x.zip
unzip -q x.zip && rm x.zip src/test/java/lab/idp/katalog/KatalogApplicationTests.java
cp $A/kode/*.java src/main/java/lab/idp/katalog/
cp $A/kode/application.properties src/main/resources/
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Fungsi bantu. **Ketik ulang di tiap terminal baru:**
```
cd ~/labs/track9/9-03
export APP_PORT=58930
mq() { docker compose exec -T db mongosh --quiet "mongodb://localhost:27017/toko" --eval 'load("/js/alat.js")' "$@"; }
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.katalog.KatalogApplication > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    curl -s -o /dev/null localhost:$APP_PORT && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
waktu() { local i; for i in 1 2 3 4 5; do curl -s -o /dev/null -w '%{time_total} ' "localhost:$APP_PORT$1"; done; echo; }
```
Cek cepat: `mq --eval 'db.produk.countDocuments()'` menjawab `100000`. Bila
container berhenti (misalnya karena memori), jalankan lagi
`docker compose up -d --wait`.

Selesai modul: `mati`, lalu `docker compose down -v` di folder lab.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-dokumen-dan-koleksi.md`, `k2-embed-vs-reference.md`, `k3-index-dan-explain.md`, `k4-aggregation.md`, `k5-write-read-concern.md`, `k6-transaksi.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Anda membantu toko yang menjual laptop, kaos, buku, sepatu, dan alat dapur.
Setiap jenis barang punya keterangan berbeda: laptop punya ukuran RAM, kaos
punya ukuran dan warna, buku punya penulis. Kalau semua dimasukkan ke satu
daftar dengan kolom tetap, sebagian besar kolom kosong dan setiap jenis barang
baru meminta perubahan susunan.

**Pertanyaan pemantik:** kalau tiap barang boleh punya keterangan sendiri, apa
yang membuat Anda tetap bisa mencarinya dengan cepat?

## Gambaran besar

```
  klien ──► aplikasi (Spring Data MongoDB)
                │
                ▼
        MongoDB, database "toko"
          koleksi produk  ── dokumen: atribut di dalam (embed)      ← K1, K2
          koleksi ulasan  ── dokumen: menunjuk produk (reference)   ← K2
          index           ── cara mencari tanpa membaca semuanya    ← K3
          pipeline        ── menghitung ringkasan di database       ← K4
          concern, transaksi ── seberapa yakin data tersimpan       ← K5, K6 [S]
```

Model dokumen bukan pengganti semua database. Pilihannya bergantung pada pola
akses, seperti dibahas di 9-01.

## Catatan mentor
TODO(mentor): cerita nyata tentang dokumen yang membesar.

## Rujukan
- Dokumentasi MongoDB: Data Modeling, Indexes, Aggregation Pipeline, Write
  Concern, Transactions. TODO(verify): URL
- Dokumentasi Spring Data MongoDB: "Template API". TODO(verify): URL
