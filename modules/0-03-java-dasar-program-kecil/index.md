---
id: 0-03
title: "Java Dasar: Variabel sampai Method"
summary: Mengenal variable dan tipe data, operator, if, loop, method, array, serta class dan object, lalu menulis program kasir kecil satu berkas yang dijalankan di terminal.
track: 0
level: W
env: any
est_time: 270m
prereqs: [0-02]
status: draft
---

# Java Dasar: Variabel sampai Method

Folder modul: `modules/0-03-java-dasar-program-kecil/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`. Terminal dan JDK yang sudah dipasang di modul 0-02. Tidak perlu Maven, IDE,
atau server. Semua latihan berada di `~/labs/dasar/0-03`.

**Bahasa:** modul ini menyapa mentee dengan "Anda" dan memakai istilah teknis dalam bahasa Inggris.

**Cakupan:** pengantar. Perbandingan objek, batas angka, `record`, interface, collections, dan penanganan
exception dibahas di modul 2-01; jangan dibawa ke sini.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-variabel-dan-tipe-data.md`, `k2-operator.md`, `k3-if.md`, `k4-loop.md`, `k5-method.md`, `k6-array.md`, `k7-class-dan-object.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

Sebelum hands-on konsep pertama:
```
mkdir -p ~/labs/dasar/0-03/coba
```

**Catatan untuk agen:** satu konsep satu putaran. Jangan menyebutkan isi `aset/rusak.sh` sebelum mentee
mendiagnosis. Berikan path lengkapnya (hasil penggantian `<path-repo>`), dan apit dengan tanda kutip bila
mengandung spasi.

## Masalah

Seorang penjaga warung menghitung belanja pembeli dengan kalkulator: harga dikali jumlah, dijumlahkan satu
per satu, lalu dikurangi potongan bila belanjanya banyak. Saat antrean panjang, ia sering salah tekan atau
lupa aturan potongan. Program di modul 0-02 baru bisa menampilkan kalimat. Agar bisa membantu warung,
program harus bisa mengingat angka, menghitung, memilih, dan mengulang.

**Pertanyaan pemantik:** langkah apa saja yang Anda lakukan di kepala saat menghitung belanjaan sendiri?
(Tidak ada jawaban salah.)

## Gambaran besar

```text
 simpan data ──► hitung ──► pilih ──► ulangi ──► beri nama ──► kumpulkan ──► satukan
  variable      operator     if       loop       method        array        class
     K1            K2        K3        K4          K5            K6           K7
```

Di akhir modul Anda menulis sendiri program kasir yang memakai semuanya.

## Catatan mentor
TODO(mentor): program pertama Anda yang benar-benar dipakai orang lain.

## Rujukan
- Panduan belajar Java resmi: https://dev.java/learn/
