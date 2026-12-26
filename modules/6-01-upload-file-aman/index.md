---
id: 6-01
title: Upload File yang Aman
summary: Membuat endpoint upload dan download yang membatasi ukuran, mengenali tipe dari isi berkas, menyimpan dengan nama buatan server di luar web root, dan mengirim balik dengan header yang aman, lalu menyusun matriks ancamannya.
track: 6
level: W
env: any
est_time: 270m
prereqs: [4-07]
status: draft
---

# Upload File yang Aman

Folder modul: `modules/6-01-upload-file-aman/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan `python3`. Windows:
pakai WSL2. Modul ini **tidak memakai database**; berkas disimpan di folder proyek. Aplikasi lab
membuka port `58610`. Unduhan Maven pertama bisa makan beberapa menit.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
solusi lab dan Break-it sebelum ia mencoba. Koreksi terhadap slide: (1) cek `getSize()` 5 MB di
controller tidak pernah tercapai, karena batas multipart bawaan menolak lebih dulu (K1).
(2) `getOriginalFilename()` diteruskan ke penyimpanan tanpa diperiksa (K3). (3) "Magic bytes"
hanya memeriksa awal berkas, bukan jaminan berkas aman (K2). (4) Object storage (S3, MinIO) di luar
cakupan; yang diajarkan adalah disk **di luar web root**, dan prinsip streaming-nya sama.
`TODO(mentor)`: cerita insiden nyata (upload yang berujung eksekusi atau disk penuh).

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/6-01-upload-file-aman/aset
mkdir -p ~/labs/spring/6-01 && cd ~/labs/spring/6-01
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=berkas -d packageName=lab.idp.berkas -d dependencies=web -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/berkas/BerkasApplicationTests.java
sed -i.bak "/<dependencies>/r $A/tika.xml" pom.xml && rm pom.xml.bak
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=berkas
spring.main.banner-mode=off
server.port=${APP_PORT:58610}
app.data-dir=data
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
`sed` menyisipkan Apache Tika (pendeteksi tipe berkas) ke `pom.xml`. Versinya ada di `aset/tika.xml`
karena Spring Boot tidak mengaturnya. Variabel dan fungsi bantu, **ketik ulang di tiap terminal
baru** (`REPO` juga):
```
cd ~/labs/spring/6-01
export A=$REPO/modules/6-01-upload-file-aman/aset
export APP_PORT=58610
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  java -Xmx${HEAP:-256m} -cp "target/classes:$(cat cp.txt)" lab.idp.berkas.BerkasApplication "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    curl -s -o /dev/null localhost:$APP_PORT && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
```
`HEAP=64m nyala` menjalankan aplikasi dengan heap kecil (dipakai di K4). Cek cepat:
`nyala && api /` menjawab `status 404` (belum ada endpoint), lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-multipart-dan-batas.md`, `k2-deteksi-tipe.md`, `k3-path-traversal.md`, `k4-streaming-dan-unduh.md`, `k5-matriks-ancaman.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Sebuah aplikasi menerima "foto KTP". Seseorang mengirim halaman HTML bernama `ktp.png`. Orang lain
mengirim berkas 2 GB. Yang ketiga memberi nama `../../application.properties`. Semua itu input dari
luar: nama, tipe, ukuran, dan isi ditentukan pengirim, bukan kamu.

**Pertanyaan pemantik:** dari semua hal yang dikirim klien saat upload, mana yang boleh kamu
percaya?

## Gambaran besar

```
  klien ─multipart─► batas ukuran ─► nama diperiksa ─► tipe dari ISI ─► simpan nama UUID
                       (K1)             (K3)              (K2)          di luar web root (K3, K4)
  klien ◄─ header aman: attachment, nosniff, Content-Type buatan server ── stream (K4)
  semua lapisan dirangkum jadi matriks ancaman (K5 [S])
```

## Catatan mentor
TODO(mentor): cerita insiden nyata seputar upload.

## Rujukan
- OWASP "File Upload Cheat Sheet". TODO(verify): URL
- RFC 7578, multipart/form-data: https://www.rfc-editor.org/rfc/rfc7578
- RFC 6266, header `Content-Disposition`: https://www.rfc-editor.org/rfc/rfc6266
- Apache Tika, "Content Detection". TODO(verify): URL
