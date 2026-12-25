---
id: 4-02
title: Konfigurasi Spring Boot: Properti, Profile, ConfigurationProperties, dan Secret
summary: Mengatur perilaku aplikasi tanpa mengubah kode, memahami urutan prioritas sumber konfigurasi, memakai profile per lingkungan, mengikat konfigurasi ke kelas bertipe yang divalidasi supaya salah konfigurasi membuat aplikasi gagal start (fail-fast), dan mengelola secret dengan aman.
track: 4
level: W
env: any
est_time: 240m
prereqs: [4-01]
status: draft
---

# Konfigurasi Spring Boot: Properti, Profile, ConfigurationProperties, dan Secret

Folder modul: `modules/4-02-konfigurasi/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan `git`. Windows:
pakai WSL2. Modul ini **tidak** butuh database. Docker hanya dipakai satu kali di K4
(`docker compose config`, tidak menjalankan container) dan boleh dilewati. Unduhan Maven
pertama bisa makan beberapa menit, jadi mulai dari Persiapan selagi kita ngobrol. Dari 4-01
kamu sudah tahu container, bean, dan cara membaca `APPLICATION FAILED TO START`. Modul ini
memakai semuanya: **konfigurasi yang salah harus membuat aplikasi gagal start dengan pesan
yang jelas, bukan jalan terus dengan nilai yang keliru.**

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin,
sajikan tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom
pertama). Jangan membocorkan solusi acuan lab sebelum ia mencoba. Koreksi terhadap slide
dan tutorial lama, semuanya sudah dijalankan pada versi referensi: (1) slide menulis
`@Configuration` bersama `@ConfigurationProperties`: tidak lazim, dan tidak bisa dipakai
untuk `record` (K3). (2) Slide menulis `api-key: "${PAYMENT_API_KEY}"`: kalau variabelnya
tidak ada, aplikasi **tidak** gagal, nilainya jadi teks `${PAYMENT_API_KEY}` yang lolos
`@NotBlank` (K3). Pakai `${PAYMENT_API_KEY:}`. (3) Slide menyebut Kubernetes Secret; di
repo ini deploy-nya Docker Compose (K4). (4) Tanpa starter validation, `@Validated`
tidak melakukan apa pun dan tidak ada peringatan (K3). `TODO(mentor)`: kuis penempatan
singkat (apa itu record, apa itu variabel lingkungan).

## Persiapan (sekali saja, sebelum K1)

Isi dua variabel dari tabel "Versi referensi" di `README.MD`. Starter `web` dan
`validation` diterjemahkan Initializr ke nama yang benar. Kita pakai YAML, jadi
`application.properties` bawaan Initializr dihapus.
```
mkdir -p ~/labs/spring/4-02 && cd ~/labs/spring/4-02
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=gerbang -d packageName=lab.idp.gerbang -d dependencies=web,validation -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm -r src/test src/main/resources/application.properties
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
tr ':' '\n' < cp.txt | wc -l
```
Hasil: tanpa `BUILD FAILURE`, lalu satu angka di atas 40 (jumlah jar di classpath).
Folder ini kita jadikan repo Git sendiri (dipakai K4 dan Break-it). Berkas hasil build
dan log tidak boleh ikut:
```
printf 'cp.txt\n*.log\n*.pid\n' >> .gitignore
git init -q && git config user.name lab && git config user.email lab@example.com
git add -A 2>/dev/null && git commit -qm "kerangka" && git log --oneline
```
Hasil: satu baris, `kerangka`. Lalu definisikan dua jalan pintas (ketik ulang di tiap
terminal baru). `REPO` adalah folder clone repo mentoring ini:
```
jl() { java -cp "target/classes:$(cat cp.txt)" "$@"; }
export REPO=<folder repo mentoring ini>
```
Latihan K1 sampai K5 memakai kelas `main` biasa di package `lab.idp.latihan` (di luar
`lab.idp.gerbang`, seperti di 4-01). Ulangi `./mvnw -q -DskipTests compile` setiap kali
mengubah kode atau berkas di `src/main/resources`. Aplikasi sungguhan (lab) jalan di port
`58020`. Hentikan dengan `kill <PID>` yang kamu catat sendiri.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-sumber-dan-prioritas.md`, `k2-profile.md`, `k3-configuration-properties.md`, `k4-secret.md`, `k5-logging.md` ([S]) |
| 4 Tugas mandiri | `lab.md` (Lab 4.12 di slide, diperluas) |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Layanan `gerbang` meneruskan pembayaran ke gateway pihak ketiga. Awalnya alamat gateway
dan API key ditulis langsung di kode. Lalu tiga hal terjadi dalam satu bulan. Rilis ke
produksi lupa mengganti alamat, dan transaksi uji masuk ke gateway staging tanpa satu pun
error. Seorang rekan menaruh API key produksi di `application-prod.yml` supaya cepat jalan,
lalu menghapusnya di commit berikutnya. Dan nama properti yang salah satu huruf
(`base-ur`) membuat sebuah klien memakai alamat bawaan yang ternyata alamat staging.

Ketiganya punya akar yang sama: **nilai yang berbeda per lingkungan diperlakukan seperti
kode, bukan seperti data yang harus divalidasi dan dilindungi.**

**Pertanyaan pemantik:** kalau kode yang sama berjalan di laptop, staging, dan produksi,
di mana nilai yang berbeda itu hidup, siapa yang menang kalau ada dua nilai untuk satu
kunci, dan apa yang seharusnya terjadi kalau nilainya salah atau hilang?

## Gambaran besar

```
  application.yml, env var, argumen: siapa yang menang        ← K1
      ▼
  application-<profile>.yml: override per lingkungan          ← K2
      ▼
  record + @ConfigurationProperties + @Validated: fail-fast   ← K3  (Lab 4.12)
      ▼
  secret: env var, .gitignore, tidak di log, rotasi           ← K4
      ▼
  logging.level, pola log, SLF4J [S]                          ← K5
```

Spring membangun **`Environment`**: tumpukan **property source** yang disusun menurut
prioritas. Satu kunci (`app.payment-gateway.base-url`) bisa ada di beberapa sumber,
dan sumber berprioritas tertinggi yang menang. **Profile** menambah berkas konfigurasi
per lingkungan di atas berkas dasar. **`@ConfigurationProperties`** mengikat sekelompok
kunci ke satu kelas bertipe, lalu **Bean Validation** memeriksanya saat start. Kalau
salah, start berhenti dengan laporan yang kamu kenal dari 4-01 K5.

## Catatan mentor
TODO(mentor): cerita insiden nyata (rilis memakai URL staging di produksi, atau secret
yang ter-commit dan baru ketahuan berbulan-bulan kemudian).

## Rujukan
- Dokumentasi Spring Boot: bab "Externalized Configuration" (urutan property source,
  profile, `@ConfigurationProperties`, validasi) dan "Logging". TODO(verify): URL
- Dokumentasi Hibernate Validator: daftar constraint bawaan (`@URL`, `@NotBlank`). TODO(verify): URL
- Dokumentasi Docker Compose: "Interpolation" dan "Use an env file". TODO(verify): URL
