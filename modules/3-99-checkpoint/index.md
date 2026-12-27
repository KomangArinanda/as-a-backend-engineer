---
id: 3-99
title: "Checkpoint Track 3: Insiden Database di Layanan Transaksi"
summary: Penilaian terpadu Track 3 (gerbang 4), satu insiden realistis di layanan transaksi yang menggabungkan skema, EXPLAIN, index, SQL lanjutan, dan locking tanpa petunjuk per langkah, ditutup dengan laporan insiden, ADR, dan skrip perbaikan yang bisa diulang.
track: 3
level: W
env: any
est_time: 240m
prereqs: [3-01, 3-02, 3-03, 3-04, 3-05, 3-06, 3-07]
status: draft
---

# Checkpoint Track 3: Insiden Database di Layanan Transaksi

Folder modul: `modules/3-99-checkpoint/`. Setiap berkas maksimal 200 baris.
Versi PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Ini bukan modul konsep baru.** Ini gerbang 4: kamu bekerja sendiri, tanpa dituntun
langkah demi langkah. Kamu menerima satu **tiket insiden** berisi gejala, bukan
daftar masalah. Tugasmu mendiagnosis dengan bukti, memperbaiki dengan cara yang
benar, lalu menulis laporan. Mentor menilai dengan rubrik (di `debrief.md`).
Modul ini hanya membaca ulang keterampilan 3-01 sampai 3-07. Satu-satunya berkas
konsep, `k1-peta-keputusan.md`, adalah peta "dari gejala ke alat" yang kamu pakai
sebagai kerangka berpikir.

**Lingkungan:** `env: any`. Laptop atau VPS dengan Docker. Windows: pakai WSL2.
Server dari 3-01 di `~/labs/db` harus jalan, dengan `transactions` 2.000.000 baris
di database `idplab` (kondisi akhir 3-05 dan seterusnya: hanya primary key). Data
insiden hidup di database terpisah `idpcheck`, dibangun dari salinan `idplab`
(cara yang sama dengan `idpmodel` dan `idpconc`). `idplab` tidak diubah.

**Catatan untuk agen (mentor):**
- Blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi.
- Persiapan di bawah sengaja tidak menjelaskan isinya. **Jangan membuka atau
  membacakan `aset/insiden.sql`**: itu kunci jawaban. Kunci temuan untuk mentor
  ada di `review.md` bagian "Kunci temuan". Jangan tunjukkan sebelum mentee selesai.
- Gerbang 4 lulus bila mentee menyelesaikan skenario dengan **petunjuk level 1 dan 2
  saja** (lihat `protocol/gates.md` dan tangga di `protocol/messaging.md`).
  Catat tiap petunjuk yang diberikan, per temuan, di `progress.md`.
- Jangan menolong lebih cepat dari tangga. Diam beberapa menit itu bagian dari uji.
- Angka waktu mentee berbeda. Yang deterministik dan boleh dicocokkan persis:
  hitungan baris, hasil query laporan, dan keadaan constraint (lihat `review.md`).
- `TODO(mentor)`: cerita insiden nyata dari pengalaman sendiri untuk dibuka di awal.

## Persiapan (mentor atau mentee, sekali per percobaan)

Dari root repo, salin aset ke folder lab, lalu bangun database insiden:
```
cp -R modules/3-99-checkpoint/aset/. ~/labs/db/sql/
cd ~/labs/db
bash sql/siapkan.sh
source sql/uji.sh
```
Kalau `siapkan.sh` berhenti dengan `server closed the connection unexpectedly` (terlihat sekali di percobaan kami, penyebab belum diketahui), ulangi saja. `siapkan.sh` aman diulang: ia membuang dan membangun ulang `idpcheck` dari nol.
Ia butuh `idplab` tanpa sesi lain yang terhubung (tutup `psql` yang masih terbuka
di `idplab`). Kalau gagal, pesannya menyebut penyebabnya. Waktu kurang lebih
10 sampai 30 detik. Di akhir ia mencetak `idpcheck siap`. `uji.sh` memuat dua
fungsi bantu (`pc` untuk `psql` ke `idpcheck`, `xq`) dan `flash` dari tim QA;
ketik ulang `source sql/uji.sh` di tiap terminal baru.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-peta-keputusan.md` (satu konsep: peta gejala ke alat) |
| 4 Tugas mandiri | `lab.md` (tiket insiden, aturan main, deliverable). Petunjuk berjenjang ada di `petunjuk-mentor.md` (hanya mentor) |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` (pemeriksaan, kunci temuan) |
| 7 Debrief | `debrief.md` (jelaskan balik, transfer, rubrik penilaian) |

## Masalah

Senin pagi, tiga tim membuka tiket yang sama dari arah berbeda. Finance:
"total pencairan November tidak cocok dengan bank, dan ada merchant yang muncul
dua kali." Support: "dua merchant punya angka sama persis, tapi hanya satu masuk
tiga besar." SRE: "dashboard melambat, satu laporan makan sembilan detik, dan
endpoint flash sale menggantung sejak pagi." Tidak ada satu deploy yang jelas
bersalah. Tidak ada satu error yang menunjuk akar masalahnya.

Insiden nyata jarang punya satu penyebab. Biasanya ada beberapa masalah kecil
yang berdiri berdampingan, masing-masing punya gejala sendiri, dan satu perbaikan
cepat yang salah bisa menutupi yang lain. Pekerjaanmu: memilah gejala, mengumpulkan
bukti, memperbaiki akarnya, dan meninggalkan jejak yang bisa dipercaya tim.

**Pertanyaan pemantik:** kalau kamu hanya diberi gejala, apa yang kamu ukur
lebih dulu, dan bagaimana kamu tahu sebuah perbaikan benar, bukan sekadar membuat
gejalanya diam?

## Gambaran besar

```
  tiket insiden: gejala (laporan pengguna + metrik)
      ▼
  triase: mana yang merusak data, mana yang hanya lambat      ← K1 (peta gejala ke alat)
      ▼
  diagnosis dengan bukti: EXPLAIN, statistik, constraint,
  pg_stat_*, dua sesi                                          ← 3-02 sampai 3-07
      ▼
  perbaikan benar (bukan tambal sulam), uji, ulangi di basis baru
      ▼
  INSIDEN.md + ADR + perbaikan.sql yang bisa dijalankan ulang
```

Kerangka yang sama dengan kerja sungguhan: ukur dulu, tebak sesudahnya, ubah
satu hal, ukur lagi. Kamu boleh memakai semua materi modul sebelumnya. Kamu tidak
boleh meminta mentor menyebut masalahnya.

## Catatan mentor
TODO(mentor): cerita insiden nyata yang punya beberapa penyebab sekaligus, dan
satu contoh perbaikan "cepat" yang justru menambah masalah.

## Rujukan
- Modul 3-02 sampai 3-07: semua rujukan di modul masing-masing berlaku.
- Dokumentasi PostgreSQL: bab "Monitoring Database Activity" (`pg_stat_activity`,
  `pg_stat_user_indexes`) dan `ALTER TABLE` bagian `NOT VALID` dan `VALIDATE`. TODO(verify): URL
