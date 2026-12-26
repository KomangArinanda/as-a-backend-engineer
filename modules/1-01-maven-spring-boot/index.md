---
id: 1-01
title: Maven dan Perannya di Project Spring Boot
summary: Memahami Maven dan perannya di project Spring Boot: pom, dependency, parent dan starter, build lifecycle, lalu menjalankan executable jar di VPS.
track: 1
level: W
env: any
est_time: 180m
prereqs: []
status: draft
---

# Maven dan Perannya di Project Spring Boot

Folder modul: `modules/1-01-maven-spring-boot/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Modul ini bisa dikerjakan di laptop (macOS, Linux,
Windows lewat WSL2) atau di VPS. Perintah yang berbeda per OS diberi variasi.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-maven-dan-pom.md`, `k2-dependency.md`, `k3-parent-starter-plugin.md`, `k4-lifecycle.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` (skrip sabotase di `aset/`) |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Seorang teman memberimu folder project Spring Boot. Di laptopnya aplikasi
jalan. Di VPS-mu, ia meminta library yang tidak kamu punya, dan hasil build-nya
berbeda dari yang ia tunjukkan. Lalu atasanmu bilang: "Kirim satu file yang
bisa langsung dijalankan di server."

**Pertanyaan pemantik:** dari mana sebuah project tahu library apa yang ia
butuhkan, dan siapa yang mengubah kumpulan kode itu menjadi satu file
yang bisa dijalankan?

## Gambaran besar

```
  pom.xml ─────────► Maven ─────────► target/catalog-service-*.jar
  (resep)           (koki otomatis)   (satu file siap jalan)
     │                 │  ▲
     │ parent          │  └── unduh library (sekali, lalu disimpan)
     ▼                 ▼
 spring-boot-       ~/.m2/repository ◄──── Maven Central
 starter-parent     (gudang lokal)         (toko library publik)
 (versi + aturan
  default yang sudah cocok)
```

Di modul ini kamu membangun `catalog-service`, service yang akan tumbuh sampai
akhir program. Maven adalah **alat build dan pengelola dependency**. Spring
Boot adalah **framework** yang berjalan saat aplikasi hidup. Keduanya bertemu
di `pom.xml`: parent dan starter menentukan *apa* dan *versi berapa*, plugin
Boot menentukan *bagaimana jadi satu file executable*. Kamu akan membuktikan
tiap bagian ini sendiri di VPS.

> Aplikasi hanya diakses dari mesin itu sendiri (`localhost`) selama modul ini.
> Jika memakai VPS, jangan membuka port aplikasi di firewall provider.

## Catatan mentor
TODO(mentor): cerita insiden nyata (mis. "jalan di laptop, gagal di server"
karena versi Maven atau Java berbeda), jebakan `-DskipTests` di CI.

## Rujukan
- Maven: Introduction to the Build Lifecycle, Introduction to the Dependency
  Mechanism, Maven Wrapper (situs resmi maven.apache.org). TODO(verify): URL
- Spring Boot Reference: Maven Plugin dan Build Systems (docs.spring.io). TODO(verify): URL
- Spring Initializr (start.spring.io), dipakai sebagai generator project.
