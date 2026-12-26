---
id: 5-03
title: Unit Test Controller: Slice Web, MockMvc, Validasi, dan Error Handling
summary: Menguji kontrak HTTP sebuah controller (routing, JSON, validasi, status code, ProblemDetail) dengan slice web dan MockMvc, memakai service palsu lewat MockitoBean, tanpa menyalakan seluruh aplikasi.
track: 5
level: W
env: any
est_time: 270m
prereqs: [5-01, 4-06]
status: draft
---

# Unit Test Controller: Slice Web, MockMvc, Validasi, dan Error Handling

Folder modul: `modules/5-03-unit-test-controller/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, dan `unzip`. Windows: pakai
WSL2. Modul ini **tidak** butuh database dan tidak memakai Docker. Satu kali kamu menyalakan
aplikasi sungguhan di port `58530` untuk melihat kontraknya. Unduhan Maven pertama bisa
makan beberapa menit. Dari 5-01 kamu sudah punya JUnit, AssertJ, dan Given/When/Then. Dari
4-06 dan 4-07 kamu kenal controller, DTO, validasi, dan `ProblemDetail`. Kalau 4-06 belum
kamu kerjakan, tidak apa-apa: aplikasi lengkapnya kami sediakan di `aset/app/`.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan
tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Tes
yang menjadi target belajar ditulis mentee sendiri. Jangan membocorkan `OrderControllerTest`
acuan sebelum ia mencoba. Banyak tutorial memakai paket dan anotasi lama (`@MockBean`,
paket `org.springframework.boot.test.autoconfigure.web.servlet`). Di versi referensi
keduanya **tidak ada** dan compile gagal. Yang benar ada di K1 dan K4. Jangan menyebut versi
library: Boot yang mengelolanya.

## Persiapan (sekali saja, sebelum K1)

Isi tiga variabel (dua dari tabel "Versi referensi" di `README.MD`), buat project, lalu
salin aplikasi contoh. `REPO` adalah folder repo mentoring ini.
```
mkdir -p ~/labs/spring/5-03 && cd ~/labs/spring/5-03
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export REPO=<folder repo mentoring ini>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,validation -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm -r src/test
mkdir -p src/test/java/lab/idp/toko
cp $REPO/modules/5-03-unit-test-controller/aset/app/*.java src/main/java/lab/idp/toko/
./mvnw -q -DskipTests compile; echo "kode keluar: $?"
```
Hasil: `kode keluar: 0`. Buka `pom.xml`: Initializr menambah **dua starter test**,
`spring-boot-starter-webmvc-test` (slice web) dan `spring-boot-starter-validation-test`,
selain starter test dasar. Tanpa starter test web, anotasi slice di K1 tidak ketemu.

**Kenal aplikasinya dulu.** Di terminal kedua, nyalakan aplikasi dan coba tiga permintaan.
`PAYMENT_URL` wajib diisi: `PaymentClient` menolak start tanpa itu (dipakai di Break-it).
```
PAYMENT_URL=http://localhost:9 ./mvnw -q spring-boot:run -Dspring-boot.run.arguments=--server.port=58530
```
```
curl -si -X POST localhost:58530/orders -H 'Content-Type: application/json' -d '{"customerId":7,"items":[{"sku":"A1","jumlah":2,"harga":25000.50}]}'
curl -si localhost:58530/orders/999
curl -si -X POST localhost:58530/orders -H 'Content-Type: application/json' -d '{"customerId":-1,"items":[]}'
```
Kurang lebih: `201` dengan `Location: /orders/101`, lalu `404` dengan
`Content-Type: application/problem+json`, lalu `400` dengan daftar `errors`. Hentikan
aplikasi dengan Ctrl+C. Itulah **kontrak** yang akan kamu kunci dengan tes.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-slice-test.md`, `k2-mockmvc.md`, `k3-kontrak-http.md`, `k4-mock-service.md`, `k5-serialisasi-dan-keamanan.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim punya unit test service yang rapi dan semuanya hijau. Rilis berjalan, lalu aplikasi
mobile rusak. Seorang developer mengganti nama field `total` menjadi `totalHarga` di DTO
respons. Di endpoint lain, pesanan yang tidak ada mengembalikan `200` dengan body
kosong, bukan `404`. Tidak ada satu pun tes yang gagal, karena semua tes memanggil
service langsung dan tidak pernah melihat JSON atau status HTTP.

Yang rusak bukan logika bisnis. Yang rusak adalah **kontrak HTTP**. Tes untuk kontrak
itu harus menjalankan routing, serialisasi, validasi, dan error handler yang sungguhan.
Tetapi ia tidak perlu database, dan tidak perlu seluruh aplikasi.

**Pertanyaan pemantik:** kalau kamu hanya ingin tahu apakah `GET /orders/999` menjawab
`404` dengan bentuk error yang dijanjikan, berapa banyak bagian aplikasi yang
benar-benar kamu butuhkan?

## Gambaran besar

```
  slice test: bagian mana yang dimuat, bagian mana tidak      ← K1
      ▼
  MockMvc: request palsu masuk, respons nyata keluar          ← K2
      ▼
  kontrak: 201+Location, 400 per field, 404, 409, ProblemDetail ← K3  (lab)
      ▼
  service palsu (MockitoBean): memicu exception domain         ← K4
      ▼
  serialisasi dan keamanan: field internal, uang, tanggal [S]  ← K5
```

Level ini berada di baris kedua peta level di 5-01: yang **nyata** adalah routing, JSON,
validasi, dan `@RestControllerAdvice`. Yang **di-mock** adalah service. Ia menjawab
"kontrak HTTP benar?". Ia tidak menjawab "diskon dihitung benar?" (unit service, 5-02)
dan tidak menjawab "query benar?" (slice repository, 5-04).

## Catatan mentor
TODO(mentor): cerita insiden nyata (kontrak API berubah diam-diam dan merusak klien,
atau pesan error internal yang bocor ke pengguna).

## Rujukan
- Dokumentasi Spring Boot: bab "Testing", bagian "Auto-configured Spring MVC Tests".
  TODO(verify): URL
- Dokumentasi Spring Framework: "MockMvc" dan "MockMvcTester". TODO(verify): URL
- RFC 9457 (Problem Details for HTTP APIs). TODO(verify): URL
