# Tugas mandiri (lab baru: suite tes untuk consumer Kafka checkout)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/spring/7-07` (dari Persiapan di
`index.md`), package `lab.idp.checkout`. `A`, `PG_TAG`, `KAFKA_TAG`, dan `uji` harus terdefinisi di terminal ini (di terminal baru, `source` ulang `aset/lab.env.sh` dan isi `PG_TAG` serta `KAFKA_TAG`). Docker harus hidup. Jangan buka `aset/solusi/`: itu acuan mentor. Berkas dari `aset/contoh/` (disalin di K1 sampai K3) boleh dipakai dan diperluas. Berkas `AlamatBrokerTest`,
`TidurTest`, dan berkas percobaan K1 sampai K6 boleh tetap ada kalau lulus aturan di bawah.

## Hasil akhir
Suite tes untuk aplikasi checkout (`src/main` tidak diubah): tes unit tanpa broker, tes producer, tes consumer idempoten, tes
retry dan DLQ, semuanya dengan broker Kafka dan PostgreSQL nyata dari Testcontainers, tanpa `Thread.sleep`, dengan topik dan
group unik per tes. Suite cukup tajam untuk **gagal** pada tiga mutasi (dedup mati, `setCommitRecovered` hilang, nama topik
DLQ salah). Plus `CATATAN.md` berisi ukuran dan keputusan broker.

## Aturan yang harus berlaku
| Hal | Aturan |
|---|---|
| Broker | Testcontainers (kelas dasar `DasarTes`), port acak, alamat lewat `@DynamicPropertySource`. Bukan `59092` |
| Waktu | Awaitility, tidak ada `Thread.sleep` di `src/test` |
| Isolasi | topik unik per tes (`topikBaru`), group unik (`groupBaru`), `TRUNCATE` di `@BeforeEach`, tanpa `@DirtiesContext` |
| Sinyal selesai | `terkomit(group, topik) == jumlah record` sebelum menegaskan tabel atau DLQ |
| Mock | hanya di tes unit. Tes integration tanpa Mockito |
| Kode produksi | `src/main` tidak berubah |

## Langkah
1. **Unit (K1).** `PemrosesEventTest`: event baru menulis efek, duplikat tidak menyentuh database, `eventId` sama untuk order
   yang sama. `ProduserControllerTest`: `send` dipanggil sekali per order dengan key `orderId`.
2. **Kelas dasar (K2).** `DasarTes` dengan satu PostgreSQL dan satu Kafka (Testcontainers) dan alamat broker lewat properti.
   Pertahankan `DasarEmbedded` hanya untuk pengukuran di langkah 8.
3. **Producer (K3).** `ProduserTest`: isi dan key benar, key yang sama di partisi yang sama. Tambah satu tes: record dengan
   key berbeda tersebar ke lebih dari satu partisi pada topik tiga partisi (pilih 20 key, jangan mengandalkan dua key saja).
4. **Idempoten (K4).** `IdempotenTest` dengan tiga skenario K4. Tambah satu: tiga salinan event yang sama, dua di partisi
   berbeda. Hasilnya tetap satu efek.
5. **Retry dan DLQ (K5).** `DlqTest`: `[sehat, racun, sehat]`, JSON rusak, dan poison sebagai record terakhir. `RetrySementaraTest`:
   gagal dua kali lalu sukses, DLQ kosong. Satu tes dengan `@KafkaListener` asli (`ListenerAsliTest`, topik dan group dari
   `@DynamicPropertySource`) dan satu tes `@RetryableTopic` (`RetryTopicTest`, `lab.retry=topik`: record sehat selesai lebih dulu,
   poison sukses sesudahnya).
6. **Mutasi (K6).** Terapkan tiga mutasi satu per satu (fungsi `mutasi` dari K6). Untuk tiap mutasi catat tes yang merah. Satu
   mutasi tambahan pilihanmu sendiri (mis. hapus `addNotRetryableExceptions`, atau ubah `==` menjadi `!=` di `PemrosesEvent`):
   tertangkap atau lolos? Kalau lolos, tulis tes yang menangkapnya.
7. **Isolasi.** Jalankan seluruh suite tiga kali berturut-turut, lalu jalankan tiap kelas sendiri-sendiri
   (`uji -Dtest=NamaKelas`). Semua harus hijau dengan hasil sama.
8. **Ukur.** Seluruh suite dengan Testcontainers dan dengan `@EmbeddedKafka` (ganti `extends`, lalu kembalikan). Catat waktu,
   jumlah konteks Spring (`grep -cE ' Started .* in .* seconds' mvn.log`), dan jumlah container Kafka. `TidurTest` 20 ulangan,
   sebelum dan sesudah Awaitility: jumlah gagal. Kelas `DlqTest` dengan backoff produksi dan backoff tes.
9. **`CATATAN.md`** (kata sendiri), empat bagian: `## Level` (tabel: apa yang kamu uji di tiap level untuk kode Kafka, apa yang
   nyata, apa yang di-mock), `## Broker` (pilihanmu antara Testcontainers dan `@EmbeddedKafka`, dengan angka dari langkah 8 dan
   alasan, serta kapan kamu memilih yang lain), `## Mutasi` (tabel: mutasi, tes yang merah, kurang lebih lama), dan `## Celah`
   (tiga hal yang suite-mu **tidak** buktikan, mis. nilai backoff produksi, urutan pada retry topic, efek ke sistem luar).
10. **Bersihkan.** `rm -f mvn.log diproses.txt`. Tidak ada container sisa (`docker ps -a`, tunggu kurang lebih 15 detik sesudah
    tes terakhir karena Ryuk). Port `59092` dan `55432` tidak pernah kamu pakai di modul ini.
11. **Periksa.** `sh $A/uji.sh` harus mencetak semua baris `ok` (kurang lebih lima menit).

## Petunjuk khusus modul
- Tes menggantung 15 detik lalu daftar kosong: "Alamat broker mana yang dipakai producer atau consumer di tes ini, dan siapa yang
  membacanya?" (`@DynamicPropertySource`, `KafkaProperties`).
- `ConditionTimeout` di tes consumer: "Apakah consumer menjalankan record itu, atau mengerjakan topik lain? Apa log `MASUK`
  di `mvn.log` bilang?"
- Tes hijau sendiri-sendiri, merah bersama: "Nama apa yang dipakai bersama oleh dua tes, dan di mana offset-nya tersimpan?"
- Tes DLQ lambat: "Berapa detik backoff produksi, dan di mana kamu bisa menurunkannya khusus tes?"
- Tes merah hanya sesekali: "Apakah ada `sleep`, atau kondisi yang bisa benar sebelum consumer selesai?"
- `no tests found` untuk satu kelas: "Apakah kelasnya `package-private` di package yang sama, dan namanya berakhir `Test`?"
- Mutasi lolos (suite hijau): "Tes mana yang seharusnya menegaskan hal itu, dan apa sinyal selesainya?"
