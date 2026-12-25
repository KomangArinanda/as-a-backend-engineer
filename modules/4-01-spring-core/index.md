---
id: 4-01
title: Spring Core: IoC, Dependency Injection, Bean, Lifecycle, dan Auto-Configuration
summary: Memahami apa yang dikerjakan container Spring (membuat objek, menyambung dependensi, mengatur siklus hidup), memakai constructor injection, memilih di antara beberapa implementasi, mewaspadai bean singleton, membaca cara Boot menyusun aplikasi lewat auto-configuration, dan membaca pesan gagal-start yang paling umum.
track: 4
level: W
env: any
est_time: 270m
prereqs: [1-01, 2-02, 2-05]
status: draft
---

# Spring Core: IoC, Dependency Injection, Bean, Lifecycle, dan Auto-Configuration

Folder modul: `modules/4-01-spring-core/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, dan `unzip`. Windows:
pakai WSL2. Modul ini **tidak** butuh database dan tidak memakai Docker. Unduhan
Maven pertama bisa makan beberapa menit, jadi mulai dari Persiapan selagi kita ngobrol.
Dari 2-02 K7 kamu sudah tahu anotasi, reflection, dan proxy. Dari 2-05 kamu sudah
kenal Strategy, Factory, dan Singleton. Modul ini mempertemukan semuanya:
**container Spring itu Factory + Singleton yang membaca anotasi lewat reflection.**
REST baru diajarkan di 4-06. Di sini controller hanya satu `GET` minimal supaya kamu
melihat server tertanam hidup.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin,
sajikan tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom
pertama). Mentee belum pernah memakai Spring. Konsep 1 sampai 5 memakai konstruktor
eksplisit, Lombok baru di K6. Jangan membocorkan solusi acuan lab sebelum ia mencoba.
Banyak tutorial dan slide memakai seri Spring Boot lama (starter `web`, `ObjectMapper`
Jackson 2, anotasi test lama). Di versi referensi: starter-nya `spring-boot-starter-webmvc`
dan Jackson 3 (`tools.jackson`). Ajarkan yang ada di modul ini.
`TODO(mentor)`: kuis penempatan singkat (apa itu interface, apa itu `final`).

## Persiapan (sekali saja, sebelum K1)

Isi dua variabel dari tabel "Versi referensi" di `README.MD`, lalu buat project dari
Spring Initializr (ingat 1-01). Pilihan `web` diterjemahkan Initializr ke starter yang benar.
```
mkdir -p ~/labs/spring/4-01 && cd ~/labs/spring/4-01
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=notifikasi -d packageName=lab.idp.notifikasi -d dependencies=web -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm -r src/test
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
tr ':' '\n' < cp.txt | wc -l
```
Hasil: tanpa `BUILD FAILURE`, lalu satu angka di atas 30 (jumlah jar di classpath).
Kita hapus `src/test` karena testing ada di Track 5. Latihan K1 sampai K3, K5, dan K6
memakai kelas `main` biasa di package `lab.idp.latihan` (sengaja **di luar**
`lab.idp.notifikasi`, nanti kamu tahu alasannya). Definisikan jalan pintas `jl`
(ketik ulang di tiap terminal baru), dan ulangi `./mvnw -q -DskipTests compile` setiap
kali mengubah kode:
```
jl() { java -cp "target/classes:$(cat cp.txt)" "$@"; }
```
Aplikasi sungguhan (K4 dan lab) jalan di port `58010` supaya tidak bentrok dengan
program lain di mesinmu. Hentikan dengan `kill <PID>` yang kamu catat sendiri.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-ioc-dan-di.md`, `k2-bean-dan-context.md`, `k3-scope-dan-lifecycle.md`, `k4-spring-boot.md`, `k5-gagal-start.md`, `k6-lombok.md` ([S]) |
| 4 Tugas mandiri | `lab.md` (Lab 4.11 di slide, diperluas) |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim menulis layanan notifikasi. Awalnya tiga kelas dirangkai dengan `new`. Lalu kelas
pertama butuh satu parameter baru, dan 14 tempat yang memanggil `new` ikut rusak. Di tes,
mengganti pengirim email dengan versi palsu berarti mengubah kode produksi. Seminggu
kemudian, setelah rilis, dua masalah muncul sekaligus: data pengguna kadang tertukar antar
request (tidak pernah terjadi di laptop), dan aplikasi kadang gagal start dengan pesan
`APPLICATION FAILED TO START` yang panjang, yang tidak ada yang membacanya sampai habis.

Ketiganya punya akar yang sama: kita tidak paham **siapa yang membuat objek, siapa yang
menyambungnya, dan berapa lama ia hidup**.

**Pertanyaan pemantik:** kalau kamu tidak pernah menulis `new LayananNotifikasi(...)`,
siapa yang menulisnya, dan apa yang terjadi kalau objek itu dipakai seribu request
sekaligus?

## Gambaran besar

```
  new manual vs container yang menyambung, constructor injection   ← K1
      ▼
  bean, ApplicationContext, scan, @Bean, memilih implementasi      ← K2
      ▼
  singleton bawaan, prototype, @PostConstruct, proxy CGLIB         ← K3
      ▼
  @SpringBootApplication, starter, auto-configuration, server      ← K4
      ▼
  membaca APPLICATION FAILED TO START dan memperbaikinya benar     ← K5  (Lab 4.11)
      ▼
  Lombok: kode yang ditulis compiler, bukan reflection [S]         ← K6
```

**Container** Spring adalah program kecil di dalam aplikasimu. Saat start ia
memindai kelas yang berlabel (`@Service` dan teman-temannya, lewat reflection, ingat 2-02 K7),
mencatat satu "resep" per kelas, lalu membuat objeknya (Factory) dan menyimpan satu
salinan untuk dibagi ke semua (Singleton, ingat 2-05 K4). Objek yang dikelola container
disebut **bean**. Spring Boot menambah satu hal: ia menebak bean apa yang kamu butuhkan
dari library di classpath (**auto-configuration**), dan menyalakan server tertanam.

## Catatan mentor
TODO(mentor): cerita insiden nyata (data pengguna tertukar di produksi, atau aplikasi
yang gagal start setelah file dipindah saat refactor).

## Rujukan
- Dokumentasi Spring Framework: bab "The IoC Container" (Dependency Injection, Bean
  Scopes, Customizing the Nature of a Bean). TODO(verify): URL
- Dokumentasi Spring Boot: "Auto-configuration", "Troubleshoot Auto-configuration",
  dan "Graceful Shutdown". TODO(verify): URL
- Dokumentasi Project Lombok: `@RequiredArgsConstructor`, `@Slf4j`. TODO(verify): URL
