# Spring Boot Microservice: From Project Setup to Production VPS

Silabus teori dan praktik untuk membimbing peserta membangun satu
backend microservice menggunakan Spring Boot, PostgreSQL, MongoDB,
Redis, Docker, VPS Linux, domain, dan Nginx.

## Hasil akhir program

Peserta mampu:

-   Membuat project Spring Boot dengan struktur yang maintainable.
-   Mendesain dan mengimplementasikan REST API.
-   Mengintegrasikan PostgreSQL, MongoDB, dan Redis sesuai kebutuhan.
-   Menerapkan validasi, error handling, authentication/authorization
    dasar, dan testing.
-   Mengemas aplikasi dan dependency menggunakan Docker Compose.
-   Menyiapkan VPS Linux, firewall, user deployment, dan konfigurasi
    runtime.
-   Menghubungkan domain ke VPS, memasang HTTPS, dan mengatur Nginx
    sebagai reverse proxy.
-   Melakukan deployment, verifikasi, troubleshooting, dan rollback
    dasar.

## Dokumen silabus

1.  `01-project-foundation-and-spring-boot.md` --- Setup project, Java,
    Spring Boot, struktur aplikasi.
2.  `02-rest-api-and-application-design.md` --- REST API, DTO,
    validation, error handling, layering.
3.  `03-postgresql-and-spring-data-jpa.md` --- PostgreSQL, schema, JPA,
    transaction, query.
4.  `04-mongodb-and-spring-data-mongodb.md` --- MongoDB, document
    modeling, repository, indexing.
5.  `05-redis-and-caching.md` --- Redis, cache, TTL, invalidation, use
    cases.
6.  `06-security-and-configuration.md` --- Spring Security,
    authentication, authorization, secrets.
7.  `07-testing-and-code-quality.md` --- Unit/integration testing dan
    kualitas kode.
8.  `08-containerization-with-docker.md` --- Dockerfile, image, Compose,
    networking, volumes.
9.  `09-vps-linux-and-production-preparation.md` --- Provisioning VPS
    dan hardening dasar.
10. `10-domain-nginx-and-https.md` --- DNS, Nginx reverse proxy,
    TLS/HTTPS.
11. `11-production-deployment-and-operations.md` --- Deploy,
    observability, backup, update, rollback.
12. `12-capstone-and-assessment.md` --- Rencana 12 minggu, capstone,
    acceptance checklist.

## Prinsip pembelajaran

Setiap domain diajarkan dalam tiga lapisan:

-   **Understand:** memahami konsep dan alasan pemilihan teknologi.
-   **Implement:** mengimplementasikan konsep pada project yang sama.
-   **Operate & troubleshoot:** menjalankan, mengamati, dan memperbaiki
    sistem saat terjadi masalah.

## Capstone project

Bangun satu service backend sederhana, misalnya `catalog-service` atau
`order-service`.

Gunakan: - Spring Boot untuk REST API dan business logic. - PostgreSQL
untuk data transaksional/relasional. - MongoDB untuk data dokumen yang
memang cocok dengan document model. - Redis untuk caching atau data
sementara yang memiliki TTL. - Docker Compose untuk menjalankan aplikasi
dan dependency. - Satu VPS Linux sebagai production host. - Domain milik
peserta/tim yang diarahkan ke VPS. - Nginx sebagai reverse proxy dan
terminasi HTTPS.

Tidak semua aplikasi wajib menggunakan ketiga database. Dalam capstone,
peserta menggunakan semuanya untuk tujuan pembelajaran dan harus mampu
menjelaskan alasan, trade-off, serta data mana yang menjadi source of
truth.

## Batasan ruang lingkup

Program ini berfokus pada satu deployable microservice dan satu VPS.
Kubernetes, service mesh, multi-region, high availability tingkat
lanjut, dan arsitektur microservices skala besar menjadi materi
lanjutan, bukan syarat kelulusan dasar.
