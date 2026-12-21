# 04 --- MongoDB & Spring Data MongoDB

**Prioritas:** Wajib untuk program ini

## Tujuan

Peserta memahami document database dan mampu mengintegrasikan MongoDB
dengan Spring Boot tanpa memaksakan pola relasional ke document model.

## Teori

  Materi                Hal yang harus dipahami
  --------------------- ------------------------------------------
  Document Database     Database, collection, document, BSON
  Data Modeling         Embedding vs referencing
  Schema Design         Access-pattern-driven modeling
  Spring Data MongoDB   `@Document`, repository, template
  Querying              Derived query, MongoTemplate
  Indexing              Single, compound, TTL index
  Atomicity             Atomic operation pada document
  Aggregation           Pipeline dasar
  Transactions          Dukungan dan trade-off transaksi
  Operations            Connection, authentication, backup dasar

## Praktik

1.  Jalankan MongoDB lokal.
2.  Konfigurasikan koneksi Spring Boot.
3.  Buat document model dan repository.
4.  Implementasikan create, read, update, dan delete.
5.  Buat query berdasarkan access pattern.
6.  Tambahkan index yang relevan.
7.  Bandingkan embedding dan referencing untuk satu kebutuhan.
8.  Lakukan export/backup dan restore data latihan.

## Kompetensi akhir

Peserta mampu menentukan kapan document database cocok digunakan,
mendesain document berdasarkan pola akses, dan mengintegrasikan MongoDB
melalui Spring Data MongoDB.

## Pertanyaan evaluasi

1.  Apa perbedaan model relasional dan document?
2.  Kapan memilih embedding dibanding referencing?
3.  Mengapa desain document sebaiknya mengikuti access pattern?
4.  Apa trade-off document yang terlalu besar?
5.  Apa kegunaan TTL index?
6.  Mengapa tidak semua data perlu disimpan di MongoDB?
