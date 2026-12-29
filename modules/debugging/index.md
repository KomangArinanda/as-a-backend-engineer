---
id: debugging
title: "Membaca error, log, dan debugger"
summary: Menemukan penyebab kesalahan program dari bukti, mulai dari stack trace, debugger (jdb dan IDE), dan log, sampai membuat contoh kecil dan bertanya dengan jelas.
track: 0
level: core
env: any
est_time: 240m
prereqs: [0-02, 0-03]
status: draft
---

# Membaca error, log, dan debugger

Folder modul: `modules/debugging/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`. Terminal dan JDK (sudah dipasang di modul 0-02). Tidak perlu Maven, Docker,
atau server. IDE bersifat pilihan. Semua latihan berada di `~/labs/dasar/debugging`.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-stack-trace.md`, `k2-debugger.md`, `k3-log.md`, `k4-mempersempit-dan-bertanya.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** jangan menyebutkan isi `aset/rusak.sh` atau bagian akar masalah sebelum mentee
mendiagnosis. Saat meminta mentee menjalankan berkas di `aset/`, berikan path lengkapnya (ganti
`<path-repo>`), dan apit dengan tanda kutip bila mengandung spasi.

## Masalah

Anda membuat program kecil untuk kasir kantin. Kemarin terasa baik-baik saja. Hari ini layar penuh tulisan
asing lalu program berhenti, atau program selesai dengan tenang tetapi angkanya tidak sesuai uang di laci.
Menebak lalu mengubah kode secara acak kadang berhasil, sering menambah masalah baru. Yang dibutuhkan
adalah cara mencari penyebab yang bisa diulang.

**Pertanyaan pemantik:** pernahkah ada benda di rumah yang tiba-tiba tidak berfungsi? Apa yang pertama
kali Anda periksa? (Tidak ada jawaban salah.)

## Gambaran besar

```text
 gejala ──► kumpulkan bukti ──► buat dugaan ──► uji dugaan ──► perbaiki ──► buktikan
            (stack trace,        (satu dulu)     (debugger, log,
             keluaran)                            contoh kecil)
```

Proses ini disebut debugging. Modul-modul berikutnya memakai cara yang sama untuk server dan database.

## Catatan mentor
TODO(mentor): cerita satu bug yang lama sekali Anda cari, dan apa petunjuk yang akhirnya membukanya.

## Rujukan
- Dokumentasi `jdb` dan `java.util.logging`: https://docs.oracle.com/en/java/javase/
