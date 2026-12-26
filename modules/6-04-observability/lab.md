# Tugas mandiri (Lab 4.10 dan 4.18)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/6-04` (dari Persiapan di `index.md`). Fungsi `bangun`, `tunggu` dan variabel `A`
harus terdefinisi. Folder `latihan` dan `compose.override.yaml` dari K1 sampai K6 sudah dihapus.

## Hasil akhir
Layanan pesanan yang bisa bercerita: readiness mengikuti database, log JSON ber-`traceId` tanpa
rahasia, satu metrik bisnis, dan Compose dengan healthcheck. Plus `OBSERVABILITY.md`.

## Aturan yang harus berlaku
- Endpoint web Actuator yang terbuka hanya `health` dan `metrics`.
- Liveness tidak bergantung pada database. Readiness mengikuti database.
- Healthcheck service `app` di Compose memakai readiness.
- `traceId`: baca header `X-Trace-Id` (huruf, angka, `-`, maksimal 64), selain itu buat baru.
  Kirim balik di header yang sama. Log sukses **dan** log error membawanya.
- Log berformat ECS. Email dan nomor kartu tidak pernah tercetak.
- Counter `pesanan.dibuat` dengan tag `metode` saja, dan timer `pesanan.proses`.
- Deploy ulang tidak memutus request yang sedang diproses.

`uji.sh` mem-`pause` database lab dan men-deploy ulang container `app` lab. Jangan jalankan di
project lain.

## Langkah
1. **Lihat keadaan awal.**
  ```
  bangun && sh $A/uji.sh | tee sebelum.txt
  ```
2. **Lab 4.10, probe.** Atur endpoint dan health group. Tambahkan `healthcheck` di `compose.yaml`.
3. **Lab 4.10, jejak.** Buat filter `traceId`, nyalakan log ECS, bersihkan log dari rahasia.
4. **Metrik bisnis.** Tambah counter dan timer di jalur pesanan.
5. **Error.** Cek log saat gateway menolak (`total` 13). Siapa yang menulis log `ERROR`-nya?
6. **Buktikan.**
  ```
  bangun && sh $A/uji.sh | tee sesudah.txt
  ```
7. **Lab 4.18, review.** Baca `$A/review/compose-buruk.yaml`. Di `OBSERVABILITY.md` tulis minimal
   lima masalah: apa dampaknya dan apa perbaikannya. Lalu nilai `compose.yaml` milikmu dengan cara
   yang sama, termasuk `stop_grace_period`, batas memori, dan heap.
8. **`OBSERVABILITY.md`** (kata sendiri), tiga bagian:
   - `## Hasil`: tabel sebelum, sesudah, dan penyebabnya.
   - `## Review`: jawaban langkah 7.
   - `## Alert`: dua alert untuk layanan ini (ambang, jendela, pemilik, langkah pertama).

`sesudah.txt` harus sama persis dengan ini:

```text
endpoint terbuka=health,metrics env=404 heapdump=404
sehat    liveness=200 readiness=200
db-macet liveness=200 readiness=503
db-pulih readiness=200
compose  healthcheck=health/readiness status=healthy
trace    header-balik=ya log-sukses=2 id-jahat-diganti=ya
error    tanpa-traceId=0 dengan-traceId=1
log      json=ya rahasia=0
metrik   dibuat=+3 tag=metode timer=+3
deploy   status=201
```

`log-sukses=2` artinya dua baris log sukses (misalnya "diterima" dan "tersimpan"). Kalau kamu
mencatat satu atau tiga baris per pesanan, angkanya ikut beda, dan itu boleh.

## Petunjuk khusus modul
- `db-macet readiness=200`: "Apa saja isi group readiness bawaan?"
- `status=unhealthy`: "Apa jawaban `curl` dari dalam container, dan sudah cukupkah `start_period`?"
- `id-jahat-diganti=tidak`: "Kamu percaya header dari client sebanyak apa?"
- `tanpa-traceId` bukan nol: "Saat log error itu ditulis, apakah filtermu sudah selesai?"
- `rahasia` bukan nol: "Apa hasil `toString()` sebuah `record`?"
- `deploy status=000`: "Berapa lama Compose menunggu sesudah `SIGTERM`, dan sampai ke proses mana?"
