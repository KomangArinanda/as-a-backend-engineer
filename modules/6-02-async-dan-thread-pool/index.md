---
id: 6-02
title: "@Async, Thread Pool, dan Graceful Shutdown"
summary: Memindahkan pekerjaan lambat ke executor sendiri dengan ukuran dan rejection policy yang dipahami, membawa traceId ke thread async, dan menutup aplikasi tanpa membuang tugas yang antre.
track: 6
level: W
env: any
est_time: 270m
prereqs: [4-08]
status: draft
---

# @Async, Thread Pool, dan Graceful Shutdown

Folder modul: `modules/6-02-async-dan-thread-pool/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan `bash`. Windows:
pakai WSL2. Tanpa database dan tanpa Docker. Aplikasi lab membuka port `58620`. Unduhan Maven
pertama bisa makan beberapa menit.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
solusi lab dan Break-it sebelum ia mencoba. Koreksi terhadap slide: (1) klaim "default `@Async`
membuat thread tanpa batas" tidak tepat untuk Spring Boot; yang tanpa batas antreannya (K1).
(2) Contoh core 10, max 50, queue 1000 menyesatkan (K2). (3) `CallerRunsPolicy` membuang tugas
kalau executor sudah shutdown (K3). `TODO(mentor)`: cerita insiden nyata.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/6-02-async-dan-thread-pool/aset
mkdir -p ~/labs/spring/6-02 && cd ~/labs/spring/6-02
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=notif -d packageName=lab.idp.notif -d dependencies=web -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/notif/NotifApplicationTests.java
cp -R $A/awal/. src/main/java/lab/idp/notif/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=notif
spring.main.banner-mode=off
server.port=${APP_PORT:58620}
logging.pattern.level=%5p [traceId=%X{traceId:-}]
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):
```
cd ~/labs/spring/6-02
export A=$REPO/modules/6-02-async-dan-thread-pool/aset
export APP_PORT=58620
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  : > app.log
  java -Xmx384m -cp "target/classes:$(cat cp.txt)" lab.idp.notif.NotifApplication "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    grep -q 'Started NotifApplication' app.log && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
```
`mati` mengirim `SIGTERM` hanya ke aplikasi lab ini, lalu menunggu sampai ia selesai.
Cek cepat: `nyala && api '/pesanan?id=1' -X POST` menjawab `status 202`, lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-async-dan-proxy.md`, `k2-ukuran-pool.md`, `k3-rejection-policy.md`, `k4-exception-async.md`, `k5-mdc-taskdecorator.md`, `k6-graceful-shutdown.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Checkout lambat karena menunggu server email. Sesudah dibuat "async", ada email yang hilang tiap
kali deploy, log worker tidak bisa dihubungkan ke request, dan kegagalan tidak terlihat.

**Pertanyaan pemantik:** kalau pekerjaan dipindah ke belakang layar, siapa yang sekarang
bertanggung jawab atas antreannya, errornya, dan nasibnya saat aplikasi dimatikan?

## Gambaran besar

```
  request ─► controller ─► [proxy @Async] ─► antrean ─► worker ─► server email
               traceId      K1        │ K2 ukuran  K3 penuh?   K4 gagal?
                  └── TaskDecorator (K5) ─────────────────┘
  SIGTERM ─► server selesaikan request ─► executor habiskan antrean (K6) ─► keluar
```

## Catatan mentor
TODO(mentor): cerita insiden nyata (notifikasi hilang saat deploy, atau antrean menumpuk).

## Rujukan
- Dokumentasi Spring Framework, "Task Execution and Scheduling". TODO(verify): URL
- Dokumentasi Spring Boot, "Graceful Shutdown". TODO(verify): URL
