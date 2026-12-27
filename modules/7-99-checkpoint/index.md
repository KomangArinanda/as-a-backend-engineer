---
id: 7-99
title: "Checkpoint Track 7: Checkout Event-Driven End to End dan ADR Kesiapan"
summary: Penilaian terpadu Track 7 (gerbang 4), satu layanan checkout event-driven yang jalan tetapi bermasalah di tujuh titik lintas modul (key, producer, ack, dedup, retry, dual-write, metrik), kamu mendiagnosis dengan bukti CLI, log, dan tabel, memperbaiki yang paling berdampak, lalu menulis peta keputusan gejala ke modul dan ADR kesiapan event-driven.
track: 7
level: W
env: any
est_time: 300m
prereqs: [7-01, 7-02, 7-03, 7-04, 7-05, 7-06, 7-07, 7-08, 7-09]
status: draft
---

# Checkpoint Track 7: Checkout Event-Driven End to End dan ADR Kesiapan

Folder modul: `modules/7-99-checkpoint/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, PostgreSQL, dan Kafka mengikuti tabel "Versi referensi" di `README.MD`.

**Ini bukan modul konsep baru.** Ini gerbang 4: kamu bekerja sendiri, tanpa dituntun langkah demi langkah.
Kamu menerima satu **tiket insiden** berisi tujuh gejala dari tujuh tim, dan satu aplikasi checkout yang
**jalan**: order tersimpan, event terbit, consumer memproses. Tujuh titik di dalamnya salah, masing-masing
berasal dari satu modul Track 7. Tugasmu: diagnosis dengan bukti (CLI Kafka, Kafka UI, log, tabel), perbaiki yang paling
berdampak, tulis **peta keputusan** "gejala ke modul" dan **ADR kesiapan** event-driven. Yang dinilai bukan hanya
"gejala hilang", tetapi apakah kamu tahu **apa yang dijamin dan apa yang tidak**. Dua konsep: `k1-peta-gejala.md`
(dari gejala ke bukti ke modul) dan `k2-adr-kesiapan.md` (apa isi ADR kesiapan).

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan Docker Compose. Windows: pakai WSL2.
Butuh Kafka lab dari 7-01 (`~/labs/kafka`, listener `EXTERNAL` `localhost:59092`, Kafka UI `localhost:58085`) dan
PostgreSQL dari 3-01 (`~/labs/db`, port `55432`). Aplikasi lab membuka port `58081`. Unduhan Maven pertama bisa
makan beberapa menit.

**Catatan untuk agen (mentor):**
- Blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi.
- **Jangan membuka atau membacakan** `aset/awal/`, `aset/solusi/`, `aset/uji.sh`, `aset/breakit/`, dan bagian "Kunci
  temuan" di `review.md`. Itu kunci jawaban. Mentee boleh membaca `~/labs/spring/7-99/src` (kode itu miliknya), tetapi
  membaca kode saja belum cukup: yang dinilai adalah **bukti dari sistem yang berjalan** dan alasan prioritas.
- Gerbang 4 lulus bila mentee menyelesaikan dengan **petunjuk level 1 dan 2 saja** (`protocol/gates.md`,
  tangga di `protocol/messaging.md`). Catat tiap petunjuk di `progress.md`. Diam beberapa menit itu bagian dari uji.
- Jangan mengulang materi tiap modul. Bila mentee tidak ingat sebuah konsep, tunjuk modulnya: itu juga hasil
  checkpoint ("modul mana yang goyah").
- `uji.sh` memakai kunci kegagalan tetap. Waktu dan angka lag bisa berbeda di mesin mentee.
- `TODO(mentor)`: cerita insiden nyata event-driven (event hilang saat deploy, atau saldo ganda sesudah replay).

## Persiapan (mentor atau mentee, sekali per percobaan)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README. Kafka lab dan PostgreSQL harus hidup.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-99-checkpoint/aset
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
cd ~/labs/kafka && docker compose up -d --wait
cd ~/labs/db && docker compose up -d --wait
bash $A/siapkan.sh
```
`siapkan.sh` membuat database `idpcheckpoint` dan folder `~/labs/spring/7-99` berisi aplikasi `checkout`. Ia aman diulang
tetapi **membuang** database dan folder itu dulu. Di akhir ia mencetak `lab 7-99 siap`. Di tiap terminal baru:
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-99-checkpoint/aset
. $A/bantu.sh
```
`bantu.sh` memuat fungsi: `nyala [argumen]` (kompilasi dan jalankan aplikasi), `mati`, `api`, `ulang` (kosongkan tabel,
topik `lab-cp-*`, dan group `g-cp`), `kc` (CLI Kafka), `pm` (psql), `lag`, `urutan`, `jumlah`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-peta-gejala.md` (gejala, bukti, modul), `k2-adr-kesiapan.md` (isi ADR) |
| 4 Tugas mandiri | `lab.md` (tiket insiden, aturan main, deliverable). Petunjuk berjenjang ada di `petunjuk-mentor.md` (hanya mentor) |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` (menjalankan penilai, kunci temuan) |
| 7 Debrief | `debrief.md` (jelaskan balik, transfer, rubrik penilaian) |

## Masalah

Senin pagi, tujuh tim membuka tiket dari arah berbeda. Finance: beberapa order tercatat dua kali setelah operasi
mengulang pembacaan topik. Support: order yang dibuat sebelum deploy Jumat tidak pernah dipenuhi, tanpa error satu pun.
Penagihan: event untuk order yang tidak ada. SRE: satu partisi lag naik sejak pagi dan restart tidak membantu.
Analitik: event satu order tiba terbalik. Audit: apakah event bisa hilang saat broker gagal? Dan tidak seorang pun tahu
lag consumer sampai pelanggan mengeluh.

Tidak ada satu komponen yang rusak total. Setiap gejala punya penyebab di lapisan berbeda, dan beberapa saling menutupi:
satu perbaikan membuka gejala berikutnya.

**Pertanyaan pemantik:** kalau kamu hanya diberi gejala, bukti apa yang membedakan penyebab yang mirip, mana yang
diperbaiki lebih dulu, dan apa yang tetap tidak dijamin walau semuanya sudah benar?

## Gambaran besar

```
  checkout (order + event)           Kafka                          fulfillment (consumer)
 +------------------------+     +----------------+     +--------------------------------------+
 | INSERT orders          |     | lab-cp-orders  |     | terima -> proses -> ack              |
 | kirim OrderCreated  ---|---->| 3 partisi      |---->|   processed_event + fulfillment      |
 |  (key? acks? atomik?)  |     | .DLQ           |     |   gagal? retry, DLQ, atau menyumbat? |
 +------------------------+     +----------------+     +--------------------------------------+
      7-02, 7-03, 7-09               7-01, 7-02                 7-04, 7-05, 7-06
                         7-07 (tes) dan 7-08 (lag, metrik) mengamati semuanya
```
Urutan kerja yang diuji:
1. **Klasifikasi** tiap gejala: data hilang, data ganda, menyumbat, atau hanya salah urut atau buta.
2. **Bukti** dari sistem yang berjalan, bukan dari membaca kode (K1).
3. **Perbaikan** satu per satu, dengan bukti sebelum dan sesudah.
4. **ADR kesiapan** (K2): jaminan, batas at-least-once, rencana rollback dan replay, risiko yang diterima.

## Catatan mentor
TODO(mentor): kisah nyata "semua komponen terlihat sehat tetapi event hilang", dan kasus ADR yang tidak pernah
menyebut apa yang tidak dijamin.

## Rujukan
- Modul 7-01 sampai 7-09: semua rujukan di modul masing-masing berlaku.
- Dokumentasi Apache Kafka, bagian Design (message delivery semantics). TODO(verify): URL
- Format ADR: lihat `7-01` K5 (ADR memilih broker).
