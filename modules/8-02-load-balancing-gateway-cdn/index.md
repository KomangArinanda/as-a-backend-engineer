---
id: 8-02
title: "Load Balancing, API Gateway, dan CDN"
summary: Membagi traffic ke dua instance dengan Nginx, menangani instance yang mati atau sakit, memasang aturan gateway, dan menyimpan file statis di shared cache.
track: 8
level: W
env: any
est_time: 270m
prereqs: [8-01]
status: draft
---

# Load Balancing, API Gateway, dan CDN

Folder modul: `modules/8-02-load-balancing-gateway-cdn/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Anda memerlukan JDK, Docker dengan Compose, `curl`, `unzip`, `openssl`, dan
`bash`. Windows: gunakan WSL2. Sediakan kurang lebih 1 GB RAM kosong. Lab memakai port `58820` (app1),
`58821` (app2), `58823` (Nginx L7), dan `58824` (Nginx L4), hanya di `127.0.0.1`. Project Compose:
`idp-lab-8-02`. Tidak ada database.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

**Catatan untuk agen:** blok kode ditulis menjorok. Sajikan tanpa indentasi saat mentee menyalin.
Jangan membuka solusi lab, isi `aset/perbaikan/`, dan isi sabotase Break-it sebelum ia mencoba.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring. Build dan `docker compose up` pertama mengunduh dependency dan
image, jadi bisa memakan beberapa menit dan memerlukan internet.

```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/8-02-load-balancing-gateway-cdn/aset
mkdir -p ~/labs/track8/8-02 && cd ~/labs/track8/8-02
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/toko/TokoApplicationTests.java
cp $A/java/*.java src/main/java/lab/idp/toko/
mkdir -p src/main/resources/static deploy && cp -R $A/statis src/main/resources/static/
cp -R $A/compose.yaml $A/nginx .
printf 'JAVA_VERSION=%s\nNGINX_IMAGE=nginx:alpine\nTOKO_SECRET=%s\n' $JAVA_VERSION $(openssl rand -hex 32) > .env
./mvnw -q -DskipTests package && cp target/toko-0.0.1-SNAPSHOT.jar deploy/toko.jar
docker compose up -d
```

Fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):

```
cd ~/labs/track8/8-02
export A=$REPO/modules/8-02-load-balancing-gateway-cdn/aset
G=http://127.0.0.1:58823
siap() {
  for i in $(seq 120); do
    curl -sf -o /dev/null http://127.0.0.1:58820/api/produk/1 && curl -sf -o /dev/null http://127.0.0.1:58821/api/produk/1 && { echo "app siap"; return 0; }
    sleep 1
  done
  echo "app belum siap, lihat: docker compose logs app1 app2"; return 1
}
muat() { docker compose exec -T web nginx -t -q && docker compose exec -T web nginx -s reload >/dev/null 2>&1; sleep 2; }
x() { curl -s -o /dev/null -D - "$@" | tr -d '\r' | grep -i '^x-instance' | cut -d' ' -f2 | tr '\n' ' '; echo; }
siapa() { for i in $(seq ${1:-10}); do x $G/api/produk/1; done | sort | uniq -c; }
kode() { for i in $(seq ${1:-10}); do curl -s -o /dev/null -w '%{http_code}\n' $G/api/produk/1; done | sort | uniq -c; }
waktu() { for i in $(seq ${1:-10}); do curl -s -o /dev/null -w '%{http_code} %{time_total}\n' $G/api/produk/1; done; }
banyak() {
  mulai=$(date +%s)
  seq 40 | xargs -P 4 -I{} curl -s -o /dev/null -D - $G/api/produk/1 | tr -d '\r' | grep -i '^x-instance' | sort | uniq -c
  echo "total=$(($(date +%s) - mulai)) detik"
}
pasang() {
  ./mvnw -q -DskipTests package && cp target/toko-0.0.1-SNAPSHOT.jar deploy/baru.jar &&
  mv deploy/baru.jar deploy/toko.jar && docker compose up -d --force-recreate app1 app2 && siap && muat
}
```

Cek cepat: `siap && x $G/api/produk/1` menampilkan `app siap` lalu `app1`.

## Peralatan lab

| Container | Peran |
|---|---|
| `web` | Nginx: load balancer L7 (`:58823`), load balancer L4 (`:58824`), gateway, dan shared cache |
| `app1`, `app2` | dua instance aplikasi `toko` yang sama; header `X-Instance` menyebut yang menjawab |

Alat lab `/admin/tunda`, `/admin/sakit`, dan `/admin/mati` membuat satu instance lambat, menjawab `503`, atau
menghentikan prosesnya. Hidupkan lagi dengan `docker compose up -d --force-recreate app2 && siap && muat`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-l4-vs-l7.md`, `k2-algoritma.md`, `k3-health-check-failover.md`, `k4-api-gateway.md`, `k5-cdn.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Toko Anda berjalan pada satu instance. Saat ramai, response melambat, dan setiap deploy membuat toko mati
beberapa detik. Tim menambah instance kedua, lalu muncul keluhan yang tidak pernah ada saat instance-nya satu.

**Pertanyaan pemantik:** klien hanya mengenal satu alamat. Siapa yang memilih instance, dan atas dasar apa?

## Gambaran besar

```text
 klien ──► CDN (edge) ──► gateway / load balancer ──┬──► app1
           salinan dekat    pilih instance, aturan  └──► app2
           pengguna         health check, cache
```

Di lab, satu Nginx memerankan gateway, load balancer, dan shared cache. CDN sungguhan tidak dipakai.

## Catatan mentor
TODO(mentor): cerita insiden nyata (instance mati atau session hilang sesudah scale out).

## Rujukan
- Nginx, `ngx_http_upstream_module`: https://nginx.org/en/docs/http/ngx_http_upstream_module.html
- Nginx, `proxy_next_upstream`: https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_next_upstream
- Nginx, `ngx_stream_core_module`: https://nginx.org/en/docs/stream/ngx_stream_core_module.html
- RFC 9111, HTTP Caching: https://www.rfc-editor.org/rfc/rfc9111
