---
id: 2-03
title: JVM dan Memori, Cara Kerja, Heap, dan Memory Leak
summary: Memahami apa itu JVM dan cara kerjanya, area memori dan jenis OutOfMemoryError, memory leak dan GC, serta JIT warm-up dan class loading, lalu mendiagnosis service Java yang kehabisan memori.
track: 2
level: W
env: any
est_time: 240m
prereqs: [1-01, 2-01]
status: draft
---

# JVM dan Memori, Cara Kerja, Heap, dan Memory Leak

Folder modul: `modules/2-03-jvm-dan-memori/`. Setiap berkas maksimal 200 baris.
Versi Java mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Semua lab berupa program Java satu berkas yang
dijalankan dengan `java NamaFile.java`, jadi tidak butuh Maven. Alat diagnosis
(`jcmd`, `javap`) ikut terpasang bersama JDK. Folder kerja: `~/labs/jvm-lab`.

**Prasyarat:** `2-01` (Java dasar): tipe data, class dan record, collections,
exception, dan membaca stack trace. `TODO(mentor)`: kuis prasyarat 5 soal di awal
sesi, supaya mentee yang melompat ke sini ketahuan lebih dulu.

**Catatan untuk agen:** blok kode di `k*.md` dan `break-it.md` ditulis
menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi, terutama
blok `cat > File.java <<'EOF'` (penutup `EOF` harus di kolom pertama).

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-jvm-dan-cara-kerja.md`, `k2-memori-jvm.md`, `k3-gc-dan-memory-leak.md`, `k4-jit-dan-class-loading.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Container service kamu mati sendiri tiap beberapa hari. Log hanya bilang
`OutOfMemoryError`. Di hari lain, setelah deploy, menit pertamanya lambat
sekali lalu pulih sendiri. Di hari lain lagi, di server muncul
`NoClassDefFoundError` untuk kelas yang jelas ada saat build.

Tiga gejala, satu akar: kamu menjalankan program di dalam sebuah mesin
bernama JVM, dan perilaku mesin itu belum kamu kenal.

**Pertanyaan pemantik:** apa sebenarnya yang berjalan ketika kamu mengetik
`java -jar`, dan kenapa ia bisa kehabisan memori, lambat di awal, atau
kehilangan kelas yang tadinya ada?

## Gambaran besar

```
  Hello.java ──javac──► Hello.class ──java──► ┌────────── JVM (satu proses) ──────────┐
  (kode kamu)         (bytecode, sama di     │ class loader ─► interpreter ─► JIT     │ ← K1, K4
                       semua OS)             │                                         │
                                             │ Heap (objek) ◄── GC membuang yang       │ ← K2, K3
                                             │ Stack tiap thread   tak terjangkau      │
                                             │ Metaspace (data kelas)                  │
                                             └─────────────────────────────────────────┘
```

Kode Java tidak jalan sendiri. Ia diubah jadi bytecode, lalu JVM memuat,
menjalankan, dan mengelola memorinya. Kalau kamu tahu isi mesin itu, tiga
gejala di atas jadi masuk akal dan bisa didiagnosis dengan alat, bukan
ditebak.

Soal batas modul: konkurensi (thread, race condition, thread pool) ada di
modul `2-04`. Di sini hanya JVM, memori, dan GC.

## Catatan mentor
TODO(mentor): cerita insiden nyata (mis. container yang restart tiap malam
karena cache tanpa batas, atau lambat tiap deploy karena warm-up) dan jebakan
umum seperti menaikkan `-Xmx` sebagai obat leak.

## Rujukan
- Dokumentasi JDK: `java`, `javac`, `javap`, `jcmd`, opsi `-Xmx`, `-Xlog`,
  `-XX:+HeapDumpOnOutOfMemoryError` (docs.oracle.com, JDK Tools Reference). TODO(verify): URL
- The Java Virtual Machine Specification, bab ringkasan struktur JVM. [S] TODO(verify): URL
