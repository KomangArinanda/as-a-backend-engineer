# Roadmap Track 3-7 (database, Spring Boot, testing, produksi, Kafka)

Dicatat 2026-12-21. Untuk maintainer. Dikerjakan bertahap, Track 3 lebih dulu.
Status modul: `todo` | `draft` | `tested`. Perbarui kolom status tiap selesai.

## Keputusan
- Sumber: draf slide IDP 2027 Week 3, 4, 6 di `~/Downloads/IDP 2027 - Week N.pptx.txt`
  (bukan bagian repo). Week 5 (Redis, Elasticsearch) di luar scope.
- MongoDB dan Redis/cache ditunda. L2 cache Hibernate hanya [S], tanpa Redis.
- Nomor track **bukan** nomor week. Satu week boleh memegang beberapa track.
- Pengganti Kubernetes: Docker Compose di VPS (healthcheck Compose, volume lokal).
  Tanpa MinIO/S3 dan registry internal.
- Deduplikasi consumer Kafka memakai tabel database dengan `UNIQUE`, bukan Redis.
- SQL murni dipisah dari JPA: JPA, N+1, dan Flyway butuh project Spring Boot, jadi
  masuk Track 4 sesudah Spring Core dan Konfigurasi.
- Tiap track berakhir dengan `N-99-checkpoint` (aturan di `authoring.md`).
- Spring Boot referensi 4.2.1 (default stabil start.spring.io per 2026-12-22; seri 3.5 sudah tidak
  ditawarkan). Slide dan banyak tutorial ditulis untuk seri lama: verifikasi nama starter, package,
  properti, dan anotasi test pada versi referensi sebelum menulis klaim.
- Modul testing dipisah ke Track 5 (tabel level di bawah). Track 4 tidak punya modul testing;
  ArchUnit di 4-06 hanya menjalankan satu tes yang diberikan.
- Urutan Track 4: JPA (4-03 sampai 4-05) memakai runner dan log, bukan HTTP. REST dasar baru
  diajarkan di 4-06; 4-01 hanya memakai controller minimal untuk memperlihatkan server tertanam.
- Versi tool hanya di `README.MD` "Versi referensi". Isi dulu sebelum menulis Track 3.

## Track 3. Database (SQL murni, Week 3)

| Id | Modul | Lab draf | Status |
|---|---|---|---|
| 3-01 | PostgreSQL di Compose dan seed 2 juta baris | 3.1 | draft |
| 3-02 | Data modeling: 3NF, denormalisasi terkendali, tipe data | 3.11 | draft |
| 3-03 | Membaca EXPLAIN | 3.2 | draft |
| 3-04 | Index dasar: B-tree, composite, covering | 3.3, 3.4, 3.5 | draft |
| 3-05 | Index lanjut: sargability, partial, join dan sort, biaya write | 3.12-3.15 | draft |
| 3-06 | SQL lanjutan: CTE, window function, recursive | 3.6, 3.7, 3.16 | draft |
| 3-07 | Transaksi, isolation level, locking | 3.8, 3.17, 3.18 | draft |
| 3-99 | Checkpoint | - | draft |

## Track 4. Spring Boot: Fondasi (Week 4 bagian 1, plus data access Week 3)

| Id | Modul | Lab draf | Status |
|---|---|---|---|
| 4-01 | Spring Core: IoC, DI, bean lifecycle, starter | 4.11 | draft |
| 4-02 | Konfigurasi: profile, `@ConfigurationProperties`, fail-fast | 4.12 | draft |
| 4-03 | JPA internals: lifecycle, L1 cache, dirty checking (L2 = [S]) | Week 3 slide 05 | draft |
| 4-04 | N+1 dan fetching | 3.9, 3.19 | draft |
| 4-05 | Flyway dan migrasi | 3.10, 3.20 | draft |
| 4-06 | Layering, DTO, MapStruct, ArchUnit | 4.1, 4.2, 4.14 | draft |
| 4-07 | Validasi dan error handling RFC 7807 | 4.5, 4.6 | draft |
| 4-08 | Transaksi di Spring: rollback, `REQUIRES_NEW`, self-invocation | 4.3, 4.4, 4.13 | draft |
| 4-99 | Checkpoint | - | draft |

## Track 5. Testing (dipisah dari Track 4, keputusan 2026-12-22)

Konsep inti yang harus dipahami mentee: apa yang diuji di tiap level, apa yang di-mock, dan kapan dipakai.

| Level | Yang nyata | Yang di-mock | Menjawab | Kecepatan |
|---|---|---|---|---|
| Unit test service | logika service | repository dan outbound | "rumus dan aturan bisnis benar?" | milidetik |
| Unit test controller (slice web) | routing, JSON, validasi, error handling | service | "kontrak HTTP benar?" | cepat |
| Unit test repository (slice data) | query, constraint, mapping, database nyata (container) | tidak ada | "SQL dan skema benar?" | beberapa detik |
| Integration test | semua layer dan database nyata | hanya outbound (HTTP, Kafka, email) | "layer bekerja bersama?" | puluhan detik |
| Automation API | seluruh service berjalan (Compose), dipanggil lewat HTTP | tidak ada (atau stub outbound) | "service yang dirilis memenuhi kontrak?" | paling lambat |

Aturan pilih: bug logika di service, unit test. Bug kontrak HTTP, slice controller. Bug query, slice
repository. Bug sambungan antar layer (transaksi, mapping, konfigurasi), integration test. Bug yang
hanya muncul di service sungguhan (konfigurasi produksi, image, jaringan), automation API. Mock
repository tidak menguji SQL, jadi "unit test repository" memakai database nyata.

| Id | Modul | Lab draf | Status |
|---|---|---|---|
| 5-01 | Dasar testing: piramida, apa diuji di tiap level, JUnit 5, AssertJ, Given/When/Then | - | draft |
| 5-02 | Unit test service: Mockito, mock repository dan outbound | - | draft |
| 5-03 | Unit test controller: slice web (MockMvc), mock service, validasi dan error handling | - | draft |
| 5-04 | Unit test repository: slice data dengan database nyata (Testcontainers) | - | draft |
| 5-05 | Integration test: semua layer nyata, hanya outbound di-mock (WireMock) | - | draft |
| 5-06 | Automation API: black-box ke service di Compose, smoke dan regresi | - | draft |
| 5-99 | Checkpoint | - | draft |

## Track 6. Spring Boot: Layanan Siap Produksi (Week 4 bagian 2)

| Id | Modul | Lab draf | Status |
|---|---|---|---|
| 6-01 | Upload file aman (Tika), tanpa S3 | 4.7, 4.15 | todo |
| 6-02 | `@Async`, thread pool, graceful shutdown task | 4.8, 4.16, 4.19 | todo |
| 6-03 | Keamanan JWT stateless | 4.9, 4.17 | todo |
| 6-04 | Observability: Actuator, healthcheck Compose, MDC, metrics Micrometer dan alert | 4.10, 4.18 | todo |
| 6-05 | Scheduler: `@Scheduled`, cron, zona waktu, job ganda multi-instance (ShedLock), idempotency | - | todo |
| 6-06 | Outbound HTTP dan resilience: `RestClient`, timeout, retry, circuit breaker | - | todo |
| 6-99 | Checkpoint (lab 4.20, ADR kesiapan produksi) | 4.20 | todo |

## Track 7. Event-Driven dengan Kafka (Week 6)

Direvisi 2026-12-26: 5 modul menjadi 9 (modul padat dipecah, celah Spring Kafka ditambah).
"Baru" = tidak ada di draf slide Week 6.

| Id | Modul | Lab draf | Status |
|---|---|---|---|
| 7-01 | Konsep Kafka, Compose KRaft, ADR RabbitMQ vs Kafka | 6.1, 6.2, 6.11, 6.12 | draft |
| 7-02 | Partisi, key, urutan, hot partition | 6.13, 6.14 | draft |
| 7-03 | Producer aman: `acks`, idempotent producer, batching; serialisasi dan kontrak event (envelope, versi, `ErrorHandlingDeserializer`) | 6.3, 6.15, 6.19, baru | draft |
| 7-04 | Consumer: group, offset, ack manual, rebalance, `max.poll.interval.ms`, shutdown rapi | 6.4, 6.5, 6.18, baru | draft |
| 7-05 | Idempotent consumer: tabel `processed_event` `UNIQUE` dalam satu transaksi | 6.8, 6.16 | draft |
| 7-06 | Retry dan DLQ: backoff blocking vs `@RetryableTopic`, triage, redrive, reset offset | 6.6, 6.7, 6.17, baru | draft |
| 7-07 | Testing Kafka: `EmbeddedKafka` atau Testcontainers, uji consumer idempotent dan DLQ | baru | draft |
| 7-08 | Observability Kafka: consumer lag (Micrometer, Kafka UI), trace lewat header record | 6.10, baru | draft |
| 7-09 | Saga dan outbox [S] | 6.9, 6.20 | draft |
| 7-99 | Checkpoint (checkout event-driven end to end, ADR kesiapan) | - | todo |

Prasyarat lintas track: 4-08 (transaksi, K6 after-commit menyebut outbox), 6-04 (MDC dan Micrometer untuk 7-08,
belum ditulis: rujukan ke depan, beri `TODO(verify)`), 6-05 (scheduler untuk poller outbox di 7-09).
Di luar scope: Kafka Streams, Connect, Schema Registry/Avro ([B] saja), keamanan broker.

Total: 36 modul + 5 checkpoint (Track 3 sampai 7).

## Urutan kerja
1. Track 3 (semua track lain bergantung padanya), lalu 4, 5, 6, 7.
2. Sebelum menulis: perbarui peta track di `README.MD` (masih peta lama: Track 1 Build,
   Track 2 Ship) dan isi "Versi referensi" (PostgreSQL, Spring Boot, Kafka, Compose).
3. Tiap modul: skill `new-module`, uji semua perintah lab, `build-lesson`, `lint-module`.

## Keputusan terbuka
- Track 5 belum memuat tes Kafka (5-05 hanya WireMock). Modul 7-07 menampungnya. Tinjau Track 5 agar sejalan (tabel level, 5-05, 5-99).
- ~~Versi PostgreSQL referensi~~: diputuskan 18 (README). Karena punya *skip scan* untuk
  B-tree, jadikan bagian pelajaran 3-04.
- Modul pertama yang ditulis. Usulan: 3-01.

## Koreksi untuk draf (jadikan TODO(verify) atau perbaiki saat menulis)

**Week 3**
- Demo `PersistenceContextDemo`: `em.clear()` dipanggil sebelum flush, jadi perubahan
  `setFullName` hilang walau komentar bilang UPDATE saat commit. Bahan Break-it (4-03).
  Juga `assert a == b` tidak jalan karena assertion Java mati secara default.
- Aturan leftmost prefix (Lab 3.4): uji di versi referensi, mungkin berubah karena skip scan.
- Angka EXPLAIN (3840 ms, 18,45 ms, `rows=152000`) ilustrasi. Ukur ulang, jangan disalin.
- Covering index `(created_at, status)` menaruh range sebelum equality. Tinjau di 3-04/3-05.
- L2 cache menyebut Redis sebagai provider. Pakai Ehcache saja, level [S].
- `SELECT DISTINCT` pada JOIN FETCH kemungkinan tidak perlu di Hibernate 6 ke atas.
- Flyway: `CREATE INDEX CONCURRENTLY` butuh `executeInTransaction=false`. Modul Flyway untuk
  PostgreSQL mungkin terpisah di versi baru. `baseline-on-migrate: true` perlu peringatan.

**Week 4**
- `@Async`: klaim "default membuat thread tanpa batas" tidak akurat untuk Spring Boot
  (ada `applicationTaskExecutor` dengan antrean tanpa batas). Contoh core 10, max 50,
  queue 1000 menyesatkan: thread di atas core baru dibuat setelah antrean penuh.
- `REQUIRES_NEW` memakai koneksi tambahan per request, bisa menghabiskan pool. Bahan Break-it.
- Upload: `getOriginalFilename()` dipakai langsung (path traversal). Beri nama UUID.
  Tambah batas multipart di konfigurasi.
- `@Configuration` bersama `@ConfigurationProperties` tidak lazim. Pakai
  `@ConfigurationPropertiesScan`.
- MapStruct bersama Lombok butuh urutan annotation processor yang benar.
- Probe Actuator baru aktif otomatis di Kubernetes. Di Compose set
  `management.endpoint.health.probes.enabled=true` atau pakai endpoint health biasa.
- `OrderService` di slide menginjeksi `RedisTemplate`. Hapus.

**Week 6**
- Consumer idempotent: `SET NX` sebelum memproses membuat event hilang bila pemrosesan
  gagal (kunci sudah tercatat, retry dilewati). Pakai tabel `processed_event` `UNIQUE`
  dalam transaksi yang sama dengan efek bisnis.
- `docker-compose-kafka.yml` kemungkinan tidak jalan: `ADVERTISED_LISTENERS=localhost`
  tidak terjangkau dari Kafka UI, dan konfigurasi listener, controller, serta replication
  offsets node tunggal belum lengkap. `version: '3.8'` usang. Uji dulu.
- DLQ memakai `r.partition()`: topik `.DLQ` harus punya partisi minimal sama.
- Pindahkan versi image (`cp-kafka`, `latest`) ke "Versi referensi".

## Celah di modul yang sudah ada
- Track 2 belum membahas SOLID dan clean architecture (ada di Week 2 slide). Strategy
  sudah ada di `2-05`. Putuskan nanti: lewat review kode di Track 4, atau modul sendiri.
- Dependency injection masuk `4-01`, logging dasar di `4-01` dan `4-02`, logging terstruktur di `6-04`, bukan Track 2.
