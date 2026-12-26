---
id: 6-06
title: "Outbound HTTP dan Resilience"
summary: Memanggil layanan lain dengan RestClient, memasang timeout, retry yang aman dengan idempotency key, circuit breaker, dan bulkhead, supaya aplikasi tetap responsif dan tidak menagih dua kali.
track: 6
level: W
env: any
est_time: 270m
prereqs: [4-07]
status: draft
---

# Outbound HTTP dan Resilience

Folder modul: `modules/6-06-http-client-dan-resilience/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, Docker plus Compose, `curl`, `unzip`, dan
`bash`. Windows: pakai WSL2. Sediakan kurang lebih 1 GB RAM kosong. Lab memakai port `58660`
(aplikasi), `58662` (payment stub), dan `56616` (database). Project Compose bernama
`idp-lab-6-06`. Tidak perlu akun atau layanan pembayaran asli.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
solusi lab dan Break-it sebelum ia mencoba. `TODO(mentor)`: cerita insiden nyata.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. `PG_TAG` cukup versi mayor. Ganti password contoh dengan
buatanmu (huruf, angka, dan tanda `-` saja). Build pertama mengunduh dependency, bisa beberapa menit.

```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/6-06-http-client-dan-resilience/aset
mkdir -p ~/labs/spring/6-06 && cd ~/labs/spring/6-06
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=bayar -d packageName=lab.idp.bayar -d dependencies=web,spring-restclient,jdbc,postgresql -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/bayar/BayarApplicationTests.java
cp $A/awal/java/*.java src/main/java/lab/idp/bayar/
cp $A/awal/application.properties $A/awal/schema.sql src/main/resources/
cp $A/awal/compose.yaml $A/Stub.java .
sh $A/pasang-resilience4j.sh
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' $PG_TAG rahasia-lab-606 > .env
./mvnw -q -DskipTests compile dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
docker compose up -d --wait
```

Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):

```
cd ~/labs/spring/6-06
export A=$REPO/modules/6-06-http-client-dan-resilience/aset
export SPRING_DATASOURCE_PASSWORD="$(sed -n 's/^POSTGRES_PASSWORD=//p' .env)"
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
stubmati() { [ -n "$STUB" ] && kill $STUB 2>/dev/null && wait $STUB 2>/dev/null; STUB=; }
stub() {
  stubmati
  : > stub.log
  java -Xmx64m Stub.java > stub.log 2>&1 &
  STUB=$!
  for i in $(seq 30); do grep -q 'stub siap' stub.log && { echo "stub siap"; return 0; }; sleep 1; done
  echo "stub gagal start, lihat stub.log"; return 1
}
nyala() {
  mati
  ./mvnw -q -DskipTests compile || return 1
  : > app.log
  java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.bayar.BayarApplication --server.port=58660 "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    grep -q 'Started BayarApplication' app.log && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
api() { local p=$1; shift; curl -s -m 30 -w '\nstatus %{http_code} waktu %{time_total}s\n' "$@" "localhost:58660$p"; }
atur() { curl -s "localhost:58662/_admin/set?$1"; }
hitung() { curl -s localhost:58662/_admin/stats; }
kosong() { curl -s localhost:58662/_admin/reset; }
```

**Payment stub** (`Stub.java`) adalah gateway pembayaran palsu yang bisa kamu atur:

| Perintah | Efek pada `POST /charges` |
|---|---|
| `atur delayMs=3000` | jawaban ditunda 3 detik (tagihan sudah tercatat) |
| `atur fail=2` | 2 request berikutnya dijawab `503`, tidak menagih (`-1` = terus) |
| `atur lose=1` | menagih, lalu menjawab `500` (jawaban "hilang") |
| `hitung` | jumlah panggilan, tagihan, dan panggilan serentak terbanyak |
| `kosong` | hapus semua catatan dan setelan |

Jumlah `13` selalu ditolak `422`. Header `Idempotency-Key` yang sama tidak menagih ulang.

Cek cepat: `stub && nyala && api /ping && mati && stubmati` menampilkan `pong` dan `status 200`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-restclient.md`, `k2-timeout.md`, `k3-retry-idempotency.md`, `k4-circuit-breaker.md`, `k5-bulkhead-transaksi.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Gateway pembayaran melambat. Lima menit kemudian seluruh aplikasimu ikut tidak menjawab, termasuk
halaman yang tidak ada hubungannya dengan pembayaran. Sesudah pulih, beberapa pelanggan tertagih dua kali.

**Pertanyaan pemantik:** kalau kamu mengirim request bayar lalu tidak ada jawaban, apakah uang
pelanggan sudah terpotong?

## Gambaran besar

```text
  POST /orders/{id}/pay
     └─ simpan PENDING + idempotency key      (K3, commit dulu: K5)
     └─ bulkhead (K5) ─ retry (K3) ─ circuit breaker (K4) ─ RestClient (K1) + timeout (K2) ─► gateway
     └─ PAID / DECLINED / tetap PENDING (fallback, K4)
```

## Catatan mentor
TODO(mentor): cerita insiden nyata (tagihan ganda atau dependency lambat).

## Rujukan
- Spring Framework, "REST Clients": https://docs.spring.io/spring-framework/reference/integration/rest-clients.html
- Spring Framework, "Resilience Features": https://docs.spring.io/spring-framework/reference/core/resilience.html
- Resilience4j, "CircuitBreaker": https://resilience4j.readme.io/docs/circuitbreaker
