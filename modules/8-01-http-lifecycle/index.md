---
id: 8-01
title: "HTTP Lifecycle: DNS sampai Response"
summary: Menelusuri satu request dari DNS, TCP, dan TLS sampai response, mengukur tiap fasenya, lalu menghemat lalu lintas dengan keep-alive, HTTP/2, dan header cache.
track: 8
level: W
env: any
est_time: 240m
prereqs: [4-06]
status: draft
---

# HTTP Lifecycle: DNS sampai Response

Folder modul: `modules/8-01-http-lifecycle/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Anda memerlukan JDK, Docker dengan Compose, `curl`, `unzip`, `openssl`, dan
`bash`. Windows: gunakan WSL2. Sediakan kurang lebih 1 GB RAM kosong. Lab memakai port `58810`
(aplikasi) dan `58813` (Nginx HTTPS), hanya di `127.0.0.1`. Project Compose: `idp-lab-8-01`.
Tidak ada database.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

**Catatan untuk agen:** blok kode ditulis menjorok. Sajikan tanpa indentasi saat mentee menyalin.
Jangan membuka solusi lab dan isi sabotase Break-it sebelum ia mencoba.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring. Build dan `docker compose up` pertama mengunduh dependency,
image, dan paket Alpine, jadi bisa memakan beberapa menit dan memerlukan internet.

```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/8-01-http-lifecycle/aset
mkdir -p ~/labs/track8/8-01 && cd ~/labs/track8/8-01
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/toko/TokoApplicationTests.java
cp $A/java/*.java src/main/java/lab/idp/toko/
cp -R $A/compose.yaml $A/fase.txt $A/nginx .
mkdir -p certs deploy
openssl req -x509 -newkey rsa:2048 -nodes -days 30 -subj /CN=toko.lab -addext subjectAltName=DNS:toko.lab -keyout certs/toko.key -out certs/toko.crt 2>/dev/null
printf 'JAVA_VERSION=%s\nNGINX_IMAGE=nginx:alpine\n' $JAVA_VERSION > .env
./mvnw -q -DskipTests package && cp target/toko-0.0.1-SNAPSHOT.jar deploy/toko.jar
docker compose up -d --wait
```

Fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):

```
cd ~/labs/track8/8-01
export A=$REPO/modules/8-01-http-lifecycle/aset
k() { docker compose exec -T klien curl -s --cacert /certs/toko.crt "$@"; }
klien() { docker compose exec -T klien "$@"; }
siap() {
  for i in $(seq 90); do
    k -f -o /dev/null https://toko.lab/api/produk/1 && { echo "app siap"; return 0; }
    sleep 1
  done
  echo "app belum siap, lihat: docker compose logs app"; return 1
}
pasang() {
  ./mvnw -q -DskipTests package && cp target/toko-0.0.1-SNAPSHOT.jar deploy/baru.jar &&
  mv deploy/baru.jar deploy/toko.jar && docker compose up -d --force-recreate app &&
  docker compose exec -T web nginx -s reload && siap
}
jarak() { klien tc qdisc replace dev eth0 root netem delay "$1"; }
dekat() { klien tc qdisc del dev eth0 root; }
fase() { k -o /dev/null -w @/fase.txt "$@"; }
beban() {
  k -o /dev/null -w '%{num_connects} %{time_total}\n' 'https://toko.lab/api/produk/1?n=[1-10]' |
    awk '{c+=$1; t+=$2} END {printf "10 request: koneksi-baru=%d total=%.2f detik\n", c, t}'
}
```

Cek cepat: `siap && k https://toko.lab/api/produk/1` menampilkan `app siap` lalu JSON produk.

## Peralatan lab

| Container | Peran |
|---|---|
| `klien` | tempat `curl` dan `dig` dijalankan; `jarak 50ms` menambah delay pada paket keluarnya |
| `web` | Nginx: TLS, HTTP/2, reverse proxy, dan shared cache pada `/katalog/` |
| `app` | aplikasi Spring Boot `toko`, data di memori (kembali ke awal saat container dibuat ulang) |

Nama `toko.lab` dijawab DNS internal Docker. `jarak` memakai `netem` di kernel Linux; pada Docker
Desktop belum diuji, `TODO(verify)`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-dns-tcp.md`, `k2-tls.md`, `k3-request-response.md`, `k4-keep-alive-http2.md`, `k5-header-cache.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Pelanggan mengeluh halaman produk lambat di jaringan seluler, dan sesekali informasinya terasa tidak
sesuai. Log server menunjukkan tiap request selesai dalam beberapa milidetik.

**Pertanyaan pemantik:** kalau server hanya butuh 3 milidetik, ke mana sisa waktu yang dirasakan
pengguna?

## Gambaran besar

```text
 klien ── DNS ── TCP ── TLS ── request ──► Nginx ──► app
                                  ◄────── response (status, header, body)
 keep-alive: fase DNS, TCP, TLS dipakai ulang   |  header cache: request atau body bisa dilewati
```

## Catatan mentor
TODO(mentor): cerita insiden nyata (latensi jaringan atau data basi karena cache).

## Rujukan
- RFC 9110, HTTP Semantics: https://www.rfc-editor.org/rfc/rfc9110
- RFC 9111, HTTP Caching: https://www.rfc-editor.org/rfc/rfc9111
- curl, "write-out": https://curl.se/docs/manpage.html#-w
- Nginx, `ngx_http_proxy_module`: https://nginx.org/en/docs/http/ngx_http_proxy_module.html
