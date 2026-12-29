---
id: 8-04
title: "WebSockets dan SSE"
summary: Belajar dari nol cara server mengabari browser begitu ada perubahan, dengan polling, SSE, dan WebSocket, lalu melewati Nginx dan dua instance.
track: 8
level: W
env: any
est_time: 270m
prereqs: [8-02]
status: draft
---

# WebSockets dan SSE

Folder modul: `modules/8-04-websocket-dan-sse/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Anda memerlukan JDK, Docker dengan Compose, `curl`, `unzip`, `perl`, dan `bash`.
Windows: gunakan WSL2. Sediakan kurang lebih 1 GB RAM kosong. Lab memakai port `58840` (app1), `58841`
(app2), `58843` (Nginx), dan `58844` (Nginx untuk latihan), semuanya hanya di `127.0.0.1`. Project
Compose: `idp-lab-8-04`.

**Pembaca:** mahasiswa semester awal yang belum mengenal istilah backend. Mentor menjelaskan setiap istilah
sebelum memakainya, maju satu langkah kecil, dan tidak menanyakan hal yang belum diajarkan. Sapa mentee
dengan "Anda"; istilah teknis tetap dalam bahasa Inggris.

**Catatan untuk agen:** blok kode ditulis menjorok. Sajikan tanpa indentasi saat mentee menyalin.
Jangan membuka solusi lab, isi `aset/perbaikan/`, dan isi sabotase Break-it sebelum ia mencoba.

## Masalah

Anda memesan makanan lalu menunggu. Ada dua cara mengetahui apakah pesanan sudah siap. Cara pertama: Anda
maju ke kasir setiap menit dan bertanya, "Sudah jadi?" Cara kedua: Anda duduk, lalu kasir memanggil nomor
Anda saat pesanan siap. Aplikasi pesan antar menghadapi hal yang sama. Pesanan berubah dari "diterima" ke
"dikemas" lalu "dikirim", dan layar Anda harus ikut berubah tanpa Anda tekan tombol muat ulang.

**Pertanyaan pemantik:** dari dua cara di kantin tadi, mana yang Anda pilih bila antreannya seratus orang,
dan mengapa?

## Gambaran besar

Empat istilah dasar, sebelum melihat gambar:

- **Server**: program yang menunggu permintaan dan menjawabnya, seperti kasir.
- **Client**: program yang meminta, misalnya browser di ponsel Anda.
- **Request** dan **response**: permintaan dari client dan jawaban dari server.
- **Reverse proxy**: perantara di depan server yang meneruskan request dan response. Di lab, perannya
  dimainkan program bernama Nginx.

```text
 client (ponsel Anda) ──► reverse proxy (Nginx) ──► server aplikasi
                      ◄── kabar terbaru ◄─────────
```

Biasanya server hanya menjawab bila ditanya. Modul ini membahas cara agar kabar baru sampai ke client
secepatnya, lalu dua hal yang membuatnya rusak di dunia nyata: perantara, dan server yang lebih dari satu.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring. Langkah ini membuat proyek aplikasi kosong, menyalin berkas lab, lalu
menjalankannya. Unduhan pertama bisa beberapa menit dan memerlukan internet.

```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/8-04-websocket-dan-sse/aset
mkdir -p ~/labs/track8/8-04 && cd ~/labs/track8/8-04
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,websocket,data-redis -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/toko/TokoApplicationTests.java
cp $A/java/*.java src/main/java/lab/idp/toko/
mkdir -p deploy && cp -R $A/compose.yaml $A/nginx .
printf 'JAVA_VERSION=%s\nNGINX_IMAGE=nginx:alpine\nREDIS_IMAGE=redis:alpine\n' $JAVA_VERSION > .env
./mvnw -q -DskipTests package && cp target/toko-0.0.1-SNAPSHOT.jar deploy/toko.jar
docker compose up -d
```

Fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):

```
cd ~/labs/track8/8-04
export A=$REPO/modules/8-04-websocket-dan-sse/aset
D=http://127.0.0.1:58840   # langsung ke aplikasi
G=http://127.0.0.1:58843   # lewat Nginx
L=http://127.0.0.1:58844   # lewat Nginx, khusus latihan
siap() {
  for i in $(seq 120); do
    curl -sf -o /dev/null $D/api/pesanan/1 && { echo "app siap"; return 0; }
    sleep 1
  done
  echo "app belum siap, lihat: docker compose logs app1"; return 1
}
muat() { docker compose exec -T web nginx -t -q && docker compose exec -T web nginx -s reload >/dev/null 2>&1; sleep 2; }
pasang() {
  ./mvnw -q -DskipTests package && cp target/toko-0.0.1-SNAPSHOT.jar deploy/baru.jar &&
  mv deploy/baru.jar deploy/toko.jar && docker compose up -d --force-recreate app1 && siap && muat
}
klien() { java -Xmx64m $A/Klien.java "$@"; }
jam() { perl -MTime::HiRes=time -e '$|=1; $s=time; while(sysread(STDIN,$b,4096)){ $b=~s/\n+/ | /g; printf "t=+%.1fs %s\n", time-$s, $b }'; }
```

- `muat` menyuruh Nginx membaca ulang berkas konfigurasinya.
- `pasang` membangun ulang aplikasi sesudah Anda mengubah kode Java.
- `klien` menjalankan program client kecil yang sudah disediakan.
- `jam` menuliskan, di depan setiap potongan jawaban, detik ke berapa potongan itu tiba.

Cek cepat: `siap && curl -s $G/api/pesanan/1` menampilkan `app siap` lalu data pesanan.

## Peralatan lab

Container adalah kotak terpisah tempat satu program berjalan lengkap dengan kebutuhannya.

| Container | Peran |
|---|---|
| `app1` | server aplikasi toko |
| `app2` | salinan kedua aplikasi, baru dinyalakan di Break-it |
| `web` | Nginx, si perantara |
| `redis` | papan pengumuman bersama antar server (dibahas di K5) |

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di atas |
| 3 Loop konsep | `k1-polling.md`, `k2-sse.md`, `k3-websocket.md`, `k4-proxy-heartbeat.md`, `k5-fan-out.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

Sesudah modul selesai: `docker compose --profile dua down -v` di folder lab. TODO(verify): perintah
pembersihan ini belum dijalankan saat modul disusun.

## Catatan mentor
TODO(mentor): cerita insiden nyata tentang layar yang tidak ikut berubah.

## Rujukan
- HTML Living Standard, Server-sent events: https://html.spec.whatwg.org/multipage/server-sent-events.html
- RFC 6455, The WebSocket Protocol: https://www.rfc-editor.org/rfc/rfc6455
- Nginx, WebSocket proxying: https://nginx.org/en/docs/http/websocket.html
- Spring Framework, WebSockets: https://docs.spring.io/spring-framework/reference/web/websocket.html
