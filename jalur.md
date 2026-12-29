# Jalur belajar

Berkas ini **satu-satunya penentu urutan** belajar. Nomor modul hanya ID tetap, bukan urutan.

Level menunjukkan **seberapa penting** modul itu bagi associate backend engineer,
bukan seberapa sulit.

| Level | Arti | Di timeline 6-9 bulan |
|---|---|---|
| `core` | Harus dikuasai sejak hari pertama kerja | wajib |
| `intermediate` | Penting, pendalaman sesudah dasar | tidak; dipelajari bila perlu |
| `advanced` | Bergantung pada kebutuhan sistem atau tim | tidak; dipelajari bila perlu |

Prasyarat sebuah modul tidak boleh berlevel lebih tinggi darinya, sehingga semua
modul `core` bisa diselesaikan tanpa modul lain.

- `rencana` berarti modulnya **belum ditulis**. Mentor melewatinya dan mengajarkan dasarnya saat dibutuhkan.
- Menyisipkan atau memindahkan modul cukup dengan memindahkan barisnya, lalu jalankan
  `maintainer/skills/lint-module/jalur.py`.

## Fase 1: Fondasi

- core `0-01` Terminal dan Filesystem
- core `0-02` Java Pertama
- core `0-03` Java Dasar
- core `0-04` Git dan GitHub Dasar
- core `0-05` Jaringan dan HTTP Dasar
- core `0-06` Linux dan SSH Dasar
- rencana core `debugging` Membaca error, log, dan debugger
- core `0-99` Checkpoint Track 0

## Fase 2: Java

- core `2-01` Java Dasar
- core `2-02` Java Modern
- rencana core `struktur-data` Struktur Data dan Big-O untuk Backend
- rencana core `uang-waktu-encoding` Uang, Waktu, dan Encoding
- core `1-01` Maven dan Perannya di Project Spring Boot
- advanced `1-02` Membuat dan Memakai Library Sendiri
- advanced `1-03` Publish Library ke GitHub Packages
- intermediate `2-03` JVM dan Memori
- intermediate `2-04` Konkurensi di JVM
- core `2-05` Design Pattern di Backend

## Fase 3: Data

- rencana core `sql-dasar` SQL dari Nol
- core `3-01` PostgreSQL di Docker Compose
- core `3-02` Data Modeling Relasional
- core `3-03` Membaca EXPLAIN dan EXPLAIN ANALYZE
- core `3-04` Index Dasar
- intermediate `3-05` Index Lanjut
- intermediate `3-06` SQL Lanjutan
- core `3-07` Transaksi
- intermediate `3-99` Checkpoint Track 3
- intermediate `9-01` SQL vs NoSQL

## Fase 4: Web API

- core `4-01` Spring Core
- core `4-02` Konfigurasi Spring Boot
- core `4-03` JPA dan Hibernate Internal
- core `4-04` N+1 Query dan Strategi Fetching
- core `4-05` Migrasi Skema dengan Flyway
- core `4-06` REST API
- core `4-07` Validasi Input dan Error Handling Terpusat dengan Problem Details
- core `4-08` Transaksi di Spring
- core `4-99` Checkpoint Track 4
- core `8-01` HTTP Lifecycle
- intermediate `8-03` REST
- rencana core `api-design` Pagination, Versioning, OpenAPI
- rencana core `proyek-mini` Proyek Mini: Satu Aplikasi CRUD Utuh

## Fase 5: Kualitas kode

- core `5-01` Dasar Testing
- core `5-02` Unit Test Service dengan Mockito
- core `5-03` Unit Test Controller
- core `5-04` Unit Test Repository
- core `5-05` Integration Test
- intermediate `5-06` Automation API
- intermediate `5-99` Checkpoint Track 5
- rencana core `kerja-tim` Pull Request, Code Review, Clean Code
- rencana intermediate `clean-code` Clean Code dan SOLID
- rencana intermediate `ai-assistant` Bekerja dengan AI Coding Assistant

## Fase 6: Deploy

- rencana core `docker-dasar` Image, Container, Dockerfile
- rencana core `deploy-vps` Reverse Proxy, Domain, HTTPS, Firewall
- rencana intermediate `ci-cd` CI/CD dan Rollback
- rencana intermediate `backup-restore` Backup dan Restore
- core `6-04` Observability
- rencana intermediate `menangani-insiden` Menangani Insiden

## Fase 7: Siap production

- intermediate `6-01` Upload File yang Aman
- rencana intermediate `object-storage` Object Storage (S3/MinIO)
- intermediate `6-02` @Async
- core `6-03` Keamanan JWT Stateless
- rencana core `password-session-oauth` Password Hashing, Session, OAuth
- intermediate `6-05` Scheduler yang Aman di Produksi
- rencana intermediate `job-queue` Job Queue dengan RabbitMQ
- rencana intermediate `email-notifikasi` Email dan Notifikasi
- intermediate `6-06` Outbound HTTP dan Resilience
- rencana intermediate `integrasi-pihak-ketiga` Integrasi Pihak Ketiga dan Webhook
- rencana advanced `llm-api` Integrasi LLM API di Backend
- intermediate `6-99` Checkpoint Track 6
- rencana advanced `tracing` Distributed Tracing (OpenTelemetry)
- rencana advanced `profiling-java` Profiling Performa Java
- intermediate `10-03` Security Hardening
- rencana advanced `multi-tenancy` Multi-tenancy
- intermediate `9-06` Connection Pool
- intermediate `9-02` Redis dan Caching
- intermediate `9-05` Rate Limiting dan Distributed Lock

## Fase 8: Skala

- intermediate `8-02` Load Balancing
- intermediate `8-04` WebSockets dan SSE
- intermediate `8-99` Checkpoint Track 8
- intermediate `9-07` Replikasi Database
- intermediate `10-04` Capacity Planning
- intermediate `10-02` Zero Downtime Deploy
- rencana advanced `kubernetes-dasar` Dasar Kubernetes (konsep)
- advanced `9-03` MongoDB
- advanced `9-04` Elasticsearch
- rencana advanced `fulltext-postgres` Full-text Search di PostgreSQL
- advanced `9-08` Sharding dan CAP Theorem
- advanced `9-99` Checkpoint Track 9

## Fase 9: Event-driven

- advanced `7-01` Konsep Kafka
- advanced `7-02` Partisi
- advanced `7-03` Producer Aman dan Kontrak Event
- advanced `7-04` Consumer
- advanced `7-05` Idempotent Consumer
- advanced `7-06` Retry dan DLQ
- advanced `7-07` Testing Kafka
- advanced `7-08` Observability Kafka
- advanced `7-09` Saga dan Transactional Outbox
- advanced `7-99` Checkpoint Track 7
- advanced `10-01` Microservices

## Fase 10: Capstone

- intermediate `10-99` Capstone
- rencana intermediate `karier` Portofolio, CV, dan Wawancara
