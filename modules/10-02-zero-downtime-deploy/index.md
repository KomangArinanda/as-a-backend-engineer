---
id: 10-02
title: "Zero Downtime Deploy"
summary: Mengganti versi aplikasi tanpa satu pun request gagal dengan graceful shutdown, readiness, rolling dan blue-green di belakang Nginx, migrasi skema expand-contract, rollback, dan feature flag.
track: 10
level: W
env: any
est_time: 270m
prereqs: [10-01, 4-05]
status: draft
---

# Zero Downtime Deploy

Folder modul: `modules/10-02-zero-downtime-deploy/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Anda memerlukan JDK, `curl`, `unzip`, `openssl`, `python3`, bash, serta Docker dengan
Compose (Windows: WSL2), dan kurang lebih 1,5 GB RAM kosong. Folder kerja `~/labs/track10/10-02/`. Port: dua
instance aplikasi `59020` dan `59021`, Nginx `59028`, PostgreSQL `57012`, semuanya hanya di `127.0.0.1`. Project
Compose: `idp-lab-10-02`. Nginx memakai `network_mode: host`, yang bawaan di Linux. Di Docker Desktop, fitur host
networking perlu diaktifkan dulu di pengaturan. TODO(verify): macOS dan Windows.

**Catatan untuk agen:** sapa mentee dengan "Anda", istilah teknis tetap bahasa Inggris. Jelaskan setiap istilah
saat dipakai. Mentee tidak menulis Java: ia mengisi empat baris di `deploy.sh` dan dua baris SQL. Jangan membuka
`aset/rusak.sh` di depan mentee.

## Persiapan lab (sekali saja, sebelum K1)

Jelaskan dulu dalam bahasa biasa, lalu kerjakan satu blok setiap kali:
- **Blok 1** menyalin berkas lab, lalu menyalakan PostgreSQL dan Nginx di dalam *container* (kotak terpisah untuk
  menjalankan program). Nginx adalah program penerima tamu yang meneruskan request ke aplikasi.
- **Blok 2** membuat proyek aplikasi dari Initializr (pembuat kerangka proyek Spring) dan menyalin kode jadi.
- **Blok 3** membangun aplikasi menjadi satu berkas `jar` bernama versi 1.

Ganti `<repo>` dengan lokasi repo, dan `<PG_TAG>` dengan tag mayor PostgreSQL dari tabel "Versi referensi":

```
export REPO=<repo>
export A=$REPO/modules/10-02-zero-downtime-deploy/aset
mkdir -p ~/labs/track10/10-02 && cd ~/labs/track10/10-02
cp -R $A/compose.yaml $A/nginx $A/app $A/v2 $A/alat.sh $A/deploy.sh $A/beban.py $A/rusak.sh .
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' '<PG_TAG>' $(openssl rand -hex 12) > .env
docker compose up -d --wait
```

Isi kedua versi dari tabel README:

```
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,jdbc,postgresql,flyway,actuator -d baseDir=toko -o toko.zip
unzip -q toko.zip && rm toko.zip toko/HELP.md toko/src/test/java/lab/idp/toko/*Tests.java
mkdir -p rilis toko/src/main/resources/db/migration
cp app/*.java toko/src/main/java/lab/idp/toko/
cp app/application.properties toko/src/main/resources/
cp app/V1__awal.sql toko/src/main/resources/db/migration/
(cd toko && ./mvnw -q -DskipTests clean package) && cp toko/target/toko-0.0.1-SNAPSHOT.jar rilis/toko-v1.jar
```

Build pertama mengunduh dependency sehingga bisa memakan beberapa menit.

**Di setiap terminal baru**, masuk ke folder lab dan muat singkatan perintah:

```
cd ~/labs/track10/10-02
. ./alat.sh
```

| Singkatan | Arti |
|---|---|
| `nyala` / `mati` | menyalakan / menghentikan dua instance versi 1 |
| `mulai <port> <jar>` | menyalakan satu instance |
| `tunggu_siap <port>` | menunggu sampai instance siap melayani |
| `hentikan <port>` | mengirim sinyal berhenti dan menunggu proses selesai |
| `atur <port> down` atau `aktif` | mengeluarkan atau memasukkan instance di Nginx |
| `pm -d <database> ...` | bertanya ke database |
| `kode <alamat>` | hanya mencetak nomor status jawaban (`000`: tidak ada jawaban) |

Cek cepat: `nyala` mencetak `semua siap`, `curl -s localhost:59028/api/produk/1; echo` menampilkan "Buku tulis",
lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-graceful-shutdown.md`, `k2-readiness.md`, `k3-rolling-dan-blue-green.md`, `k4-expand-contract.md`, `k5-rollback-dan-feature-flag.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Bayangkan kantin kampus yang ingin mengganti kasirnya di jam makan siang. Cara termudah: tutup loket, ganti orang,
buka lagi. Akibatnya antrean bubar, dan orang yang sedang membayar tidak tahu apakah uangnya sudah diterima.

Aplikasi punya masalah yang sama setiap kali diperbarui. Versi lama harus berhenti dan versi baru harus menyala,
padahal pengguna tidak pernah berhenti datang. *Downtime* adalah waktu ketika layanan tidak bisa dipakai.
*Deploy* adalah memasang versi baru aplikasi di tempat ia melayani pengguna.

**Pertanyaan pemantik** (sesudah cerita): menurut Anda, bagaimana kantin bisa berganti kasir tanpa menutup
loket? Semua jawaban diterima.

## Bekal dasar (jelaskan sebelum K1)

| Istilah | Arti |
|---|---|
| request dan response | satu permintaan dan jawabannya |
| proses | program yang sedang berjalan |
| instance | satu salinan aplikasi yang sedang berjalan |
| port | nomor yang membedakan program di satu komputer, seperti nomor loket |
| load balancer | pembagi request ke beberapa instance; di lab ini Nginx |
| database | tempat aplikasi menyimpan data secara tetap, tersusun dalam tabel |
| migration | berkas perubahan bentuk tabel yang dijalankan otomatis oleh Flyway (modul 4-05) |

## Gambaran besar

```text
                      +--> instance :59020 --+
 pengguna --> Nginx --+                      +--> PostgreSQL
            :59028    +--> instance :59021 --+

 deploy: keluarkan satu instance -> hentikan dengan sopan -> nyalakan versi baru
         -> tunggu siap -> masukkan lagi -> ulangi untuk instance berikutnya
```

K1 berhenti dengan sopan, K2 tanda siap, K3 urutan mengganti, K4 mengubah tabel tanpa merusak, K5 jalan pulang.

## Catatan mentor
TODO(mentor): cerita insiden nyata saat deploy.

## Rujukan
- Dokumentasi Spring Boot: Graceful Shutdown dan Application Availability. TODO(verify): URL
- Dokumentasi Nginx: modul `upstream` dan `proxy_next_upstream`. TODO(verify): URL
- Martin Fowler, "BlueGreenDeployment" dan "ParallelChange" (martinfowler.com). TODO(verify): URL
