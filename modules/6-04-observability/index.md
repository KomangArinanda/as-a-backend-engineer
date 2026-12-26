---
id: 6-04
title: "Observability: Actuator, Healthcheck, MDC, Metrics"
summary: Membuka endpoint Actuator seperlunya, membedakan liveness dan readiness di Compose, menulis log ber-traceId tanpa rahasia, membuat metrik bisnis, dan memilih alert yang bisa ditindaklanjuti.
track: 6
level: W
env: any
est_time: 270m
prereqs: [4-07]
status: draft
---

# Observability: Actuator, Healthcheck, MDC, Metrics

Folder modul: `modules/6-04-observability/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, Docker plus Compose, `curl`, `unzip`, dan
`bash`. Windows: pakai WSL2. Sediakan kurang lebih 1 GB RAM kosong. Lab memakai port `58640`
(aplikasi di Compose), `58642` dan `58643` (aplikasi yang jalan langsung), dan `56614` (database).
Project Compose bernama `idp-lab-6-04`.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
solusi lab dan Break-it sebelum ia mencoba. Koreksi terhadap slide: (1) slide memakai manifest
Kubernetes, modul ini memakai healthcheck Compose, yang **tidak** me-restart container `unhealthy`
(K2). (2) Readiness bawaan tidak memeriksa database (K2). (3) `include=*` saja belum menampilkan
nilai rahasia; yang membukanya setelan tambahan (K1). `TODO(mentor)`: cerita insiden nyata.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi variabel versi dari tabel README. `PG_TAG` cukup
versi mayor. Ganti password contoh dengan buatanmu (huruf, angka, dan tanda `-` saja).

```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/6-04-observability/aset
mkdir -p ~/labs/spring/6-04 && cd ~/labs/spring/6-04
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=pesanan -d packageName=lab.idp.pesanan -d dependencies=web,actuator,jdbc,postgresql -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/pesanan/PesananApplicationTests.java
cp -R $A/awal/java/. src/main/java/lab/idp/pesanan/
cp $A/awal/application.properties $A/awal/schema.sql src/main/resources/
cp $A/awal/compose.yaml .
printf 'PG_TAG=%s\nJAVA_VERSION=%s\nPOSTGRES_PASSWORD=%s\n' $PG_TAG $JAVA_VERSION rahasia-lab-604 > .env
./mvnw -q -DskipTests package
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
mkdir -p deploy && cp target/pesanan-*.jar deploy/app.jar
docker compose up -d
```

Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):

```
cd ~/labs/spring/6-04
export A=$REPO/modules/6-04-observability/aset
export SPRING_DATASOURCE_PASSWORD=$(sed -n 's/^POSTGRES_PASSWORD=//p' .env)
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests compile || return 1
  : > app.log
  java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.pesanan.PesananApplication --server.port=58642 "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    grep -q 'Started PesananApplication' app.log && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
api() { local p=$1; shift; curl -s -m 20 -w '\nstatus %{http_code}\n' "$@" "localhost:58642$p"; }
tunggu() {
  for i in $(seq 60); do
    curl -sf -m 5 -o /dev/null localhost:58640/actuator/health/liveness && { echo "app compose siap"; return 0; }
    sleep 2
  done
  echo "belum siap, cek: docker compose logs app"; return 1
}
bangun() {
  ./mvnw -q -DskipTests clean package && cp target/pesanan-*.jar deploy/app.new && mv deploy/app.new deploy/app.jar &&
  docker compose up -d --force-recreate --no-deps app && tunggu
}
```

Ada dua cara menjalankan aplikasi. `nyala` menjalankannya langsung di port `58642`, cepat untuk
eksperimen di K1 sampai K6. `bangun` men-deploy ke container di port `58640`, untuk lab dan
Break-it. `mati` hanya menghentikan proses lab yang kamu jalankan sendiri.

Cek cepat: `tunggu && nyala && api /actuator/health && mati` berakhir `status 200`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-actuator.md`, `k2-liveness-readiness.md`, `k3-mdc-traceid.md`, `k4-log-terstruktur.md`, `k5-metrics.md`, `k6-alert.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Pelanggan bilang pembayaran gagal. Aplikasi "jalan", log berisi ribuan baris tanpa hubungan satu
sama lain, dan tidak ada yang tahu sejak kapan atau seberapa sering.

**Pertanyaan pemantik:** kalau kamu tidak boleh masuk ke server, apa yang harus aplikasi ceritakan
sendiri supaya kamu tahu dia sehat, apa yang terjadi, dan kapan harus bangun?

## Gambaran besar

```text
  Docker/Compose ──► /actuator/health/{liveness,readiness}   K1 apa yang dibuka, K2 artinya
  request ──► filter traceId (K3) ──► service ──► database
                      └─► log JSON tanpa rahasia (K4)
                      └─► counter dan timer (K5) ──► aturan alert (K6)
```

## Catatan mentor
TODO(mentor): cerita insiden nyata (restart berulang, atau rahasia yang bocor lewat log).

## Rujukan
- Dokumentasi Spring Boot, "Actuator" (endpoint, health groups, metrics). TODO(verify): URL
- Dokumentasi Spring Boot, "Structured Logging". TODO(verify): URL
- Dokumentasi Docker Compose, `healthcheck` dan `restart`. TODO(verify): URL
