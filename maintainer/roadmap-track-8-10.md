# Roadmap Track 8-10

Untuk maintainer. Menutup topik yang belum ada di Track 3-7. Status: `todo` | `draft` | `tested`.

## Keputusan
- Redis, MongoDB, dan Elasticsearch masuk Track 9 (menggantikan penundaan di roadmap Track 3-7).
- Elasticsearch (9-04), wide-column, dan CDN hanya konsep. Tanpa Kubernetes dan layanan cloud.
- Urutan: Track 8, 9, 10. Track 10 butuh 7-09, 8-02, dan 9-06.

## Track 8. Traffic dan API

| Id | Modul | Prasyarat | Status |
|---|---|---|---|
| 8-01 | HTTP Lifecycle: DNS sampai Response | 4-06 | draft |
| 8-02 | Load Balancing, API Gateway, dan CDN | 8-01 | draft |
| 8-03 | REST, RPC, dan GraphQL | 8-01 | draft |
| 8-04 | WebSockets dan SSE | 8-02 | draft |
| 8-99 | Checkpoint Track 8: Insiden Traffic dan API | 8-01, 8-02, 8-03, 8-04 | draft |

## Track 9. Data Store

| Id | Modul | Prasyarat | Status |
|---|---|---|---|
| 9-01 | SQL vs NoSQL: Memilih Penyimpanan | 3-02 | draft |
| 9-02 | Redis dan Caching | 9-01, 4-06 | draft |
| 9-03 | MongoDB: Model Dokumen | 9-01 | draft |
| 9-04 | Elasticsearch: Konsep Pencarian Teks | 9-01 | draft |
| 9-05 | Rate Limiting dan Distributed Lock | 9-02 | draft |
| 9-06 | Connection Pool | 4-08 | draft |
| 9-07 | Replikasi Database | 9-06, 3-07 | draft |
| 9-08 | Sharding dan CAP Theorem | 9-07 | draft |
| 9-99 | Checkpoint Track 9: Insiden Penyimpanan Data | 9-01, 9-02, 9-03, 9-04, 9-05, 9-06, 9-07, 9-08 | draft |

## Track 10. Arsitektur dan Operasi

| Id | Modul | Prasyarat | Status |
|---|---|---|---|
| 10-01 | Microservices | 7-09, 8-02 | draft |
| 10-02 | Zero Downtime Deploy | 8-02, 4-05 | draft |
| 10-03 | Security Hardening | 6-03, 6-01 | draft |
| 10-04 | Capacity Planning | 9-06, 6-04 | draft |
| 10-99 | Capstone: Real System Design | 10-02, 10-03, 10-04, 8-99, 9-05, 9-06, 9-07 | draft |
