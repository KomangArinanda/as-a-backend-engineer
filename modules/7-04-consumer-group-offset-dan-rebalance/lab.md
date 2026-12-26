# Tugas mandiri (Lab 6.4, 6.5, 6.18, dan percobaan consumer)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/7-04` (dari Persiapan di `index.md`). Kafka lab dari 7-01 harus hidup. `A`, `kc`, `nyala`,
`mati`, `lagi`, `mati2`, `api`, `buat`, `kirim`, `grup`, `hitung` harus terdefinisi. Jangan buka `aset/solusi/`:
itu acuan mentor. Jangan mengubah `order-events`: semua latihan memakai topik berawalan `lab-`. Variasi
konfigurasi diberikan lewat argumen `nyala` (mis. `--spring.kafka.listener.ack-mode=RECORD`), bukan dengan
mengedit `application.properties`, sampai langkah 7.

## Hasil akhir
`PemrosesPesanan` meng-commit sesudah proses lewat `acknowledge()`. `application.properties` memuat
`ack-mode` `manual_immediate`, `immediate-stop=true`, dan `CooperativeStickyAssignor`. Lima tabel bukti
(concurrency, commit, rebalance, timeout, shutdown) di `HASIL.md`. Topik `lab-*` dan grup `g-*` sudah dihapus,
`order-events` tetap 3 partisi dan kosong, dan `app.log` kecil.

## Aturan yang harus berlaku
| Hal | Aturan |
|---|---|
| Ack | `ack.acknowledge()` dipanggil **sesudah** `jejak.proses(...)`, hanya kalau `ack != null` |
| Mode | `spring.kafka.listener.ack-mode=manual_immediate`, tanpa `enable-auto-commit=true` |
| Berhenti | `spring.kafka.listener.immediate-stop=true` |
| Rebalance | `partition.assignment.strategy` berisi `CooperativeStickyAssignor` |
| Berkas bantu | `JejakLab` dan `ProduserController` tidak diubah |

## Langkah
1. **Keadaan awal.** `nyala > /dev/null; mati; sh $A/uji.sh` (kurang lebih dua menit). Catat baris `GAGAL` dan
   kenapa. Konfigurasi akhir belum ada, jadi beberapa baris pasti gagal.
2. **Lab 6.4, concurrency.** Ulangi percobaan K1 dengan 60 record, 3 partisi, 100 ms per record, `concurrency`
   1, 3, 5. Tambah satu baris: dua instance (`nyala` dan `lagi`, group yang sama, `concurrency=2` tiap instance).
   Tabel `## Concurrency`: konfigurasi, `durasi_ms`, thread dan partisinya, jumlah anggota yang
   `#PARTITIONS 0` (`--members`). Jelaskan satu kalimat: kenapa 5 tidak lebih cepat dari 3.
3. **Lab 6.5, ack manual.** Isi `TODO(lab)` di `PemrosesPesanan` (satu baris), `nyala > /dev/null; mati`
   (kompilasi, dan `crash.sh` memakai port yang sama), lalu `crash.sh` untuk `BATCH`,
   `RECORD`, `MANUAL`, `MANUAL_IMMEDIATE`, auto-commit (`--spring.kafka.consumer.enable-auto-commit=true`), ack
   sebelum proses (`--lab.ack-awal=true --lab.crash-titik=sebelum`), dan ack sesudah dengan
   `--lab.crash-titik=sebelum`. Tabel `## Commit`: konfigurasi, offset ter-commit setelah crash, `total`,
   `unik`, `ganda`, `hilang` (20 dikurangi `unik`), semantics (at-most atau at-least). Tambah satu run
   `--lab.gagal-order=o-00003` (K3) dan catat `durasi_ms`, baris `ERROR`, dan offset akhir.
4. **Rebalance.** Ulangi K4 (4 partisi, eager dan cooperative). Tabel `## Rebalance`: assignor, partisi yang
   dilepas A saat B bergabung, partisi yang dilepas A saat B berhenti rapi, jumlah baris `revoked` per
   anggota. Tambah satu kalimat: kapan `lost` muncul (K5) dan apa akibatnya untuk record.
5. **Lab 6.18, `max.poll.interval.ms`.** Ulangi K5: 12 record, 2000 ms per record, `max.poll.interval.ms=6000`,
   `max.poll.records` 5 dan 2. Tabel `## Timeout`: `max.poll.records`, `unik`, `ganda`, ada atau tidak `poll
   timeout`, offset akhir. Lalu hitung untuk checkout nyata: pemanggilan gateway terburuk 3 detik per
   record, `max.poll.interval.ms` bawaan: berapa `max.poll.records` maksimal yang kamu izinkan dan kenapa
   kamu memberi ruang (satu kalimat). Satu run pembekuan (`kill -STOP`) dan selisih detik sampai A mengambil
   partisi.
6. **Shutdown.** Ulangi K6 (`biasa`, `langsung`, `kill`) pada 80 record x 250 ms. Tabel `## Shutdown`: skenario,
   detik sampai berhenti, `selesai sebelum berhenti`, offset ter-commit, `ganda`.
7. **Konfigurasi akhir.** Tulis blok di `application.properties` sesuai tabel Aturan, kompilasi ulang
   (`nyala`), dan jalankan satu consumer: baris `ConsumerConfig values` di `app.log` harus memuat strategi
   cooperative, dan `ack-mode` manual berlaku tanpa argumen.
8. **`HASIL.md`** (kata sendiri), lima bagian tadi. Tambahkan satu paragraf: sampai mana jaminan consumer
   yang kamu bangun (apa yang masih bisa ganda, apa yang masih bisa hilang), dan apa yang diserahkan ke 7-05
   (idempotency) dan 7-06 (record yang gagal terus).
9. **Bersihkan.**
   ```
   mati; mati2; rm -f app.log app2.log uji-app.log diproses.txt
   kc kafka-topics.sh --delete --topic 'lab-.*' --bootstrap-server kafka:9092
   for g in $(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list | grep '^g-'); do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g; done
   sleep 5; kc kafka-topics.sh --list --bootstrap-server kafka:9092
   ```
   Hapus juga topik atau grup lain yang kamu buat. Penghapusan topik berjalan di latar belakang.
10. **Periksa.** `nyala > /dev/null; mati; sh $A/uji.sh` harus mencetak delapan baris `ok`.

## Petunjuk khusus modul
- `IllegalStateException: No Acknowledgment available as an argument`: "Siapa yang mengisi parameter
  `Acknowledgment`, dan apa yang membedakan `@Header(..., required = false)` dari argumen biasa?"
- `CURRENT-OFFSET` tetap `-` padahal consumer sudah membaca semuanya: "Mode apa yang aktif, dan siapa yang
  harus memanggil `acknowledge()` di mode itu?"
- Dua consumer tidak membagi partisi: "Apa `group.id` masing-masing, dan apa yang tertulis di
  `partitions assigned` di kedua log?"
- `crash.sh` selalu `ganda=0` atau `hilang`: "Titik `crash-titik` yang mana dan `ack-awal` aktif atau tidak
  di run pertama dan kedua?"
- Run kedua `crash.sh` tidak membaca apa pun: "Berapa lama partisi masih dipegang consumer yang mati, dan
  setting mana yang menentukannya?"
- Consumer berputar di record yang sama tanpa error: "Berapa lama satu batch, dan di mana
  `max.poll.interval.ms` tertulis di `ConsumerConfig values`?"
- Jam di log tidak cocok dengan prediksi: "Berapa run yang kamu ulang, dan apakah `nyala` lama (kompilasi) ikut
  terhitung?"
