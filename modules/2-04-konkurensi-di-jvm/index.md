---
id: 2-04
title: Konkurensi di JVM, Race Condition, Thread Pool, dan Virtual Thread
summary: Memahami race condition, operasi atomik, thread pool dengan antrean berbatas, CompletableFuture dengan timeout, dan virtual thread, lalu mendiagnosis service yang merusak data atau macet saat diakses paralel.
track: 2
level: W
env: any
est_time: 210m
prereqs: [2-02, 2-03]
status: draft
---

# Konkurensi di JVM, Race Condition, Thread Pool, dan Virtual Thread

Folder modul: `modules/2-04-konkurensi-di-jvm/`. Setiap berkas maksimal 200 baris.
Versi Java mengikuti tabel "Versi referensi" di `README.MD`.

**Prasyarat:** `2-02` (lambda dan method reference dipakai di hampir semua contoh)
dan `2-03` (heap bersama dan GC).

**Lingkungan:** `env: any`. Lab berupa program Java satu berkas
(`java NamaFile.java`), tanpa Maven. Folder kerja: `~/labs/jvm-lab`.
`jcmd` dipakai untuk membaca thread dump. Konkurensi di sini **dalam satu proses
JVM**. Lock di database dan idempotency dibahas di Track 4.

**Catatan untuk agen:** blok kode di `k*.md` dan `break-it.md` ditulis
menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi, terutama
blok `cat > File.java <<'EOF'` (penutup `EOF` harus di kolom pertama).

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-race-condition.md`, `k2-thread-pool-dan-async.md`, `k3-virtual-threads.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Pelanggan melapor stok barang jadi negatif, padahal kode pengurangannya hanya
satu baris dan semua tes lulus. Di hari lain, seluruh aplikasi macet padahal
CPU hampir kosong dan tidak ada error di log.

Tidak ada yang salah di logika bisnis. Kodenya benar kalau dijalankan satu
per satu. Masalahnya muncul saat banyak request datang bersamaan.

**Pertanyaan pemantik:** kenapa kode yang benar bisa merusak data dan
membuat service macet hanya karena dipakai banyak orang sekaligus?

## Gambaran besar

```
  satu proses JVM
  ┌─────────────────────────────────────────────┐
  │ Heap bersama                                │
  │  Thread A ─┐                                │
  │  Thread B ─┼─► data yang sama ──► race      │  ← K1
  │  Thread C ─┘    tanpa aturan                │
  │                                             │
  │  request ─► antrean berbatas ─► pool        │  ← K2
  │             penuh? tolak / perlambat        │
  │                                             │
  │  banyak tugas menunggu I/O ─► virtual thread│  ← K3
  └─────────────────────────────────────────────┘
```

Semua thread berbagi heap. Itu enak, karena data bisa dipakai bersama. Itu
juga sumber masalahnya: data bersama yang diubah tanpa aturan, dan thread
yang habis atau saling menunggu.

## Catatan mentor
TODO(mentor): cerita insiden nyata (stok negatif saat flash sale, pool yang
macet karena task menunggu task) dan opini soal kapan memakai virtual thread.

TODO(verify): halaman `pages/k*.html` template v2 belum dicek di browser lebar
ponsel (terang, gelap, kuis, diagram, Pip, geser horizontal).

## Rujukan
- `java.util.concurrent` (Javadoc): `ThreadPoolExecutor`, `CompletableFuture`,
  `ConcurrentHashMap`, `AtomicInteger`. TODO(verify): URL
- Dokumentasi JDK: Virtual Threads (docs.oracle.com). TODO(verify): URL
- Java Language Specification, bab Threads and Locks (Java Memory Model). [S]
