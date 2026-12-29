---
id: 8-03
title: "REST, RPC, dan GraphQL"
summary: Membaca data pesanan yang sama lewat REST, gRPC, dan GraphQL, membandingkan payload dan jumlah panggilan, lalu memutuskan gaya yang tepat untuk tiap kebutuhan.
track: 8
level: W
env: any
est_time: 270m
prereqs: [8-01]
status: draft
---

# REST, RPC, dan GraphQL

Folder modul: `modules/8-03-rest-rpc-graphql/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Anda memerlukan JDK, `curl`, `unzip`, `base64`, dan `bash`. Windows: gunakan
WSL2. Tidak perlu Docker: database memakai H2 di memori. Aplikasi memakai port `58830` (HTTP) dan
`58831` (gRPC), hanya di `127.0.0.1`.

**Pembaca:** mahasiswa semester 2 (`protocol/audience.md`). Jelaskan dulu baru bertanya, satu gagasan per
pesan, maksimal 3 istilah baru per pesan.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

**Catatan untuk agen:** blok kode ditulis menjorok. Sajikan tanpa indentasi saat mentee menyalin.
Jangan membuka solusi lab dan isi sabotase Break-it sebelum ia mencoba.

## Persiapan (sekali saja, sebelum K1)

Jelaskan dulu, baru minta mentee menyalin. Kita akan menyalakan sebuah **server** (program yang menunggu
permintaan dan menjawabnya) di komputer mentee sendiri.

| Kata di perintah | Artinya |
|---|---|
| terminal | jendela tempat mengetik perintah |
| JDK, `java` | perangkat untuk membangun dan menjalankan program Java |
| `curl` | mengirim permintaan ke server dari terminal |
| `export X=...` | menyimpan nilai bernama `X`, dipakai lagi sebagai `$X` |
| `mkdir`, `cd`, `cp`, `rm` | membuat folder, pindah folder, menyalin, menghapus berkas |

Blok di bawah melakukan empat hal: (1) mengingat letak repo mentoring (`REPO`), (2) membuat folder kerja,
(3) mengunduh kerangka proyek Spring (kerangka siap pakai untuk server Java) dari `start.spring.io`,
(4) menyalin berkas yang sudah disediakan. **Build**, yaitu menyusun kode menjadi program yang bisa
dijalankan, pada kali pertama mengunduh banyak pustaka pendukung. Perlu internet dan beberapa menit.

```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/8-03-rest-rpc-graphql/aset
mkdir -p ~/labs/track8/8-03 && cd ~/labs/track8/8-03
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=pesanan -d packageName=lab.idp.pesanan -d dependencies=web,graphql,jdbc,h2,spring-grpc-server -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/pesanan/PesananApplicationTests.java
mkdir -p src/main/proto src/main/resources/graphql
cp $A/java/Data.java $A/java/RestPesanan.java src/main/java/lab/idp/pesanan/
cp $A/resources/* src/main/resources/
cp $A/kosong.proto src/main/proto/pesanan.proto
```

**Fungsi bantu** adalah perintah singkat buatan sendiri supaya tidak mengetik panjang berulang-ulang.
Mentee cukup menyalinnya; isinya tidak perlu dipahami sekarang.

| Perintah | Gunanya |
|---|---|
| `mulai` / `mati` | build lalu menyalakan server / mematikannya |
| `gql '...'` | mengirim permintaan GraphQL (K3) |
| `rpc` | mengirim permintaan gRPC (K2) |
| `klien <folder>` | menjalankan program klien gRPC kecil (K2) |
| `ukur` | mengukur ukuran, waktu, dan jumlah perintah database (Break-it) |

**Ketik ulang di tiap terminal baru** (`REPO` juga):

```
cd ~/labs/track8/8-03
export A=$REPO/modules/8-03-rest-rpc-graphql/aset
B=http://127.0.0.1:58830
LAYAR='{ pesananPelanggan(pelangganId: 1) { id status total pelanggan { nama } item { qty produk { nama } } } }'
mati() { [ -f app.pid ] && kill "$(cat app.pid)" 2>/dev/null; rm -f app.pid; sleep 2; }
mulai() {
  mati; ./mvnw -q -DskipTests clean package || return 1
  : > app.log
  java -Xmx256m -jar target/pesanan-0.0.1-SNAPSHOT.jar "$@" > app.log 2>&1 &
  echo $! > app.pid
  for i in $(seq 90); do
    grep -q 'Started ' app.log && { echo "app siap"; return 0; }
    grep -qE 'FAILED TO START|Application run failed' app.log && break
    sleep 1
  done
  echo "app belum siap, lihat app.log"; return 1
}
gql() { curl -s -H 'content-type: application/json' -d "{\"query\":\"$1\"}" $B/graphql; echo; }
rpc() {
  printf '\0\0\0\0\2\010\001' | curl -s --http2-prior-knowledge -H 'content-type: application/grpc' \
    -H 'te: trailers' --data-binary @- "$@" http://127.0.0.1:58831/lab.idp.pesanan.PesananService/DaftarPesanan
}
ukur() {
  n0=$(grep -c ' SQL ' app.log)
  curl -s -o layar.json -H 'content-type: application/json' -d "{\"query\":\"$LAYAR\"}" \
    -w 'byte=%{size_download} detik=%{time_total}\n' $B/graphql
  sleep 1; echo "sql=$(( $(grep -c ' SQL ' app.log) - n0 ))"
}
klien() { java -Xmx64m -cp "$1:$(cat cp.txt)" lab.idp.pesanan.KlienGrpc; }
```

Cek cepat: `mulai && curl -s $B/api/pelanggan/1` menampilkan `app siap` lalu JSON pelanggan.
Sesudah sesi selesai, jalankan `mati`.

## Peralatan lab

| Bagian | Peran |
|---|---|
| `Data.java` | mengambil data toko; dipakai bersama oleh ketiga gaya |
| `RestPesanan.java` | API gaya REST yang sudah jadi |
| `app.log` | catatan kerja server; tiap perintah ke database ditulis sebagai baris `SQL ...` |
| `app.pid` | nomor pengenal proses server, dipakai `mati` |

**Database** adalah program penyimpan data berbentuk tabel; **SQL** adalah bahasa untuk memintanya. Di lab,
database hidup di dalam server dan isinya kembali ke awal tiap server dinyalakan ulang. Tiap perintah SQL
diberi jeda 5 milidetik untuk meniru database di komputer lain.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-batas-rest.md`, `k2-grpc-proto.md`, `k3-graphql.md`, `k4-memilih.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Anda memesan makanan untuk teman satu kelompok lewat sebuah aplikasi, lalu membuka layar "Pesanan saya".
Layar itu harus menampilkan status, total harga, nama Anda, dan nama tiap makanan. Di Wi-Fi kampus layar
muncul cepat. Di perjalanan pulang, Anda menunggu lama. Ternyata aplikasi itu bertanya berkali-kali,
seperti bolak-balik ke beberapa loket hanya untuk mengisi satu lembar.

**Pertanyaan pemantik** (tidak ada jawaban salah): kalau Anda petugas loket, apakah Anda lebih suka
menyiapkan lembar yang sudah jadi, atau membiarkan penanya memilih sendiri isinya? Mengapa?

## Gambaran besar

Tiga cara sebuah aplikasi meminta data. Istilahnya dijelaskan satu per satu nanti.

```text
 REST     "berikan benda di alamat ini"               server yang menentukan isinya
 gRPC     "jalankan fungsi ini dengan masukan ini"    isinya mengikuti kontrak tertulis
 GraphQL  "berikan field ini dan itu saja"            klien yang memilih isinya
                  semuanya membaca data toko yang sama
```

## Catatan mentor
TODO(mentor): cerita nyata memilih gaya API, termasuk keputusan yang kemudian disesali.

## Rujukan
- RFC 9110, HTTP Semantics: https://www.rfc-editor.org/rfc/rfc9110
- gRPC, Core concepts: https://grpc.io/docs/what-is-grpc/core-concepts/
- Protocol Buffers, proto3: https://protobuf.dev/programming-guides/proto3/
- GraphQL, spesifikasi: https://spec.graphql.org/
- Spring Boot, gRPC: https://docs.spring.io/spring-boot/reference/io/grpc.html
- Spring for GraphQL: https://docs.spring.io/spring-graphql/reference/
