---
id: 9-06
title: "Connection Pool"
summary: Memahami biaya membuka koneksi database, menentukan ukuran pool dengan hukum Little, membaca metrik pool, mengatur timeout dan leak detection, serta menghitung total koneksi dari banyak instance.
track: 9
level: W
env: any
est_time: 210m
prereqs: [4-08]
status: draft
---

# Connection Pool

Folder modul: `modules/9-06-connection-pool/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di
`README.MD`.

**Lingkungan:** `env: any`. Perlu JDK, `curl`, `unzip`, `python3`, bash, serta
Docker Engine dan Compose (Windows: WSL2). Folder kerja Anda
`~/labs/track9/9-06/`. Modul ini berdiri sendiri: PostgreSQL di port `56916`,
aplikasi di port `58960` dan `58961`. Data latihan disimpan di memori, jadi bila
container berhenti, ulangi blok 1. Unduhan Maven pertama bisa beberapa menit.

**Catatan untuk agen:** bahasa modul ini formal, sapa "Anda", istilah teknis
tetap bahasa Inggris. Blok kode ditulis menjorok, sajikan tanpa indentasi.
Pembaca mengikuti `protocol/audience.md`. Ingatkan arti tiap istilah saat
dipakai. Kerangka Java sudah lengkap; mentee hanya mengisi dua baris konfigurasi
dan satu method. Jangan membuka `aset/rusak.sh` di depan mentee.

## Persiapan lab (sekali saja, sebelum K1)

Jelaskan dulu, lalu kerjakan satu blok tiap kali:
- **Database** adalah program penyimpan data. Di sini PostgreSQL, dijalankan
  oleh **Docker** dalam kotak terpisah (*container*).
- **Port** adalah nomor pintu tempat program menerima sambungan.
- **Instance** adalah satu salinan aplikasi yang sedang berjalan.
- Blok 1 menyalakan database dan mengisi data. Blok 2 membuat proyek aplikasi.
  Blok 3 membuat singkatan perintah.

Ganti `<repo>` dengan lokasi repo, `<PG_TAG>` dengan tag mayor PostgreSQL dari
tabel "Versi referensi", dan `<password-latihan>` dengan password acak Anda:
  ```
  export REPO=<repo>
  export A=$REPO/modules/9-06-connection-pool/aset
  mkdir -p ~/labs/track9/9-06/sql && cd ~/labs/track9/9-06
  cp $A/compose.yaml $A/beban.py $A/BiayaKoneksi.java $A/rusak.sh .
  cp $A/seed.sql sql/
  printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' '<PG_TAG>' '<password-latihan>' > .env
  docker compose up -d --wait
  export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)
  docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -v pw="$DB_PASSWORD" -q -f /sql/seed.sql
  ```
Pesan `NOTICE ... does not exist, skipping` wajar. Lalu buat proyek aplikasi dari
Initializr dan salin kerangkanya. Isi kedua versi dari tabel README:
  ```
  export BOOT_VERSION=<isi dari README>
  export JAVA_VERSION=<isi dari README>
  curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=kasir -d packageName=lab.idp.kasir -d dependencies=web,jdbc,actuator,postgresql -o x.zip
  unzip -q x.zip && rm x.zip src/test/java/lab/idp/kasir/KasirApplicationTests.java
  cp $A/kode/*.java src/main/java/lab/idp/kasir/
  cp $A/kode/application.properties src/main/resources/
  ./mvnw -q -DskipTests compile
  ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
  ```
Blok 3. **Ketik ulang di tiap terminal baru.** `pm` bertanya ke database sebagai
admin, `nyala` menyalakan satu instance, `nyala2` dua, `mati` mematikan.
  ```
  cd ~/labs/track9/9-06
  export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)
  pm() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
  mati() { for p in $APP_A $APP_B; do kill $p 2>/dev/null; wait $p 2>/dev/null; done; APP_A=; APP_B=; }
  tunggu() {
    for i in $(seq 90); do
      grep -q 'DATABASE SIAP' "$2" 2>/dev/null && return 0
      kill -0 $1 2>/dev/null || break
      sleep 1
    done
    echo "gagal start, lihat $2"; return 1
  }
  nyala() {
    mati
    ./mvnw -q -DskipTests clean compile || return 1
    : > a.log
    APP_PORT=58960 java -Xmx192m -cp "target/classes:$(cat cp.txt)" lab.idp.kasir.KasirApplication > a.log 2>&1 &
    APP_A=$!
    tunggu $APP_A a.log && echo "instance A siap"
  }
  nyala2() {
    nyala || return 1
    : > b.log
    APP_PORT=58961 java -Xmx192m -cp "target/classes:$(cat cp.txt)" lab.idp.kasir.KasirApplication > b.log 2>&1 &
    APP_B=$!
    tunggu $APP_B b.log && echo "instance B siap"
  }
  ```
Cek cepat: `nyala` mencetak `instance A siap`, `curl -s localhost:58960/api/produk`
menampilkan tiga produk, lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-biaya-koneksi.md`, `k2-ukuran-pool.md`, `k3-timeout-dan-leak.md`, `k4-banyak-instance-dan-pooler.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Di warung makan, setiap pelanggan yang datang membuat pemiliknya membeli
piring baru, memakainya sekali, lalu membuangnya. Waktu habis untuk membeli
piring, bukan memasak. Warung lain punya sepuluh piring yang dicuci dan dipakai
bergantian. Tetapi saat warung ramai, sepuluh piring itu bisa habis dan pelanggan
berikutnya harus menunggu.

Aplikasi menghadapi hal yang sama saat berbicara dengan database.

**Pertanyaan pemantik:** berapa piring yang sebaiknya dimiliki warung, dan apa
akibatnya bila terlalu banyak?

## Gambaran besar

```
  request ─► aplikasi ─► pool (beberapa koneksi siap pakai) ─► database
                          ▲ pinjam, pakai, kembalikan            ▲ punya batas koneksi
  K1 mengapa ada pool   K2 berapa besar   K3 saat macet   K4 banyak instance
```

**Request** adalah satu permintaan kepada aplikasi. **Koneksi** adalah sambungan
yang terbuka antara aplikasi dan database. **Pool** adalah kumpulan koneksi yang
dibuka sekali lalu dipinjamkan bergantian.

## Catatan mentor
TODO(mentor): cerita insiden nyata (database menolak koneksi baru).

## Rujukan
- README HikariCP (bagian konfigurasi) dan halaman wiki "About Pool Sizing". TODO(verify): URL
- Dokumentasi PostgreSQL: parameter `max_connections` dan `statement_timeout`. TODO(verify): URL
- Dokumentasi PgBouncer: mode pooling. TODO(verify): URL
