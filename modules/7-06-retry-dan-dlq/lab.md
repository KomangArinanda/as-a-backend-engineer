# Tugas mandiri (Lab 6.6, 6.7, 6.17, 6.18 bagian backoff, dan percobaan retry topic)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/spring/7-06` (dari
Persiapan di `index.md`). Kafka lab dari 7-01 dan PostgreSQL dari 3-01 harus hidup. `A`, `kc`, `pe`, `nyala`, `mati`,
`api`, `buat`, `kirim`, `rusak`, `grup`, `dlq`, `telat`, `hasil`, `kosong` harus terdefinisi. Jangan buka `aset/solusi/`: itu
acuan mentor. Jangan mengubah `order-events`: semua latihan memakai topik berawalan `lab-`. Variasi diberikan lewat
argumen `nyala` (mis. `--lab.retry=dlq`), bukan dengan mengedit `application.properties`.

## Hasil akhir
`KonfigurasiError` membuat `DefaultErrorHandler` dengan `ExponentialBackOff` (1, 2, 4 detik, berhenti sesudah 7 detik),
kelas not-retryable, `setCommitRecovered(true)`, dan `DeadLetterPublishingRecoverer` ke `<topik>.DLQ` dengan template
yang menjaga `byte[]`. `PemrosesPesananRetry` memakai `@RetryableTopic` dan `@DltHandler`. Lima tabel bukti (bawaan,
backoff, DLQ, retry topic, replay) dan `RUNBOOK.md` di `HASIL.md`. Topik `lab-*` dan grup `g-*` sudah dihapus, tabel lab
kosong, dan `app.log` kecil.

## Aturan yang harus berlaku
| Hal | Aturan |
|---|---|
| Backoff | `ExponentialBackOff` dengan `lab.backoff-awal-ms` (1000), `lab.backoff-faktor` (2.0), `lab.backoff-total-ms` (7000, `setMaxElapsedTime`) |
| Klasifikasi | `addNotRetryableExceptions(DataTidakValidException.class)`, daftar bawaan tidak dihapus |
| DLQ | nama `<topik>.DLQ`, partisi sama dengan asal, `byte[]` lewat `ByteArraySerializer`, `setCommitRecovered(true)` |
| Topik DLQ | dibuat sendiri dengan partisi sama dengan topik asal, bukan auto create |
| Retry topic | `attempts` 4, jeda 1 detik dikali 2, `dltTopicSuffix = ".DLQ"`, `numPartitions` dari `${lab.partisi-retry:1}` |
| Alat uji | `JejakLab`, `HasilController`, `ProduserController`, dan `DlqController` tidak diubah |

## Langkah
1. **Keadaan awal.** `nyala > /dev/null; mati; sh $A/uji.sh` (kurang lebih lima menit). Catat baris `GAGAL` dan kenapa.
   Konfigurasi akhir belum ada, jadi banyak baris pasti gagal.
2. **Bawaan (K1).** Ulangi percobaan K1, termasuk `fetch-max-wait=100ms`. Tabel `## Bawaan`: percobaan, jumlah `MASUK`
   untuk event gagal, `telat o-00002 o-00004`, `fulfillment`, jumlah `ERROR`, dan jeda antar `MASUK`. Satu kalimat: dari
   mana lima detik itu berasal dan bagaimana kamu membuktikannya.
3. **Lab 6.7 dan 6.18, backoff (K2).** Isi mode `blocking` di `KonfigurasiError`. Tabel `## Backoff`: tiga percobaan
   (`IllegalStateException`, `permanen`, jeda 8 detik dengan `max.poll.interval.ms=6000`), kolom cap waktu `MASUK`, `telat`,
   dan `poll timeout`. Satu paragraf: berapa harga backoff 30 detik tiga kali untuk satu partisi dengan 50 record per detik.
4. **Lab 6.6, DLQ (K3).** Tambah recoverer (mode `dlq`), mula-mula dengan satu template dan lihat nilai poison, lalu perbaiki.
   Tabel `## DLQ`: percobaan (poison bisnis dan JSON, DLQ kurang partisi, publish DLQ gagal), hasil `/dlq`, `lag`, dan
   header yang terbaca. Satu kalimat: apa bedanya `exception-fqcn` dan `exception-cause-fqcn`.
5. **Retry topic (K4).** Isi `@RetryableTopic` dan `@DltHandler`. Tabel `## Retry topic`: percobaan (`gagal-sampai=2`
   dan selalu gagal), `telat`, urutan selesai, daftar topik, dan perbandingan dengan blocking untuk skenario yang sama.
6. **Lab 6.17, triage dan redrive (K5).** Jalankan percobaan K5. Tulis `RUNBOOK.md` satu halaman: langkah triage, empat
   kelompok penyebab dan keputusan tiap kelompok, perintah redrive, kapan redrive dilarang, dan tanda selesai.
   Jalankan redrive sungguhan sesuai runbook-mu.
7. **Replay (K6).** Ulangi percobaan K6. Tabel `## Replay`: langkah, offset sebelum dan sesudah, `fulfillment`, dan
   `DEDUP duplikat`. Tentukan retensi dedup yang cukup untuk replay tiga hari dan tulis alasannya.
8. **Konfigurasi akhir.** Pastikan `setCommitRecovered(true)` ada, lalu `nyala --lab.konsumen=true --lab.topik=... --lab.retry=dlq`
   dan restart consumer dua kali: DLQ tidak bertambah dan `LAG` nol.
9. **`HASIL.md`** (kata sendiri), lima tabel tadi dan `RUNBOOK.md`. Tambahkan satu paragraf: apa yang sekarang dijamin
   consumer-mu (tidak ada record hilang diam-diam, partisi tidak macet selamanya) dan apa yang tidak (urutan pada retry
   topic, efek ke sistem luar, dan siapa yang membaca DLQ). Rujuk 7-07 untuk uji otomatis.
10. **Bersihkan.**
    ```
    mati; rm -f app.log uji-app.log diproses.txt
    kosong
    kc kafka-topics.sh --delete --topic 'lab-.*' --bootstrap-server kafka:9092
    for g in $(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list | grep '^g-'); do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g; done
    sleep 5; kc kafka-topics.sh --list --bootstrap-server kafka:9092
    ```
    Hapus juga topik atau grup lain yang kamu buat. Penghapusan topik berjalan di latar belakang.
11. **Periksa.** `nyala > /dev/null; mati; sh $A/uji.sh` harus mencetak semua baris `ok` (tanpa `GAGAL`).

## Petunjuk khusus modul
- `telat` hanya puluhan ms padahal ada poison: "Apakah `lab.gagal-order` persis `o-00003`, dan consumer mulai dari awal topik?"
- `UnsupportedOperationException` saat start: "Mode `lab.retry` apa yang kamu pakai, dan method mana di `KonfigurasiError` belum terisi?"
- DLQ kosong dan `app.log` bersih: "Apakah `lab.retry=dlq`, dan apakah topik `.DLQ` yang ada namanya sama persis dengan yang dituju resolver?"
- Nilai poison di DLQ berupa string base64: "Template mana yang menerbitkan `byte[]`?"
- DLQ bertambah tiap consumer restart: "Apa yang tertinggal di `grup`, dan siapa yang seharusnya meng-commit offset record yang dilewati?"
- Topik retry tidak muncul: "Siapa yang membuat topik saat aplikasi start, dan apa yang tertulis di `app.log` saat itu?"
- Reset offset ditolak: "Apakah ada proses `java` consumer yang masih hidup, dan apa status group di `grup`?"
- `app gagal start`: "Apakah database hidup, dan `DB_PORT` serta `DB_PASSWORD` terisi di terminal ini?"
