# 03 --- Database & Data Management

**Prioritas:** Wajib

## Tujuan

Peserta memahami cara database menyimpan, mengambil, mengunci, dan
menjaga konsistensi data---bukan hanya cara menulis SQL atau menggunakan
ORM.

## Materi

  Materi                  Hal yang harus dipahami
  ----------------------- -------------------------------------
  Database Fundamentals   Relational vs NoSQL
  Database Design         ERD, normalization, denormalization
  Indexing                B-tree, query optimization
  Transactions            ACID, isolation level
  Locking                 Row lock, table lock, deadlock
  Query Execution         Execution plan, EXPLAIN ANALYZE
  Replication             Primary-replica
  Backup & Recovery       Backup strategy, restore
  Data Consistency        Strong vs eventual consistency

## Kompetensi akhir

Peserta mampu menjelaskan mengapa query lambat, bagaimana transaksi dan
locking bekerja, serta bagaimana menjaga dan memulihkan data.

## Praktik yang disarankan

-   Rancang schema untuk sistem payment sederhana.
-   Bandingkan query sebelum dan sesudah penambahan index.
-   Baca output `EXPLAIN ANALYZE`.
-   Simulasikan dua transaksi yang mengakses data yang sama.
-   Amati isolation level dan fenomena seperti dirty read atau
    non-repeatable read sesuai dukungan database.
-   Lakukan backup dan restore database latihan.

## Pertanyaan evaluasi

1.  Apa tujuan index dan apa trade-off-nya?
2.  Apa arti ACID?
3.  Mengapa deadlock dapat terjadi?
4.  Apa perbedaan isolation level?
5.  Mengapa ORM tidak otomatis membuat query menjadi efisien?
6.  Mengapa backup harus diuji dengan proses restore?
