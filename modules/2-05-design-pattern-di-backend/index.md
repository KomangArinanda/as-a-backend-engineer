---
id: 2-05
title: Design Pattern di Backend, Strategy, Factory, Builder, Singleton, dan Decorator
summary: Mengenali dan memakai pola desain yang paling sering muncul di kode Spring Boot, yaitu Strategy, Factory, Builder, Singleton, dan Decorator (plus Observer dan Template Method), lalu merapikan kode pembayaran yang penuh if/else tanpa menimbulkan bug baru.
track: 2
level: W
env: any
est_time: 300m
prereqs: [2-01, 2-02]
status: draft
---

# Design Pattern di Backend, Strategy, Factory, Builder, Singleton, dan Decorator

Folder modul: `modules/2-05-design-pattern-di-backend/`. Setiap berkas maksimal 200 baris.
Versi Java mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Semua lab berupa program Java satu berkas yang
dijalankan dengan `java NamaFile.java`. Folder kerja: `~/labs/pola`.

**Posisi modul:** Modul terakhir Track 2 dan jembatan ke Spring Boot. Ia butuh
interface dan record (`2-01`), lambda dan proxy (`2-02`). `2-03` dan `2-04`
tidak wajib dulu, tetapi K4 (Singleton) menyinggung bug banyak thread yang
dibahas penuh di `2-04`. Dependency injection dan logging masuk modul Spring
Boot pertama, bukan di sini.

**Catatan untuk agen:** blok kode di `k*.md` dan `break-it.md` ditulis
menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi, terutama
blok `cat > File.java <<'EOF'` (penutup `EOF` harus di kolom pertama).
Ajarkan pola sebagai **jawaban atas masalah**, bukan daftar hafalan: mulai
dari kode yang sakit, lalu pola yang menyembuhkannya. K6 dan K7 bertanda [S].
`TODO(mentor)`: kuis penempatan 5 soal di awal.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-strategy.md`, `k2-factory.md`, `k3-builder.md`, `k4-singleton.md`, `k5-decorator.md`, `k6-observer.md` ([S]), `k7-template-method.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Method penghitung biaya pembayaran tumbuh jadi 40 baris `if/else`. Saat
channel QRIS ditambahkan, ada yang lupa satu cabang, dan transaksi QRIS lolos
dengan biaya nol selama tiga hari. Di minggu yang sama, pengguna melapor
melihat voucher orang lain. Itu hanya terjadi di produksi, tidak pernah di
laptop siapa pun.

Dua bug itu bukan salah sintaks. Keduanya soal **bentuk kode**: cara memilih
perilaku, cara membuat objek, dan apa yang boleh disimpan sebuah objek yang
dipakai bersama.

**Pertanyaan pemantik:** bagaimana kamu menambah perilaku baru, membuat
objek yang rumit, dan membungkus kerja tambahan tanpa mengutak-atik kode yang
sudah jalan?

## Gambaran besar

```
  memilih cara kerja      ──► Strategy       ← K1
  membuat objek           ──► Factory        ← K2
  menyusun objek rumit    ──► Builder        ← K3
  satu objek untuk semua  ──► Singleton      ← K4  (jangan simpan data request)
  menambah kerja di luar  ──► Decorator/Proxy ← K5
  memberi tahu pihak lain ──► Observer       ← K6 [S]
  kerangka tetap, isi beda ─► Template Method ← K7 [S]
```

Pola bukan tujuan. Ia nama bersama untuk bentuk kode yang berulang, supaya
saat melihat `@Bean`, `@Service`, atau `ResponseEntity.ok()...build()` kamu
tahu apa yang sedang dilakukan, dan kenapa.

## Catatan mentor
TODO(mentor): cerita insiden nyata (mis. biaya transaksi nol karena `else`
terakhir, atau data pengguna tertukar karena field di service singleton).

## Rujukan
- Effective Java (Joshua Bloch): bab tentang static factory dan builder.
  TODO(verify): nomor bab
- Dokumentasi Spring: bean scope dan event. TODO(verify): URL
