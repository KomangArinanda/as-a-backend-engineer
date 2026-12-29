---
id: 10-04
title: "Capacity Planning"
summary: Memperkirakan QPS, penyimpanan, dan bandwidth, memakai hukum Little, menguji beban, membaca persentil, menemukan titik jenuh dan bottleneck, serta menyisakan headroom.
track: 10
level: W
env: any
est_time: 240m
prereqs: [9-06, 6-04]
status: draft
---

# Capacity Planning

Folder modul: `modules/10-04-capacity-planning/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di
`README.MD`.

**Lingkungan:** `env: any`. Perlu JDK, `curl`, `unzip`, bash, serta Docker Engine
dan Compose (Windows: WSL2). Folder kerja Anda `~/labs/track10/10-04/`.
PostgreSQL di port `57014`, aplikasi di port `59040`. Data latihan disimpan di
memori, jadi bila container berhenti, ulangi blok 1. Unduhan Maven pertama bisa
beberapa menit.

**Batas keselamatan:** uji beban hanya ke komputer Anda sendiri (`127.0.0.1`).
Jangan pernah menguji beban layanan orang lain tanpa izin tertulis. Generator
beban membatasi diri sampai 60 request bersamaan dan 20 detik.

**Catatan untuk agen:** bahasa modul ini formal, sapa "Anda", istilah teknis
tetap bahasa Inggris. Blok kode ditulis menjorok, sajikan tanpa indentasi.
Pembaca mengikuti `protocol/audience.md`. Kerangka Java sudah lengkap; mentee
hanya mengisi empat baris hitungan. Jangan membuka `aset/rusak.sh` di depan
mentee.

## Persiapan lab (sekali saja, sebelum K1)

Jelaskan dulu, lalu kerjakan satu blok tiap kali:
- **Database** adalah program penyimpan data. Di sini PostgreSQL, dijalankan
  oleh **Docker** dalam kotak terpisah (*container*).
- **Generator beban** adalah program yang berpura-pura menjadi banyak pengguna.
  Di modul ini berkasnya `Beban.java`.
- Blok 1 menyalakan database dan mengisi data. Blok 2 membuat proyek aplikasi.
  Blok 3 membuat singkatan perintah.

Ganti `<repo>` dengan lokasi repo, `<PG_TAG>` dengan tag mayor PostgreSQL dari
tabel "Versi referensi", dan `<password-latihan>` dengan password acak Anda:
  ```
  export REPO=<repo>
  export A=$REPO/modules/10-04-capacity-planning/aset
  mkdir -p ~/labs/track10/10-04/sql && cd ~/labs/track10/10-04
  cp $A/compose.yaml $A/Beban.java $A/Estimasi.java $A/rusak.sh .
  cp $A/seed.sql sql/
  printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' '<PG_TAG>' '<password-latihan>' > .env
  docker compose up -d --wait
  docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -q -f /sql/seed.sql
  ```
Pesan `NOTICE ... does not exist, skipping` wajar. Lalu buat proyek aplikasi dari
Initializr dan salin kerangkanya. Isi kedua versi dari tabel README:
  ```
  export BOOT_VERSION=<isi dari README>
  export JAVA_VERSION=<isi dari README>
  curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,jdbc,actuator,postgresql -o x.zip
  unzip -q x.zip && rm x.zip src/test/java/lab/idp/toko/TokoApplicationTests.java
  cp $A/kode/*.java src/main/java/lab/idp/toko/
  cp $A/kode/application.properties src/main/resources/
  ./mvnw -q -DskipTests compile
  ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
  ```
Blok 3. **Ketik ulang di tiap terminal baru.** `pm` bertanya ke database, `nyala`
menyalakan aplikasi, `mati` mematikannya.
  ```
  cd ~/labs/track10/10-04
  export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)
  pm() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
  mati() { if [ -n "$APP" ]; then kill $APP 2>/dev/null; wait $APP 2>/dev/null; APP=; fi; }
  nyala() {
    mati
    ./mvnw -q -DskipTests clean compile || return 1
    : > app.log
    java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication > app.log 2>&1 &
    APP=$!
    for i in $(seq 90); do
      grep -q 'APLIKASI SIAP' app.log && { echo "aplikasi siap"; return 0; }
      kill -0 $APP 2>/dev/null || break
      sleep 1
    done
    echo "gagal start, lihat app.log"; return 1
  }
  ```
Cek cepat: `nyala` mencetak `aplikasi siap`, `curl -s localhost:59040/api/produk/1`
menampilkan satu produk, lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-estimasi.md`, `k2-hukum-little.md`, `k3-load-test-dan-persentil.md`, `k4-titik-jenuh-dan-headroom.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Panitia pensi sekolah memesan konsumsi. Terlalu sedikit, tamu tidak kebagian.
Terlalu banyak, uang terbuang. Panitia yang baik menghitung dulu: kira-kira
berapa tamu, kapan mereka datang paling ramai, dan berapa yang sanggup dilayani
satu meja. Lalu mereka mencoba satu meja untuk memastikan hitungannya.

Pemilik aplikasi menghadapi pertanyaan yang sama sebelum hari promo besar.

**Pertanyaan pemantik:** bila Anda diminta menyiapkan konsumsi untuk 1.000 tamu,
angka apa lagi yang ingin Anda ketahui?

## Gambaran besar

```
  asumsi ─► estimasi ─► uji beban ─► titik jenuh ─► headroom ─► keputusan
             K1          K3            K4             K4
                  K2 hukum Little: alat untuk memeriksa angka di tiap tahap
```

**Request** adalah satu permintaan kepada aplikasi. **Capacity planning** adalah
memperkirakan sumber daya yang dibutuhkan sebelum beban datang, lalu
memeriksanya dengan pengukuran.

## Catatan mentor
TODO(mentor): cerita nyata layanan yang tumbang saat hari ramai.

## Rujukan
- Google, *Site Reliability Engineering*, bab tentang overload. TODO(verify): URL
- Dokumentasi PostgreSQL: fungsi ukuran objek database. TODO(verify): URL
- John D. C. Little, pembuktian hukum Little. TODO(verify): rujukan lengkap
