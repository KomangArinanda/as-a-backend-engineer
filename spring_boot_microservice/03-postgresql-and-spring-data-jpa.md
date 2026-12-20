# 03 --- PostgreSQL & Spring Data JPA

**Prioritas:** Wajib

## Tujuan

Peserta mampu menghubungkan Spring Boot dengan PostgreSQL dan membangun
persistence layer yang aman serta efisien.

## Teori

  Materi                Hal yang harus dipahami
  --------------------- -----------------------------------------
  PostgreSQL            Database, schema, table, data type
  Relational Modeling   Primary key, foreign key, constraints
  Spring Data JPA       Entity, repository, persistence context
  Hibernate             ORM, dirty checking, fetching
  Relationships         One-to-one, one-to-many, many-to-many
  Transactions          `@Transactional`, transaction boundary
  Querying              Derived query, JPQL, native SQL
  Performance           Index, N+1, pagination
  Migrations            Flyway atau Liquibase
  Connection Pool       HikariCP dan pool configuration

## Praktik

1.  Jalankan PostgreSQL secara lokal.
2.  Konfigurasikan datasource Spring Boot.
3.  Buat entity, repository, dan relasi yang diperlukan.
4.  Implementasikan CRUD dan query pencarian.
5.  Gunakan migration tool untuk versioning schema.
6.  Terapkan transaction pada satu use case yang melibatkan beberapa
    operasi.
7.  Periksa query SQL yang dihasilkan Hibernate.
8.  Identifikasi dan perbaiki N+1 query sederhana.
9.  Tambahkan index berdasarkan pola query.

## Kompetensi akhir

Peserta mampu mendesain schema relasional, mengimplementasikan akses
data dengan JPA, memahami transaction boundary, dan melakukan
investigasi query sederhana.

## Pertanyaan evaluasi

1.  Apa peran persistence context?
2.  Apa perbedaan `FetchType.LAZY` dan `EAGER`?
3.  Apa itu N+1 query?
4.  Mengapa schema migration lebih aman daripada mengubah database
    secara manual?
5.  Kapan `@Transactional` sebaiknya ditempatkan?
6.  Apa dampak connection pool yang terlalu kecil atau terlalu besar?
