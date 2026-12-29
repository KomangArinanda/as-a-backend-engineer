---
id: 9-07
title: "Replikasi Database"
summary: Menjalankan PostgreSQL primary dan replica, memahami streaming replication, sync dan async, replication lag, memisahkan baca dan tulis di aplikasi, serta melakukan promosi manual saat primary mati.
track: 9
level: W
env: any
est_time: 300m
prereqs: [9-06, 3-07]
status: draft
---

# Replikasi Database

Folder modul: `modules/9-07-replikasi-database/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di
`README.MD`.

**Lingkungan:** `env: any`. Perlu JDK, `curl`, `unzip`, bash, serta Docker Engine
dan Compose (Windows: WSL2). Folder kerja Anda `~/labs/track9/9-07/`. Modul ini
berdiri sendiri: primary di port `56917`, replica di `56927`, aplikasi di
`58970`. Data latihan disimpan di memori, jadi server yang dihentikan kehilangan
datanya. Unduhan Maven pertama bisa beberapa menit.

**Catatan untuk agen:** bahasa modul ini formal, sapa "Anda", istilah teknis
tetap bahasa Inggris. Blok kode ditulis menjorok, sajikan tanpa indentasi.
Pembaca mengikuti `protocol/audience.md`. Ingatkan arti tiap istilah saat
dipakai. Kerangka Java sudah lengkap; mentee hanya mengganti tujuan dua method
baca. Jangan membuka `aset/rusak.sh` di depan mentee.

## Persiapan lab (sekali saja, sebelum K1)

Jelaskan dulu, lalu kerjakan satu blok tiap kali:
- **Database** adalah program penyimpan data. Di sini PostgreSQL, dijalankan
  oleh **Docker** dalam kotak terpisah (*container*).
- **Server** di modul ini berarti satu salinan PostgreSQL yang sedang berjalan.
- **Port** adalah nomor pintu tempat program menerima sambungan.
- Blok 1 menyalakan dua server. Blok 2 membuat proyek aplikasi. Blok 3 membuat
  singkatan perintah.

Ganti `<repo>` dengan lokasi repo, `<PG_TAG>` dengan tag mayor PostgreSQL dari
tabel "Versi referensi", dan `<password-latihan>` dengan password acak Anda
(huruf dan angka saja):
  ```
  export REPO=<repo>
  export A=$REPO/modules/9-07-replikasi-database/aset
  mkdir -p ~/labs/track9/9-07 && cd ~/labs/track9/9-07
  cp $A/compose.yaml $A/primary-init.sh $A/replica.sh $A/rusak.sh .
  printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' '<PG_TAG>' '<password-latihan>' > .env
  docker compose up -d --wait
  ```
Blok 2. Buat proyek dari Initializr dan salin kerangkanya. Isi kedua versi dari
tabel README:
  ```
  export BOOT_VERSION=<isi dari README>
  export JAVA_VERSION=<isi dari README>
  curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,jdbc,postgresql -o x.zip
  unzip -q x.zip && rm x.zip src/test/java/lab/idp/toko/TokoApplicationTests.java
  cp $A/kode/*.java src/main/java/lab/idp/toko/
  cp $A/kode/application.properties src/main/resources/
  ./mvnw -q -DskipTests compile
  ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
  ```
Blok 3. **Ketik ulang di tiap terminal baru.** `pp` bertanya kepada primary,
`pr` kepada replica, `nyala` menyalakan aplikasi, `mati` mematikannya.
  ```
  cd ~/labs/track9/9-07
  export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)
  pp() { docker compose exec -T primary psql -U idp -d idplab "$@"; }
  pr() { docker compose exec -T replica psql -U idp -d idplab "$@"; }
  mati() { kill $APP 2>/dev/null; wait $APP 2>/dev/null; APP=; }
  nyala() {
    mati
    ./mvnw -q -DskipTests clean compile || return 1
    : > a.log
    java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication > a.log 2>&1 &
    APP=$!
    for i in $(seq 90); do
      grep -q 'Started TokoApplication' a.log && { echo "aplikasi siap"; return 0; }
      kill -0 $APP 2>/dev/null || break
      sleep 1
    done
    echo "gagal start, lihat a.log"; return 1
  }
  ```
Cek cepat: `nyala` mencetak `aplikasi siap`, `curl -s localhost:58970/api/menu`
menampilkan tiga menu dan `"dari":"primary"`, lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-primary-dan-replica.md`, `k2-sync-async-dan-lag.md`, `k3-read-write-split.md`, `k4-failover.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Sebuah kantin mencatat semua pesanan di satu buku. Kasir menulis di buku itu,
juru masak membacanya, dan pemilik menghitung pemasukan dari buku yang sama.
Saat ramai, semuanya berebut satu buku. Bila buku itu tersiram kuah, tidak ada
pesanan yang bisa dibaca lagi.

Aplikasi dengan satu database menghadapi dua masalah yang sama.

**Pertanyaan pemantik:** bila kantin membuat buku kedua, siapa yang boleh
menulis di buku mana, dan kapan buku kedua disamakan?

## Gambaran besar

```
  aplikasi ── tulis ──► primary ── perubahan ──► replica
      └────── baca ───────────────────────────────►┘
  K1 dua server   K2 kapan sama   K3 siapa membaca   K4 primary mati
```

**Primary** adalah server yang menerima perubahan data. **Replica** adalah server
yang mengikuti primary dan hanya melayani pembacaan.

## Catatan mentor
TODO(mentor): cerita insiden nyata (data lama terbaca sesudah disimpan).

## Rujukan
- Dokumentasi PostgreSQL: bab "High Availability, Load Balancing, and
  Replication". TODO(verify): URL
- Dokumentasi PostgreSQL: `pg_basebackup` dan `synchronous_commit`. TODO(verify): URL
