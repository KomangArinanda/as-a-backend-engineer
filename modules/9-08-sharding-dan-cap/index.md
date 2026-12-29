---
id: 9-08
title: "Sharding dan CAP Theorem"
summary: Membedakan partisi tabel dan sharding, memilih shard key, mengenali hot shard, menjawab query lintas shard, memahami rebalancing, serta memilih antara consistency dan availability saat jaringan replikasi terputus.
track: 9
level: W
env: any
est_time: 270m
prereqs: [9-07]
status: draft
---

# Sharding dan CAP Theorem

Folder modul: `modules/9-08-sharding-dan-cap/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di
`README.MD`.

**Lingkungan:** `env: any`. Perlu JDK, `curl`, `unzip`, bash, serta Docker Engine
dan Compose (Windows: WSL2). Folder kerja Anda `~/labs/track9/9-08/`. Modul ini
berdiri sendiri: server `s0` di port `56918`, server `s1` di `56928`, aplikasi di
`58980`. Data latihan disimpan di memori, jadi server yang dihentikan kehilangan
datanya. Unduhan Maven pertama bisa beberapa menit.

**Catatan untuk agen:** bahasa modul ini formal, sapa "Anda", istilah teknis
tetap bahasa Inggris. Pembaca mengikuti `protocol/audience.md`. Ingatkan arti tiap
istilah saat dipakai. Kerangka Java sudah lengkap; mentee hanya mengisi dua bagian.
Jangan membuka `aset/rusak.sh` di depan mentee.

## Persiapan lab (sekali saja, sebelum K1)

Jelaskan dulu, lalu kerjakan satu blok tiap kali:
- **Database** adalah program penyimpan data. Di sini PostgreSQL, dijalankan oleh
  **Docker** dalam kotak terpisah (*container*).
- **Server** berarti satu PostgreSQL yang sedang berjalan. Ada dua: `s0` dan `s1`.
- **Port** adalah nomor pintu tempat program menerima sambungan.
- Blok 1 menyalakan dua server. Blok 2 membuat proyek aplikasi. Blok 3 membuat
  singkatan perintah.

Ganti `<repo>` dengan lokasi repo, `<PG_TAG>` dengan tag mayor PostgreSQL dari
tabel "Versi referensi", dan `<password-latihan>` dengan password acak Anda
(huruf dan angka saja):
  ```
  export REPO=<repo>
  export A=$REPO/modules/9-08-sharding-dan-cap/aset
  mkdir -p ~/labs/track9/9-08 && cd ~/labs/track9/9-08
  cp $A/compose.yaml $A/init.sh $A/replikasi.sh $A/rusak.sh $A/Pindah.java .
  printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' '<PG_TAG>' '<password-latihan>' > .env
  docker compose up -d --wait
  bash replikasi.sh
  ```
Blok 2. Buat proyek dari Initializr dan salin kerangkanya. Isi kedua versi dari
tabel README:
  ```
  export BOOT_VERSION=<isi dari README>
  export JAVA_VERSION=<isi dari README>
  curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,jdbc,postgresql -o x.zip
  unzip -q x.zip && rm x.zip src/test/java/lab/idp/toko/TokoApplicationTests.java src/main/java/lab/idp/toko/TokoApplication.java
  cp $A/kode/*.java src/main/java/lab/idp/toko/
  cp $A/kode/application.properties src/main/resources/
  ./mvnw -q -DskipTests compile
  ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
  ```
Blok 3. **Ketik ulang di tiap terminal baru.** `q0` bertanya kepada `s0`, `q1`
kepada `s1`, `nyala` menyalakan aplikasi, `mati` mematikannya.
  ```
  cd ~/labs/track9/9-08
  export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)
  q0() { docker compose exec -T s0 psql -U idp -d idplab "$@"; }
  q1() { docker compose exec -T s1 psql -U idp -d idplab "$@"; }
  mati() { kill $APP 2>/dev/null; wait $APP 2>/dev/null; APP=; }
  nyala() {
    mati
    ./mvnw -q -DskipTests clean compile || return 1
    : > a.log
    java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.toko.ShardApplication > a.log 2>&1 &
    APP=$!
    for i in $(seq 90); do
      grep -q 'Started ShardApplication' a.log && { echo "aplikasi siap"; return 0; }
      kill -0 $APP 2>/dev/null || break
      sleep 1
    done
    echo "gagal start, lihat a.log"; return 1
  }
  ```
Cek cepat: `nyala` mencetak `aplikasi siap`, `curl -s localhost:58980/api/sebaran`
menjawab `{"s0":0,"s1":0}` (urutan kunci bisa berbeda), lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-partisi-dan-sharding.md`, `k2-shard-key-dan-hot-shard.md`, `k3-lintas-shard-dan-rebalancing.md`, `k4-cap-dan-eventual-consistency.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

Sesudah debrief, matikan lab: `mati`, lalu `docker compose down -v`.

## Masalah

Perpustakaan kampus menyimpan semua kartu peminjaman di satu lemari. Awalnya
cukup. Setelah bertahun-tahun, lemari penuh dan antrean di depannya panjang.
Membeli lemari yang lebih besar menolong sebentar, lalu penuh lagi.

Petugas akhirnya berpikir memakai dua lemari. Muncul pertanyaan baru: kartu mana
masuk lemari mana, bagaimana menghitung semua peminjaman, dan apa yang terjadi
bila dua lemari berada di gedung berbeda dan teleponnya putus.

**Pertanyaan pemantik:** bila Anda punya dua lemari kartu, aturan apa yang Anda
pakai untuk memilih lemari?

## Gambaran besar

```
                 ┌──► s0 (sebagian data)
  aplikasi ─ router
                 └──► s1 (sebagian data)
  K1 membagi data   K2 memilih kunci   K3 bertanya ke semua   K4 jaringan putus
```

**Shard** adalah server yang menyimpan sebagian data. **Router** adalah bagian
aplikasi yang memilih shard.

## Catatan mentor
TODO(mentor): cerita insiden nyata (satu shard jauh lebih sibuk daripada yang lain).

## Rujukan
- Dokumentasi PostgreSQL: bab "Table Partitioning" dan "Logical Replication".
  TODO(verify): URL
