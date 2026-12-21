---
id: 2-01
title: Java Dasar, Tipe Data, Alur Kontrol, Class, Collections, dan Exception
summary: Memahami dasar Java yang sering jadi sumber bug di service: tipe data dan angka, alur kontrol, class dan record, interface, collections, serta exception, lalu menulis program kecil yang mengimpor data dengan aman.
track: 2
level: W
env: any
est_time: 300m
prereqs: []
status: draft
---

# Java Dasar, Tipe Data, Alur Kontrol, Class, Collections, dan Exception

Folder modul: `modules/2-01-java-dasar/`. Setiap berkas maksimal 200 baris.
Versi Java mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Semua lab berupa program Java satu berkas yang
dijalankan dengan `java NamaFile.java`, jadi tidak butuh Maven. Folder kerja:
`~/labs/java-dasar`. Modul ini untuk mentee yang pernah menulis kode di bahasa
lain atau baru mulai. Ia tidak mengajarkan sintaks dari nol. Ia mengajarkan
**bagian dasar yang paling sering jadi sumber bug di service**.

**Catatan untuk agen:** blok kode di `k*.md` dan `break-it.md` ditulis
menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi, terutama
blok `cat > File.java <<'EOF'` (penutup `EOF` harus di kolom pertama).
`TODO(mentor)`: kuis penempatan 5 soal di awal, supaya mentee yang sudah
mahir bisa langsung lompat ke `2-03`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-tipe-data.md`, `k2-alur-kontrol-dan-method.md`, `k3-class-dan-record.md`, `k4-interface.md`, `k5-collections.md`, `k6-exception.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Kamu mengimpor 5.000 produk dari file CSV ke service. Hasilnya: tiga produk
hilang tanpa pesan apa pun, satu total harga salah beberapa rupiah, dan satu
kupon yang seharusnya hanya sekali pakai ternyata bisa dipakai dua kali.
Tidak ada exception. Tidak ada log.

Semua itu bukan bug framework. Itu dasar Java yang salah dipakai: angka
desimal, perbandingan objek, exception yang ditelan.

**Pertanyaan pemantik:** kenapa program yang kelihatannya benar bisa
diam-diam memberi hasil salah, dan bagaimana kamu membuat kesalahan seperti
itu ketahuan sejak awal?

## Gambaran besar

```
  data mentah (CSV)
      │  baca & ubah tipe          ← K1 tipe data (angka, String, null)
      ▼
  alur kontrol per baris           ← K2 if, loop, method
      │  jadi objek                ← K3 class / record
      │  diperiksa aturan          ← K4 interface (banyak aturan, satu cara pakai)
      ▼
  disimpan di Map / List           ← K5 collections
      │  yang gagal?               ← K6 exception (dicatat, bukan ditelan)
      ▼
  ringkasan: valid, error, total
```

Modul ini berurutan seperti pipa data. Tiap konsep adalah satu potongan pipa,
dan lab menyambungkan semuanya jadi satu program impor.

## Catatan mentor
TODO(mentor): cerita insiden nyata (mis. total harga meleset karena `double`,
atau impor yang "sukses" tapi kehilangan baris karena `catch` kosong).

## Rujukan
- The Java Tutorials (Oracle): Language Basics, Classes and Objects,
  Interfaces, Collections, Exceptions. TODO(verify): URL
- Javadoc: `java.util` (Collections), `java.math.BigDecimal`. TODO(verify): URL
