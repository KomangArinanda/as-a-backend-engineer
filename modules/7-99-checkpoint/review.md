# Review hasil

Dijalankan di `~/labs/spring/7-99` (laptop atau VPS) setelah mentee selesai. `REPO` dan `A` harus terisi, `. $A/bantu.sh`
sudah dimuat, Kafka lab dan PostgreSQL hidup. Perintah pada tabel hanya membaca. Blok "Jalankan" memanggil penilai, yang
mengosongkan tabel lab dan menghapus topik `lab-cp-*` milik mentee, dan memakan kurang lebih tiga menit.

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/7-99
mati
sh $A/uji.sh > uji.log 2>&1; echo "uji: $?"
tail -12 uji.log
```
`uji.sh` menyalakan aplikasi mentee dan memeriksa tujuh perilaku. Empat laporan wajib (L1 sampai L4) menentukan hasil.
Tiga laporan saran (L5 sampai L7) dilaporkan `BELUM` bila belum diperbaiki, dan itu boleh bila ADR menjelaskannya.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Penilai lolos | (keluaran `uji` di atas) | `uji: 0` dan baris terakhir `UJI LOLOS: ...` |
| Enam pemeriksaan wajib hijau | `grep -c '^ok .*\[wajib\]' uji.log` | `6` |
| Tidak ada yang gagal | `grep -c '^GAGAL' uji.log` | `0` |
| Berkas lengkap | `ls DIAGNOSA.md PETA.md ADR-007-kesiapan.md \| wc -l \| tr -d ' '` | `3` |
| Tujuh diagnosis | `grep -cE '^## L[1-7]' DIAGNOSA.md` | `7` |
| Bukti dari CLI, bukan dari kode | `grep -cE 'kafka-(consumer-groups\|console-consumer\|get-offsets)' DIAGNOSA.md` | `3` atau lebih |
| Peta keputusan | `grep -cE '^\|' PETA.md` | `11` atau lebih (judul, pemisah, sembilan baris) |
| Sepuluh bagian ADR | `grep -cE '^## (Status\|Konteks\|Dijamin\|Tidak dijamin\|Batas at-least-once\|Rencana rollback dan replay\|Observabilitas\|Risiko dan utang\|Alternatif ditolak\|Konsekuensi)$' ADR-007-kesiapan.md` | `10` |
| Klaim menyebut bukti | `grep -ci 'bukti' ADR-007-kesiapan.md` | `3` atau lebih |
| Utang tertulis untuk tiap `BELUM` | `echo "BELUM=$(grep '^BELUM' uji.log \| grep -oE 'L[567]' \| sort -u \| wc -l \| tr -d ' ') utang=$(sed -n '/^## Risiko dan utang/,/^## Alternatif/p' ADR-007-kesiapan.md \| grep -oE 'L[567]' \| sort -u \| wc -l \| tr -d ' ')"` | `utang` sama atau lebih besar dari `BELUM` (jumlah laporan unik) |
| ErrorHandlingDeserializer utuh | `grep -c ErrorHandlingDeserializer src/main/resources/application.properties` | `1` |
| Primary key skema utuh | `grep -c 'PRIMARY KEY' src/main/resources/schema.sql` | `4` |
| Validasi racun utuh | `grep -c DataTidakValidException src/main/java/lab/idp/checkout/PemrosesEvent.java` | `1` atau lebih |
| Tanpa `Thread.sleep` | `grep -rl 'Thread.sleep' src \| wc -l \| tr -d ' '` | `0` |
| Tanpa sisa berkas | `find src -name '*.asli' -o -name '*.bak' \| wc -l \| tr -d ' '` | `0` |
| Tanpa proses tersisa | `pgrep -f CheckoutApplication \| wc -l \| tr -d ' '` | `0` |

Pertanyaan lisan: minta mentee memilih satu laporan dan menunjukkan di terminal bukti **sebelum** dan **sesudah** (perintah
yang sama, angka berbeda). Bila perlu, ulang dengan perintah sabotase di `break-it.md`.

## Kunci temuan (hanya mentor, jangan tunjukkan sebelum mentee selesai)

| L | Gejala | Lokasi di `aset/awal/` | Akar masalah | Bukti pembeda | Modul | Perbaikan | Status |
|---|---|---|---|---|---|---|---|
| L1 | Efek ganda | `PemrosesEvent.java` | `catatJikaBaru` tidak dipanggil: tanpa dedup | `/kirim-ganda`: 2 baris `fulfillment`, `dedup=0` | 7-05 | panggil `catatJikaBaru("g-cp", eventId)` di `proses` (satu transaksi), lewati bila `0` | wajib |
| L2 | Hilang, lag 0 | `PemrosesPesanan.java` | `ack.acknowledge()` sebelum `proses` | mati paksa sebelum commit: offset maju, efek tidak ada | 7-04 K3, 7-05 K3 | `proses` dulu, `acknowledge()` sesudah kembali | wajib |
| L3 | Event untuk order tak ada | `OrderService.java` (`terbitkan`) | `kafka.send` di dalam transaksi, tanpa outbox | `gagal=true`: `orders=0` tetapi offset topik naik | 7-09 K1, K2 | `outbox.tulis(...)` di `terbitkan`; poller sudah ada | wajib |
| L4 | Partisi macet, log sunyi | `KonfigurasiError.java` | `FixedBackOff` tanpa batas, tanpa recoverer | `--describe`: `current -`, lag diam; 0 baris `ERROR` | 7-06 K1 sampai K3 | backoff terbatas, `DeadLetterPublishingRecoverer` ke `.DLQ`, `setCommitRecovered(true)`, `DataTidakValidException` tidak dapat diulang | wajib |
| L5 | Urutan patah | `PenerbitEvent.java` | key = `eventId`, bukan agregat | `print.key`: key unik tiap record, order tersebar di partisi | 7-02 K1, K2 | `kafka.send(topik, agregat, e)` | saran |
| L6 | Event bisa hilang saat failover | `application.properties` | `acks=1` dan `enable.idempotence=false` | blok `ProducerConfig` di log | 7-03 K1, K2 | hapus dua baris (bawaan `all` dan idempotence aktif) | saran |
| L7 | Buta | `application.properties` | `/actuator/metrics` tidak diekspos | `/actuator/metrics` `404` | 7-08 K3, K4 | `management.endpoints.web.exposure.include=health,metrics` | saran |

Catatan penilai: L2 sengaja menutupi L4: dengan ack sebelum proses, offset record racun sudah ter-commit sehingga `lag` tidak
mencerminkan sumbatan, dan setelah L2 dibetulkan sumbatan L4 baru terlihat jelas (`CURRENT-OFFSET -`). Setelah L3 diperbaiki
(outbox), L5 dan L6 hanya terlihat lewat poller: itu disengaja, kunci dan konfigurasi hidup di `PenerbitEvent` yang dipakai
kedua jalur. Mentee yang mengubah `/pesan`, `/urut`, atau alat bantu lain untuk meloloskan uji = pelanggaran.
