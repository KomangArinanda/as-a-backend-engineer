# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/spring/7-09` (dari
Persiapan di `index.md`). Kafka lab (7-01) dan PostgreSQL (3-01) harus hidup. `A`, `S`, `kc`, `pm`, `nyala`, `mati`,
`lagi`, `mati2`, `api`, `buat`, `jumlah`, `urutan`, `ulang` harus terdefinisi. Jangan buka `aset/solusi/`: itu acuan
mentor. Jangan mengubah `order-events`. Variasi perilaku diberikan lewat argumen `nyala` (`--lab.poller=true`,
`--lab.saga=true`, `--lab.gagal-tandai=N`, `--lab.kunci=id`, `--lab.lock=...`), bukan dengan mengedit `application.properties`.

## Hasil akhir
Tiga `TODO(lab)` dari K2, K3, dan K6 sudah terisi, ditambah dua fitur baru: kompensasi refund dan retensi outbox.
`uji.sh` mencetak sepuluh baris `ok`. `HASIL.md` memuat empat tabel bukti (dual-write, poller, urutan, saga). Topik
`lab-*` dan grup `g-*` sudah dihapus, tabel lab kosong, dan `app.log` kecil.

## Aturan yang harus berlaku
| Hal | Aturan |
|---|---|
| Outbox | Order dan baris outbox commit atau rollback bersama. Tidak ada `kafka.send` di `OrderService` mode `outbox` |
| Poller | Kirim dulu, tandai sesudahnya, dalam satu transaksi. `FOR UPDATE SKIP LOCKED` tetap ada |
| Refund | Pelanggan `c-habis` lolos pembayaran, tetapi inventory menerbitkan `InventoryFailed` (tanpa baris `reservasi`). Layanan pembayaran mendengarnya, mengubah `pembayaran` jadi `REFUND`, menerbitkan `PaymentRefunded`, dan order jadi `CANCELLED` |
| Idempoten | Setiap langkah saga tetap lewat `baru(...)` (`processed_event`), `PaymentRefunded` ganda tidak menggandakan efek |
| Retensi | Kelas baru `OutboxRetensi`, aktif kalau `lab.retensi-detik` diisi, jalan tiap `lab.retensi-ms` (bawaan 60000). Hapus baris dengan `sent_at` lebih tua dari `lab.retensi-detik`. Baris belum terkirim tidak pernah dihapus |
| Berkas bantu | `Outbox`, `PesanController`, `EventEnvelope`, dan `schema.sql` tidak diubah |

## Langkah
1. **Keadaan awal.** `nyala > /dev/null; mati; sh $A/uji.sh` (4 sampai 6 menit). Kalau K2, K3, dan K6
   sudah kamu kerjakan, ada delapan `ok` dan dua `GAGAL` (refund, retensi). Catat kenapa tiap baris yang gagal gagal.
2. **Dual-write, bukti.** Ulangi K1 untuk mode `langsung` dan `setelah`, dan K2 untuk mode `outbox`, masing-masing
   dengan `gagal=true` dan `crash=true`. Tabel `## Dual-write`: mode, perlakuan, ada order (ya atau tidak), jumlah event
   di topik, dan satu kalimat: kerusakan apa yang terjadi atau kenapa aman.
3. **Poller dan at-least-once.** Jalankan satu order dengan `--lab.gagal-tandai=0`, `1`, dan `3` (poller dan saga menyala).
   Tabel `## Poller`: perlakuan, event di topik, jumlah baris `processed_event` dan `pembayaran` untuk order itu, plus satu
   baris `--lab.dedup=false` dengan `gagal-tandai=1`. Tambahkan tiga baris perbandingan `--lab.lock` (K4) dengan 300 baris.
   Satu kalimat: apa yang terjadi kalau penandaan tidak pernah ditulis (K3).
4. **Urutan.** Ulangi K5 dengan kunci agregat dan kunci `id`. Tabel `## Urutan`: kunci, partisi per order, apakah `seq` tiap
   order naik. Satu kalimat: kenapa di tabel outbox urutan terjamin tetapi di topik belum tentu.
5. **Retensi.** Tulis `OutboxRetensi` sesuai tabel Aturan. Uji manual: `pm` menyisipkan satu baris terkirim berumur
   10 detik dan satu baris belum terkirim, jalankan `nyala --lab.retensi-detik=2 --lab.retensi-ms=500`, tunggu beberapa
   detik, hitung baris. Satu kalimat: apa yang terjadi kalau tabel outbox tidak pernah dibersihkan.
6. **Kompensasi refund.** Ubah `SagaService` dan `SagaListeners` sesuai tabel Aturan. Jalankan tiga order lewat
   saga (`c-1`, `c-gagal`, `c-habis`) dengan `--lab.poller=true --lab.saga=true`. Tabel `## Saga`: order, status akhir,
   rangkaian event dari outbox (`SELECT aggregate_id, event_type FROM outbox ORDER BY id`), status `pembayaran`, ada
   atau tidak `reservasi`. Gambar rangkaian event `c-habis` dalam satu baris panah.
7. **Bukti ganda tidak merusak.** `--lab.gagal-tandai=1` lalu pesan `c-habis`: tunjukkan event ganda tidak menghasilkan dua refund. `gagal-tandai=1` hanya menggandakan batch pertama (`OrderCreated`); coba juga `gagal-tandai=3` untuk `PaymentRefunded`. Jelaskan lewat `processed_event`.
8. **`uji.sh`.** `sh $A/uji.sh` harus mencetak sepuluh baris `ok`.
9. **`HASIL.md`** (kata sendiri), empat bagian tadi. Tambahkan satu paragraf: jaminan apa yang diberi outbox plus consumer
   idempoten (apa yang tidak hilang, apa yang bisa ganda, apa yang tidak dijamin: urutan global, isolasi saga, poller tunggal),
   dan apa yang kamu serahkan ke ShedLock (6-05 K5, satu poller aktif) dan 7-06 (record yang gagal terus, baris racun).
10. **Bersihkan.**
    ```
    mati; mati2; rm -f app.log app2.log uji-app.log
    ulang
    kc kafka-topics.sh --delete --topic 'lab-.*' --bootstrap-server kafka:9092
    for g in $(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list | grep '^g-'); do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g; done
    sleep 5; kc kafka-topics.sh --list --bootstrap-server kafka:9092
    ```
    Hapus juga topik atau grup lain yang kamu buat. Penghapusan topik berjalan di latar belakang.
11. **Periksa.** `nyala > /dev/null; mati; sh $A/uji.sh` harus mencetak sepuluh baris `ok`.

## Petunjuk khusus modul
- `uji.sh` baris refund gagal dengan `CONFIRMED/PAID/1`: "Siapa yang memutuskan stok habis, dan di topik mana
  `InventoryFailed` diterbitkan? Siapa yang mendengar topik itu?"
- Order `c-habis` tetap `PENDING`: "Event apa yang terakhir ada di outbox, dan group mana yang belum membaca topiknya?"
- `PaymentRefunded` tidak mengubah order: "Group mana yang membaca `lab-saga-payment`, dan `switch` di `perbaruiOrder` punya
  `case` untuk tipe itu?"
- Retensi menghapus baris yang belum terkirim: "Baca kondisi `WHERE`. Apa yang mewakili 'belum terkirim'?"
- Retensi tidak jalan: "Apa isi `lab.retensi-detik` dan di mana `@EnableScheduling` berada?"
- Event ganda tidak terlihat: "`gagal-tandai` hanya berlaku untuk batch berisi baris. Poller mana yang menyala?"
- Jam di log tidak cocok dengan prediksi: "Berapa jeda poller, dan apakah `nyala` lama (kompilasi) ikut terhitung?"
