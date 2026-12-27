# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/7-08` (dari Persiapan di `index.md`). Kafka lab dari 7-01 harus hidup. `A`, `kc`, `nyala`,
`nyalaC`, `mati`, `matiC`, `api`, `apiC`, `lag`, `baca` harus terdefinisi. Jangan buka `aset/solusi/`: itu acuan
mentor. Jangan mengubah `order-events`: semua latihan memakai topik berawalan `lab-`. Konfigurasi sementara
diberikan lewat argumen `nyala` atau `nyalaC` (mis. `--lab.group=...`).

## Hasil akhir
Consumer lag yang bisa kamu baca dan jelaskan per partisi di CLI dan Kafka UI; metrik consumer terbaca di
`/actuator/metrics`; skrip `alert-lag.sh` yang membedakan sehat, mengejar, macet, dan tidak tahu; `Jejak.java`
yang membawa correlation id dari request, lewat header record, sampai log consumer; empat bagian bukti di
`HASIL.md`. Topik dan group `lab-*` sudah dihapus, `order-events` tidak tersentuh, dan log kecil.

## Aturan yang harus berlaku
| Hal | Aturan |
|---|---|
| Ambang alert | `alert-lag.sh <group> <ambang> [jumlah-cek=3] [jeda=5]`; lag dihitung dari semua partisi, `-` memakai `LOG-END-OFFSET` |
| Kode keluar | `0` sehat, `1` alert (di atas ambang di semua cek dan tidak turun), `2` peringatan (di atas ambang tetapi turun), `3` tidak tahu (grup tidak terbaca) |
| Header record | `correlation-id` (teks) dan `traceparent` (`00-<32 hex>-<16 hex>-01`); tanpa MDC, tanpa header |
| MDC consumer | kunci `correlationId` dan `traceId`; dipasang sebelum record diproses, dihapus sesudahnya |
| Konfigurasi | `management.endpoints.web.exposure.include=health,metrics` dan pola log yang menampilkan `correlationId` dan `traceId` di `application.properties` |

## Langkah
1. **Keadaan awal.** `nyala`, lalu `nyalaC --lab.topik=lab-lag --lab.group=pemroses` (topik 3 partisi). Dengan
   jeda 50 ms kirim 600 event. Buka Kafka UI dan CLI bersamaan dan pastikan angkanya cocok (K1).
2. **Lag per partisi.** Di `HASIL.md`, `## Lag`: tabel kurang lebih sepuluh baris (waktu relatif,
   lag per partisi dari `lag`, lag total, keadaan group) untuk tiga kejadian berurutan: (a) consumer lambat
   dengan trafik tersebar, (b) trafik dengan satu key (`kunci=...`) sehingga satu partisi timpang, (c)
   consumer dimatikan 20 detik lalu dihidupkan lagi (lihat group `Empty`, lag diam, lalu turun). Catat
   di tiap baris partisi mana yang `-` dan kenapa, dan satu kalimat: jumlah record `LOG-END-OFFSET` yang tidak
   tampil di `--describe` saat group `Empty`.
3. **Metrik.** Tambah `management.endpoints.web.exposure.include=health,metrics` ke
   `application.properties`. Nyalakan consumer, kirim 400 event berkey sama dengan jeda 50 ms. Di
   `## Metrik`: nilai `records.lag.max` per partisi dan `last.poll.seconds.ago` saat itu, bandingkan
   dengan `lag`, jelaskan dua perbedaan (sumber dan waktu), dan catat kapan metrik itu `NaN` setelah
   consumer mengejar.
4. **Alert.** Tulis `alert-lag.sh` di folder kerja sesuai tabel aturan. Jalankan di empat keadaan dan
   isi `## Alert`: perintah, keluaran, kode keluar, dan satu kalimat kenapa kodenya benar. (a) group sehat
   (lag 0). (b) consumer lambat mengejar (`2`). (c) consumer mati dengan backlog (`1`). (d) group yang tidak
   ada (`3`). Tulis ambang untuk consumer yang memproses kurang lebih 20 record per detik dan
   toleransi keterlambatan dua menit, beserta hitungannya.
5. **Jejak.** Isi `Jejak.java` (`headerKeluar`, `pasangMdc`, `bersihkanMdc`) dan tambahkan pola log
   ke `application.properties` yang mencetak `correlationId` dan `traceId`. Jalankan `bangun` dan nyalakan
   ulang kedua aplikasi. Kirim dua request berbeda dengan `X-Correlation-Id` berbeda untuk order yang
   sama (`jumlah=1`). Di `## Jejak`: keluaran `grep` kedua id di `app.log` dan `consumer.log`, header record
   dari `baca`, dan satu paragraf: kenapa `eventId` tidak cukup untuk memisahkan dua request itu. Kirim
   juga satu record tanpa header (mis. lewat `kafka-console-producer`) dan tulis apa yang terlihat di log.
6. **`HASIL.md`** (kata sendiri), empat bagian: `## Lag`, `## Metrik`, `## Alert`, `## Jejak`. Tambahkan
   satu paragraf: tiga sinyal yang kamu pasang di checkout (CLI atau UI, metrik, alert) dan apa yang
   masing-masing **tidak** bisa kamu lihat.
7. **Bersihkan.**
   ```
   mati; matiC; rm -f app.log consumer.log
   kc kafka-topics.sh --delete --topic 'lab-.*' --bootstrap-server kafka:9092
   for g in $(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list | grep -E '^(al|bi|bi2|hot|jejak|met|pemroses|konfirmasi|uji-.*)$'); do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g; done
   sleep 5; kc kafka-topics.sh --list --bootstrap-server kafka:9092
   ```
   Penghapusan topik berjalan di latar belakang. Grup yang masih punya member tidak bisa dihapus: matikan dulu.
8. **Periksa.** `nyala && sh $A/uji.sh` harus mencetak sepuluh baris `ok`.

## Petunjuk khusus modul
- `lag` mencetak `-` di `CURRENT-OFFSET`: "Apakah group itu sudah pernah commit pada partisi tersebut? Apa yang
  membuat consumer commit?"
- Total lag tidak sama dengan jumlah `LAG` yang tampil: "Partisi mana yang tidak ada di daftar, dan
  kenapa? Bandingkan dengan `kafka-get-offsets.sh`."
- `/actuator/metrics` mengembalikan 404 atau hanya `health`: "Apakah endpoint `metrics` ada di
  `exposure.include`, dan apakah aplikasi sudah dinyalakan ulang sesudah menambahnya?"
- Metrik per partisi 404 padahal consumer membaca: "Sudah berapa lama sejak consumer mulai? Lihat K3."
- `alert-lag.sh` mencetak `OK` padahal ada backlog: "Apa yang dicetak `lag pemroses` kalau kamu
  jalankan sendiri, dan apa yang skripmu lakukan dengan `-` dan dengan galat?"
- `cid=` kosong di log consumer: "Header ada di `baca`? Interceptor terdaftar? Nama kunci MDC di kode dan
  di pola log sama?"
- `cid=` kosong di log producer: "Siapa yang memasang MDC pada request HTTP, dan di thread mana `send()`
  dipanggil?"
- `uji.sh` gagal di alert: "Jalankan `sh alert-lag.sh <group> 50 2 1` sendiri dan lihat kode keluarnya
  dengan `echo $?`."
