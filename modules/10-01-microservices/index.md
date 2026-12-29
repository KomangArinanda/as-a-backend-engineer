---
id: 10-01
title: "Microservices"
summary: Membedakan monolit modular dan microservices, menentukan batas service dan pemilik data, memisahkan modul katalog menjadi service dengan database sendiri, mencegah kegagalan berantai dengan timeout dan jawaban cadangan, lalu mencatat keputusan dalam ADR.
track: 10
level: W
env: any
est_time: 270m
prereqs: [7-09, 8-02]
status: draft
---

# Microservices

Folder modul: `modules/10-01-microservices/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Anda memerlukan JDK, `curl`, `unzip`, `openssl`, `python3`, bash, serta Docker dengan
Compose (Windows: WSL2), dan kurang lebih 1 GB RAM kosong. Folder kerja `~/labs/track10/10-01/`. Port: aplikasi
`toko` `59010`, service `katalog` `59011`, service `gudang` tiruan `59012`, PostgreSQL `57011`, semuanya hanya di
`127.0.0.1`. Project Compose: `idp-lab-10-01`. Tidak memerlukan Kafka.

**Catatan untuk agen:** sapa mentee dengan "Anda", istilah teknis tetap bahasa Inggris. Blok kode ditulis
menjorok, sajikan tanpa indentasi. Jelaskan setiap istilah saat dipakai. Mentee tidak perlu menulis aplikasi
Java: ia hanya mengisi tiga bagian kecil. Jangan membuka `aset/rusak.sh` dan `aset/jalan.b64` di depan mentee.

## Persiapan lab (sekali saja, sebelum K1)

Jelaskan dulu dalam bahasa biasa, lalu kerjakan satu blok setiap kali:
- **Blok 1** menyalin berkas dan menyalakan database PostgreSQL di dalam *container* (kotak terpisah untuk
  menjalankan program).
- **Blok 2** membuat dua database, masing-masing dengan pengguna sendiri, lalu mengisi data.
- **Blok 3** membuat dua proyek aplikasi dari Initializr (pembuat kerangka proyek Spring) dan menyalin kode jadi.
- **Blok 4** membuat singkatan perintah.

Ganti `<repo>` dengan lokasi repo, dan `<PG_TAG>` dengan tag mayor PostgreSQL dari tabel "Versi referensi":

```
export REPO=<repo>
export A=$REPO/modules/10-01-microservices/aset
mkdir -p ~/labs/track10/10-01 && cd ~/labs/track10/10-01
cp $A/compose.yaml $A/gudang.py $A/ramai.sh $A/rusak.sh $A/jalan.b64 $A/skema-toko.sql $A/adr-templat.md .
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\nTOKO_DB_PASSWORD=%s\nKATALOG_DB_PASSWORD=%s\n' '<PG_TAG>' $(openssl rand -hex 12) $(openssl rand -hex 12) $(openssl rand -hex 12) > .env
docker compose up -d --wait
```

```
cd ~/labs/track10/10-01
set -a; . ./.env; set +a
pm() { docker compose exec -T db psql -v ON_ERROR_STOP=1 "$@"; }
pm -U idp -d idplab -q -c "CREATE ROLE toko LOGIN PASSWORD '$TOKO_DB_PASSWORD'" -c "CREATE ROLE katalog LOGIN PASSWORD '$KATALOG_DB_PASSWORD'"
pm -U idp -d idplab -q -c "CREATE DATABASE tokodb OWNER toko" -c "CREATE DATABASE katalogdb OWNER katalog"
pm -U idp -d idplab -q -c "REVOKE CONNECT ON DATABASE tokodb, katalogdb FROM PUBLIC"
pm -U toko -d tokodb -q < skema-toko.sql
```

Pesan `NOTICE` tentang tabel yang tidak ada boleh diabaikan. Isi kedua versi dari tabel README:

```
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
for n in toko katalog; do
  curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=$n -d packageName=lab.idp.$n -d dependencies=web,jdbc,postgresql -d baseDir=$n -o $n.zip
  unzip -q $n.zip && rm $n.zip $n/HELP.md $n/src/test/java/lab/idp/$n/*Tests.java
  cp $A/$n/application.properties $n/src/main/resources/
done
cp $A/toko/HaloController.java toko/src/main/java/lab/idp/toko/
cp -R $A/toko/katalog $A/toko/pesanan toko/src/main/java/lab/idp/toko/
cp $A/katalog/*.java katalog/src/main/java/lab/idp/katalog/
```

Variabel dan fungsi bantu. **Ketik ulang di setiap terminal baru.** `pm` bertanya ke database, `nyala` membangun
lalu menyalakan ketiga program, `mati` menghentikannya.

```
cd ~/labs/track10/10-01
set -a; . ./.env; set +a
export DB_PORT=${DB_PORT:-57011}
T=toko/src/main/java/lab/idp/toko
pm() { docker compose exec -T db psql -v ON_ERROR_STOP=1 "$@"; }
mati() { for p in $P_TOKO $P_KATALOG $P_GUDANG; do kill $p 2>/dev/null; wait $p 2>/dev/null; done; P_TOKO=; P_KATALOG=; P_GUDANG=; }
nyala() {
  mati
  (cd toko && ./mvnw -q -DskipTests clean package) || return 1
  (cd katalog && ./mvnw -q -DskipTests clean package) || return 1
  python3 gudang.py > gudang.log 2>&1 & P_GUDANG=$!
  java -Xmx192m -jar katalog/target/katalog-0.0.1-SNAPSHOT.jar > katalog.log 2>&1 & P_KATALOG=$!
  java -Xmx192m -jar toko/target/toko-0.0.1-SNAPSHOT.jar > toko.log 2>&1 & P_TOKO=$!
  for i in $(seq 120); do
    curl -sf -o /dev/null localhost:59010/api/halo && curl -sf -o /dev/null localhost:59011/api/halo && {
      # pemanasan: request pertama sebuah aplikasi Java selalu lebih lambat
      for p in 59011 59010; do curl -s -o /dev/null -m 30 localhost:$p/api/produk/1; done
      echo "semua siap"; return 0; }
    kill -0 $P_TOKO 2>/dev/null && kill -0 $P_KATALOG 2>/dev/null || break
    sleep 1
  done
  echo "gagal start, lihat toko.log dan katalog.log"; return 1
}
```

Build pertama mengunduh dependency sehingga bisa memakan beberapa menit. Cek cepat: `nyala` mencetak
`semua siap`, lalu `curl -s localhost:59010/api/produk/1; echo` menampilkan data "Buku tulis". Sesudah itu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-monolit-dan-microservices.md`, `k2-batas-service-dan-data.md`, `k3-sync-dan-async.md`, `k4-kegagalan-berantai.md`, `k5-adr.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Bayangkan koperasi mahasiswa yang dijalankan satu orang: ia mencatat stok, menerima pesanan, dan membuat laporan
di satu buku. Semuanya cepat karena semuanya di satu tempat. Lalu koperasi ramai. Ada usul: stok dipegang tim lain
di ruangan lain dengan bukunya sendiri. Sekarang tim pesanan tidak bisa lagi melirik buku stok. Mereka harus
bertanya, menunggu jawaban, dan memikirkan apa yang dilakukan bila ruangan itu tidak menjawab.

Aplikasi menghadapi pilihan yang sama. Memecahnya memberi kebebasan kepada tiap tim, tetapi menambah pekerjaan
baru yang sebelumnya tidak ada.

**Pertanyaan pemantik** (sesudah cerita): menurut Anda, apa yang menjadi lebih sulit ketika dua pencatat tidak
lagi duduk di meja yang sama? Semua jawaban diterima.

## Bekal dasar (jelaskan sebelum K1)

| Istilah | Arti |
|---|---|
| server | program yang menunggu permintaan lalu menjawabnya |
| request dan response | satu permintaan dan jawabannya |
| database | tempat aplikasi menyimpan data secara tetap, tersusun dalam tabel |
| port | nomor yang membedakan program di satu komputer, seperti nomor loket |
| service | satu aplikasi yang berjalan sendiri dan melayani satu urusan |
| HTTP | aturan bercakap yang dipakai browser, `curl`, dan antar service |
| thread | satu pekerja di dalam aplikasi; jumlahnya terbatas |

## Gambaran besar

```text
 AWAL (monolit modular)                SESUDAH LAB
 +---------------------------+         +----------------+   HTTP   +----------------+        +--------+
 | toko                      |         | toko (pesanan) | -------> | katalog        | -----> | gudang |
 |  modul pesanan --+        |         +-------+--------+          +-------+--------+        +--------+
 |  modul katalog --+        |                 |                           |
 +------------------|--------+              tokodb                     katalogdb
                  tokodb
```

K1 dua bentuk aplikasi, K2 batas dan pemilik data, K3 menunggu atau menitipkan, K4 gangguan yang menjalar, K5
mencatat keputusan.

## Catatan mentor
TODO(mentor): cerita insiden nyata (perubahan kolom merusak aplikasi tim lain).

## Rujukan
- Martin Fowler, "MonolithFirst" dan "BoundedContext" (martinfowler.com). TODO(verify): URL
- Pola "Database per service" (microservices.io). TODO(verify): URL
- Michael Nygard, "Documenting Architecture Decisions". TODO(verify): URL
