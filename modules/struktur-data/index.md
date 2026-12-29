---
id: struktur-data
title: "Struktur Data dan Big-O untuk Backend"
summary: Memilih List, Set, atau Map sesuai kebutuhan, memahami biaya pencarian dan Big-O lewat pengukuran, memperbaiki loop bersarang, dan mengenali hubungannya dengan index database.
track: 2
level: core
env: any
est_time: 300m
prereqs: [2-01, 2-02]
status: draft
---

# Struktur Data dan Big-O untuk Backend

Folder modul: `modules/struktur-data/`. Setiap berkas maksimal 200 baris. Versi Java mengikuti tabel
"Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Cukup terminal dan JDK. Tidak perlu Maven, Docker, atau database.
Folder kerja mentee: `~/labs/struktur-data`.

**Bahasa:** sapa mentee dengan "Anda", istilah teknis dalam bahasa Inggris.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-list-set-map.md`, `k2-biaya-pencarian-dan-big-o.md`, `k3-loop-bersarang-dan-index.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

**Catatan untuk agen:** jangan menyebutkan isi `aset/rusak.sh` atau akar masalah sebelum mentee mendiagnosis.
Ganti `<path-repo>` dengan path lengkap repo, apit dengan tanda kutip bila mengandung spasi.

## Masalah

Program toko Anda membuat laporan harian dalam sekejap ketika transaksinya seratus. Beberapa bulan kemudian
transaksinya seratus ribu, dan laporan yang sama membuat orang menunggu lama. Kodenya tidak berubah dan
hasilnya tetap benar. Yang berubah hanya jumlah data. Penyebab yang sering ditemui adalah cara program
menyimpan dan mencari data.

**Pertanyaan pemantik:** bagaimana Anda mencari satu nama di daftar hadir kertas, dan di kontak ponsel?
(Tidak ada jawaban salah.)

## Gambaran besar

```text
 kebutuhan data ──► pilih struktur ──► ukur dengan data kecil dan besar ──► perbaiki yang lambat
 (urut? unik?        (List, Set,        (hitung langkah dan waktu)           (ukur lagi, hasil harus sama)
  cari lewat apa?)    Map)
```

## Catatan mentor
TODO(mentor): contoh fitur yang pernah melambat karena data tumbuh, dan cara Anda menemukannya.

## Rujukan
- Dokumentasi Java Collections: https://docs.oracle.com/en/java/javase/
- PostgreSQL, bab Indexes: https://www.postgresql.org/docs/current/indexes.html
