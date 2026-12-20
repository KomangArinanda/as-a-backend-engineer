# 05 --- Distributed Systems & Backend Architecture

**Prioritas:** Penting

## Tujuan

Peserta memahami bahwa backend modern terdiri dari komponen yang
berkomunikasi melalui jaringan dan dapat gagal secara independen.

## Materi

  Materi                       Hal yang harus dipahami
  ---------------------------- ---------------------------------
  Client-Server Architecture   Stateless vs stateful
  Load Balancing               Distribution traffic
  Caching                      Redis, cache invalidation
  Message Broker               Queue, pub/sub, event-driven
  Async Processing             Background jobs
  Distributed Transactions     Saga, outbox pattern
  Idempotency                  Safe retry
  Resilience                   Retry, timeout, circuit breaker
  Scalability                  Horizontal vs vertical
  Consistency                  Distributed consistency

## Kompetensi akhir

Peserta mampu menjelaskan trade-off ketika service, database, dan
komponen lain berkomunikasi melalui jaringan, serta memahami bahwa
kegagalan parsial adalah hal yang harus diantisipasi.

## Praktik yang disarankan

-   Tambahkan background job untuk memproses suatu pekerjaan.
-   Implementasikan producer dan consumer sederhana.
-   Tambahkan timeout dan retry dengan batas yang jelas.
-   Buat endpoint idempotent untuk operasi yang dapat diulang.
-   Tambahkan cache dan dokumentasikan strategi invalidation.
-   Simulasikan dependency yang lambat atau tidak tersedia.

## Pertanyaan evaluasi

1.  Mengapa timeout tetap diperlukan meskipun request biasanya cepat?
2.  Apa risiko retry tanpa idempotency?
3.  Apa perbedaan queue dan pub/sub?
4.  Kapan caching membantu dan kapan justru berbahaya?
5.  Apa yang dimaksud dengan partial failure?
6.  Apa trade-off monolith dan microservices?

## Catatan pengajaran

Untuk fresh graduate, fokus awal adalah memahami konsep, failure mode,
dan trade-off. Tidak perlu langsung meminta mereka merancang distributed
system berskala besar atau mengimplementasikan pola kompleks seperti
Saga secara mandiri.
