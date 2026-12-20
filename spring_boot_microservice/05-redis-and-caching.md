# 05 --- Redis & Caching

**Prioritas:** Wajib untuk program ini

## Tujuan

Peserta mampu menggunakan Redis sebagai komponen pendukung backend dan
memahami konsistensi serta lifecycle data cache.

## Teori

  Materi                     Hal yang harus dipahami
  -------------------------- -------------------------------------------
  Redis Fundamentals         In-memory data store, key-value
  Data Structures            String, Hash, List, Set, Sorted Set
  Spring Data Redis          RedisTemplate, cache abstraction
  Caching Strategy           Cache-aside, read-through, write-through
  TTL                        Expiration dan eviction
  Invalidation               Cache invalidation dan stale data
  Serialization              Format data dan kompatibilitas
  Distributed Coordination   Konsep lock dan batasannya
  Operations                 Memory usage, persistence, authentication

## Praktik

1.  Jalankan Redis lokal.
2.  Hubungkan Spring Boot ke Redis.
3.  Implementasikan cache-aside untuk endpoint read-heavy.
4.  Atur TTL dan amati key expiration.
5.  Implementasikan cache eviction ketika data berubah.
6.  Amati perilaku aplikasi saat Redis tidak tersedia.
7.  Gunakan Redis CLI untuk memeriksa key dan memory.

## Kompetensi akhir

Peserta mampu memilih use case caching yang tepat, menerapkan TTL dan
invalidation, serta memahami bahwa cache bukan source of truth untuk
data bisnis utama.

## Pertanyaan evaluasi

1.  Kapan caching membantu performa?
2.  Apa masalah cache stampede dan stale data?
3.  Mengapa TTL bukan pengganti strategi invalidation?
4.  Apa risiko menyimpan data sensitif di cache?
5.  Bagaimana aplikasi sebaiknya berperilaku ketika Redis unavailable?
