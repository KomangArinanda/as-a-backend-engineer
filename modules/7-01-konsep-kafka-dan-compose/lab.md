# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/kafka`.
Folder ini dipakai ulang oleh semua modul Track 7, jadi akhirnya harus berisi Kafka yang hidup.
`A`, `KAFKA_TAG`, dan fungsi `kc` dari Persiapan harus terdefinisi (`kc` di folder lab ini,
`cd ~/labs/kafka` dulu). Jangan buka `aset/compose.yaml`: itu acuan mentor.

## Hasil akhir
Kafka satu node KRaft dan Kafka UI jalan lewat Compose di `~/labs/kafka`, dengan listener
`INTERNAL` dan `EXTERNAL`, data di volume, topik `order-events` (3 partisi, kosong), plus
`HASIL.md` dan `ADR-001-broker.md`. Semua konfigurasi ada di berkas, bukan diketik ulang.

## Spesifikasi `compose.yaml`
| Bagian | Aturan |
|---|---|
| Project | `name: idpkafka`. Tanpa `version:` |
| Service `kafka` | image `apache/kafka` dengan tag dari `KAFKA_TAG` di `.env` (wajib, Compose berhenti kalau kosong), `hostname: kafka`, satu node `broker,controller` |
| Listener | `INTERNAL` `:9092` diiklankan `kafka:9092` (juga antar-broker), `EXTERNAL` `:59092` diiklankan `localhost:59092`, `CONTROLLER` `:9093`. Semua `PLAINTEXT` |
| Controller | quorum voters ke dirinya lewat nama service |
| Port ke host | hanya `127.0.0.1:59092`. Port lain tidak dipublish |
| Topik internal | replication factor dan min ISR `1`, `GROUP_INITIAL_REBALANCE_DELAY_MS` `0` |
| Data | named volume `kafkadata`, dan `log.dirs` mengarah ke sana |
| Healthcheck | perintah CLI yang berhasil hanya kalau broker menjawab di `kafka:9092` |
| Service `kafka-ui` | image `ghcr.io/kafbat/kafka-ui:$UI_TAG` (`.env`), `127.0.0.1:58085` ke port `8080` container, cluster `lab` dengan bootstrap `kafka:9092`, mulai setelah `kafka` healthy |

Kalau `59092` sudah dipakai proses lain, jadikan port itu variabel `KAFKA_PORT` di compose (`${KAFKA_PORT:-59092}`, isi di `.env`) dan `export KAFKA_PORT=<port>` di terminal aplikasi. Properti aplikasi memakai `${KAFKA_BOOTSTRAP:localhost:59092}`, jadi `lab.env.sh` modul 7-02 sampai 7-08 ikut port itu.

## Langkah
1. **Bersihkan latihan dan siapkan folder.** `cd ~/labs/kafka-latihan && docker compose down -v`.
   Di `~/labs/kafka` tulis `.env.example` (kunci `KAFKA_TAG` dan `UI_TAG`, tanpa nilai),
   `.gitignore` berisi `.env`, lalu salin menjadi `.env` dan isi dari README.
2. **Tulis `compose.yaml`** sesuai spesifikasi. Periksa: `docker compose config -q`.
3. **Jalankan:** `docker compose up -d --wait`, lalu `docker compose ps`. Kafka harus `healthy`.
   Buka `http://localhost:58085` di browser: cluster `lab` harus `Online`. Cek dari terminal:
   `nc -z -w2 127.0.0.1 59092 && echo buka`.
4. **Listener, buktikan sendiri.** Cetak `advertised.listeners` broker. Jalankan
   `kafka-topics --list` dari **container lain** pada jaringan `idpkafka_default` dua kali: dengan
   bootstrap `kafka:9092` dan dengan `kafka:59092` (batasi dengan `timeout 15` di dalam
   container). Lalu jelaskan hasil keduanya.
5. **Topik dan data.** Buat `latihan-order` (3 partisi, replication factor 1). Kirim
   delapan event dengan key (`a1..a4`) ini lewat console producer:
   ```
   a1:CREATED  a2:CREATED  a3:CREATED  a4:CREATED  a1:PAID  a2:PAID  a3:PAID  a1:SHIPPED
   ```
   Baca dengan group `lab`. Buat tabel key, partisi, offset. Buktikan: tiap key satu partisi,
   offset naik berurutan, dan ada dua key yang berbagi partisi.
6. **Umur data.** Catat `kafka-get-offsets`. `docker compose down`, `up -d --wait`, bandingkan,
   lalu cek lag group `lab`. Lalu `down -v`, `up -d --wait`, daftar topik. Buat ulang
   `order-events` (3 partisi, replication factor 1). Topik lab lain tidak dibuat ulang.
7. **ADR.** Tulis `ADR-001-broker.md` untuk kasus ini: tiga service (pembayaran, stok,
   notifikasi) membaca `OrderCreated`. Tim ingin memperbaiki stok bila ada bug tanpa meminta
   checkout kirim ulang. Puncak kurang lebih 300 event per detik. Tim empat orang, belum pernah
   mengoperasikan broker. Bagian wajib: `## Status`, `## Konteks`, `## Keputusan`,
   `## Alternatif`, `## Konsekuensi`, `## Bukti dari lab`, `## Kapan keputusan ini salah`.
   Di `Alternatif`, bandingkan enam dimensi (K5). Di `Bukti dari lab`, pakai satu hasil
   hands-on (offset, replay). Tambahkan satu paragraf: job email 50 per detik dengan TTL dan
   prioritas per pesan. Keputusannya sama atau beda, dan kenapa?
8. **`HASIL.md`** (kata sendiri), tiga bagian: `## Listener` (tabel: klien, bootstrap, hasil,
   alasan, dari langkah 4), `## Data` (tabel langkah 5 dan apa yang selamat saat `down` dan
   `down -v`), `## Konfigurasi` (kenapa quorum voters memakai nama service, kenapa replication
   factor `1`, kenapa `log.dirs` diubah).
9. **Periksa:** `sh $A/uji.sh` harus mencetak delapan baris `ok`.

## Petunjuk khusus modul
- Langkah 2 macet: "Tulis dulu daftar siapa yang harus menjangkau broker dan lewat jaringan
  apa. Tiap baris jadi satu listener."
- Langkah 2, broker mati saat start: `docker compose logs kafka`. "Baris `ERROR` pertama
  menyebut setting mana yang kurang atau bentrok?"
- Langkah 3, `healthy` tidak muncul: "Perintah healthcheck dijalankan di dalam container.
  Alamat bootstrap mana yang pasti berlaku di sana?"
- Langkah 3, UI tidak `Online`: "UI di container mana, dan ia memakai alamat bootstrap yang
  mana? Alamat apa yang dikembalikan broker kepadanya?"
- Langkah 4, bootstrap `kafka:59092` gagal: "Koneksi pertama berhasil. Alamat mana di metadata yang
  dicoba klien sesudahnya, dan klien itu ada di mana?"
- Langkah 5, urutan berbeda tiap run: "Antar-partisi, apa yang dijamin Kafka?"
- Langkah 6, topik hilang setelah `down`: "Di mana `log.dirs` menunjuk, dan apa yang dimount ke sana?"
