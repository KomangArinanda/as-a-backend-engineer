---
id: 6-03
title: "Keamanan JWT Stateless"
summary: Mengamankan API order dengan Spring Security dan resource server JWT, memverifikasi signature dan klaim, memeriksa peran dan kepemilikan data, menjawab 401 dan 403 berbentuk Problem Details, lalu meninjau filter yang cacat.
track: 6
level: W
env: any
est_time: 270m
prereqs: [4-07]
status: draft
---

# Keamanan JWT Stateless

Folder modul: `modules/6-03-keamanan-jwt/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, `openssl`, dan `bash`.
Windows: pakai WSL2. Tanpa database dan tanpa Docker: order disimpan di memori dan kembali ke
data awal tiap restart. Aplikasi lab membuka port `58630`. Unduhan Maven pertama bisa makan
beberapa menit.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
solusi lab, temuan tinjauan, dan Break-it sebelum ia mencoba. Perbedaan dari slide: (1) slide
menulis `OncePerRequestFilter` sendiri; modul ini mengajarkan resource server bawaan sebagai
pilihan utama, dan filter manual sebagai pembanding (K3). (2) Slide hanya memeriksa `exp` dan
signature; di sini juga algoritma, `iss`, `aud`, dan kepemilikan data.
`TODO(mentor)`: cerita insiden nyata.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/6-03-keamanan-jwt/aset
mkdir -p ~/labs/spring/6-03 && cd ~/labs/spring/6-03
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,security,oauth2-resource-server,validation -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/toko/TokoApplicationTests.java
cp -R $A/awal/. src/main/java/lab/idp/toko/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=toko
spring.main.banner-mode=off
server.port=${APP_PORT:58630}

app.jwt.secret=${JWT_SECRET}
app.jwt.issuer=https://auth.lab.idp
app.jwt.audience=toko-api
EOF
openssl rand -hex 32 > .jwt-secret && chmod 600 .jwt-secret
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):
```
cd ~/labs/spring/6-03
export A=$REPO/modules/6-03-keamanan-jwt/aset
export APP_PORT=58630
export JWT_SECRET=$(cat .jwt-secret)
J='Content-Type: application/json'
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  : > app.log
  java -Xmx384m -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    grep -q 'Started TokoApplication' app.log && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
token() { sh $A/token.sh "$@"; }
pakai() { echo "Authorization: Bearer $1"; }
```
`token <customerId> [USER|ADMIN]` meniru auth server. `.jwt-secret` adalah rahasia: jangan
di-commit. Cek cepat: `nyala && api /api/v1/katalog` menjawab `status 401` (belum ada aturan
keamanan), lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-filter-chain.md`, `k2-verifikasi-jwt.md`, `k3-resource-server.md`, `k4-otorisasi.md`, `k5-401-403.md`, `k6-logout-cors-csrf.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

API order bisa dipanggil siapa saja: orang bisa membaca order pelanggan lain, membuat order atas
nama orang lain, dan menghapusnya. (Di proyek awal latihan, starter security sudah terpasang, jadi
semua jalur menjawab `401`. Itu penolakan buta, bukan keamanan yang benar: katalog publik pun
ikut tertutup. Tugasmu membangun aturan yang membedakan publik, pemilik, dan admin.)

**Pertanyaan pemantik:** kalau server tidak menyimpan sesi, apa yang membuatnya boleh percaya
bahwa pemanggil ini benar si A, dan apakah "benar si A" sudah cukup untuk memberi data?

## Gambaran besar

```
  request + Bearer token
     │
     ▼  SecurityFilterChain (K1)
     ├─ baca dan verifikasi token (K2, K3) ── gagal ──► 401 (K5)
     ├─ aturan URL ── tidak berhak ──► 403
     ▼
  controller: @PreAuthorize (peran) ──► data milik siapa? (K4)
```

## Catatan mentor
TODO(mentor): cerita insiden nyata (data pelanggan lain terbaca lewat ganti id di URL).

## Rujukan
- RFC 7519 (JWT): https://www.rfc-editor.org/rfc/rfc7519
- RFC 8725 (praktik terbaik JWT): https://www.rfc-editor.org/rfc/rfc8725
- RFC 6750 (Bearer token): https://www.rfc-editor.org/rfc/rfc6750
- Dokumentasi Spring Security, "OAuth 2.0 Resource Server". TODO(verify): URL
