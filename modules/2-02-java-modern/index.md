---
id: 2-02
title: Java Modern, Lambda, Stream, Optional, Enum, Waktu, dan Membaca Kode
summary: Menguasai fitur Java yang dipakai di hampir semua kode backend modern, seperti lambda, Stream, Optional, enum, java.time, dan cara membaca generics, static, serta final, lalu membuat laporan penjualan yang benar sampai ke zona waktu.
track: 2
level: W
env: any
est_time: 310m
prereqs: [2-01]
status: draft
---

# Java Modern, Lambda, Stream, Optional, Enum, Waktu, dan Membaca Kode

Folder modul: `modules/2-02-java-modern/`. Setiap berkas maksimal 200 baris.
Versi Java mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Semua lab berupa program Java satu berkas yang
dijalankan dengan `java NamaFile.java`. Folder kerja: `~/labs/java-modern`.

**Posisi modul:** Ini jembatan dari `2-01` (dasar) ke `2-04` (konkurensi).
Kode di `2-04` memakai lambda dan method reference di hampir semua contoh
(`submit(() -> ...)`, `Integer::sum`). Modul ini mengajarkannya lebih dulu.
`2-03` tidak bergantung pada modul ini.

**Catatan untuk agen:** blok kode di `k*.md` dan `break-it.md` ditulis
menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi, terutama
blok `cat > File.java <<'EOF'` (penutup `EOF` harus di kolom pertama).
`TODO(mentor)`: kuis penempatan 5 soal di awal, supaya mentee yang sudah
mahir bisa melompat.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-lambda.md`, `k2-stream.md`, `k3-optional.md`, `k4-enum.md`, `k5-waktu.md`, `k6-membaca-kode.md`, `k7-anotasi-dan-reflection.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Laporan penjualan harian kamu berbeda satu hari dari laporan tim keuangan,
padahal angkanya dihitung dari data yang sama. Di hari lain, job kirim email
berhenti jam tiga pagi dengan `NoSuchElementException`. Di kode lama, tiga
loop bersarang menghitung total per pelanggan, dan tidak ada yang berani
mengubahnya.

Tiga-tiganya punya akar yang sama: kamu belum memakai alat modern yang
memang dibuat untuk masalah itu.

**Pertanyaan pemantik:** bagaimana kamu menulis kode yang menyatakan
**apa** yang kamu mau (bukan langkah demi langkah), dan membuat kemungkinan
"tidak ada nilai" serta "beda zona waktu" terlihat jelas di tipenya?

## Gambaran besar

```
  data mentah ──► Stream ──► filter ──► map ──► collect ──► hasil
                    ▲          ▲         ▲
                    │          └─ lambda ┘          ← K1 lambda, K2 stream
                    │
         nilai mungkin tidak ada?   ──► Optional      ← K3
         nilai dari himpunan tetap? ──► enum          ← K4
         tanggal dan jam?           ──► java.time     ← K5
         kode orang lain terasa asing? ► generics, static, final ← K6
         framework "menjalankan" labelmu? ► anotasi, reflection, proxy ← K7
```

Modul ini memberi bahasa yang sama dengan yang dipakai kode backend sungguhan.
Setelah ini kamu bisa membaca, bukan hanya menyalin, contoh di modul lain.
K7 menjadi jembatan ke Spring Boot: kamu tahu apa yang terjadi di balik `@Service` dan `@Transactional`.

## Catatan mentor
TODO(mentor): cerita insiden nyata (mis. laporan harian meleset satu hari
karena zona waktu server, atau `Optional.get()` yang meledak di jam sepi).

## Rujukan
- The Java Tutorials (Oracle): Lambda Expressions, Aggregate Operations
  (Streams), Date Time. TODO(verify): URL
- Javadoc: `java.util.stream`, `java.util.Optional`, `java.time`. TODO(verify): URL
