# K5. Triage DLQ dan redrive yang aman [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** DLQ hanya menunda masalah kalau tidak ada yang membacanya. **Triage** adalah memilah isi DLQ menurut
  penyebab, dan **redrive** adalah mengirim record yang sudah layak diproses kembali ke topik asal. Urutannya selalu
  baca, kelompokkan, putuskan per kelompok, baru redrive. Redrive adalah operasi yang mengubah data, jadi ia harus
  aman dijalankan dua kali (idempotent) dan tidak boleh memasukkan poison pill ke consumer lagi.
- **Mekanisme:** Triage: ambil header dan nilai tiap record (`GET /dlq?topik=...` di lab, atau
  `kafka-console-consumer.sh --from-beginning --timeout-ms` dengan `print.headers=true`), lalu kelompokkan menurut
  `exception-cause-fqcn`. Empat kelompok. (1) **Sementara yang sudah pulih** (timeout, database penuh): redrive. (2) **Bug
  consumer** (`NullPointerException` pada data yang sah): perbaiki kode, deploy, lalu redrive. (3) **Data salah dari
  producer** (`DeserializationException`, field wajib kosong): jangan redrive, perbaiki di sumber, simpan atau buang dengan
  keputusan tercatat. (4) **Tidak diketahui**: tahan. Redrive di lab: baca DLQ, saring per key, tulis ke topik asal
  dengan key yang sama (`kafka-console-consumer` dilanjutkan ke `kafka-console-producer`). Aman karena (a) `eventId` di
  payload sama, jadi dedup 7-05 menolak kalau event sudah pernah berhasil, dan (b) event yang gagal tidak meninggalkan
  catatan dedup (transaksi rollback), jadi redrive sesudah perbaikan benar-benar diproses. Aturan lain: DLQ punya
  retensi lebih panjang dari topik asal, jangan hapus record DLQ sebelum redrive terkonfirmasi, kirim dalam jumlah
  kecil dulu, dan pantau lag serta DLQ baru sesudahnya. Record yang gagal lagi kembali ke DLQ: tanpa batas
  jumlah redrive, satu poison berputar selamanya.
- **Fakta tambahan (studi kasus halaman):** Terukur: DLQ berisi o-00003, o-00005 (bug, `IllegalStateException`) dan satu
  poison JSON. Redrive semuanya sebelum bug diperbaiki, lalu satu order sehat (`o-00099`) tiba: order sehat itu baru
  `MASUK` kurang lebih 17 detik sesudah consumer mulai (dua order gagal masing-masing kurang lebih 7 detik, blocking), DLQ
  jadi 6 baris (tiap record menjadi dua salinan), `fulfillment` hanya naik 1. Perbaiki dulu lalu redrive hanya dua key
  bisnis: `fulfillment=7`, DLQ tetap 3 baris, `LAG 0`.
- **Analogi:** Tumpukan surat salah alamat di kantor pos. Petugas memilah menurut alasan, memperbaiki alamat yang
  bisa, lalu mengirim ulang. Analogi ini berhenti di satu titik: surat bisa dikirim ulang tanpa risiko tagihan ganda,
  record Kafka tidak, kecuali penerimanya idempotent.
- **Contoh konkret:** DLQ berisi empat record: dua `IllegalStateException` (order 3 dan 5) dan dua
  `DeserializationException`. `ringkasan={java.lang.IllegalStateException=2, ...DeserializationException=2}`. Kelompok
  pertama sembuh setelah bug diperbaiki, jadi `redrive` dua order itu menambah dua baris `fulfillment`. Mengirim ulang
  order 3 sekali lagi menghasilkan satu log `DEDUP duplikat dilewati` dan tidak ada baris baru.
- **Salah kaprah umum:** (1) "Kosongkan DLQ supaya rapi." Itu menghapus bukti dan data yang belum diproses. (2) "Redrive
  semuanya sekali jalan." Poison pill kembali ke DLQ dan consumer mengulang backoff-nya lagi. (3) "Redrive aman karena
  consumer idempotent." Dedup menjaga efek di database, bukan efek ke sistem luar (7-05 K6, 7-09). (4) "DLQ tidak perlu
  alarm." Tanpa alarm pada jumlah record DLQ, kegagalan diam-diam kembali, hanya pindah tempat.
- **Pendalaman:** [S] Beri header `redrive-count` dan hentikan setelah dua kali. [B] Tool DLQ khusus dengan antarmuka
  web, atau consumer DLQ yang menyaring otomatis menurut kelas exception.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Senin pagi DLQ `order-events.DLQ` berisi 1.200 record. 900 berkelas `SocketTimeoutException` (layanan
  stok mati Sabtu malam dan sudah pulih), 250 `DeserializationException` (producer mengirim versi 3 yang rusak), 50
  `NullPointerException` (bug consumer yang sudah diperbaiki dan di-deploy hari Minggu). Topik asal menerima 50 order baru
  per detik. Apa keputusanmu untuk tiap kelompok, dan bagaimana kamu menjalankan redrive kelompok yang boleh supaya order baru
  tidak terganggu?
- **Pertanyaan varian:** Redrive dijalankan dua kali karena operator tidak yakin yang pertama berhasil. Apa yang menjamin
  tidak ada efek ganda, dan apa yang tidak dijamin?
- **Kriteria tuntas:** 250 rusak: jangan redrive (gagal lagi dan kembali ke DLQ), perbaiki producer, simpan sebagai bukti
  atau buang dengan persetujuan tercatat. 900 timeout dan 50 NPE: boleh redrive karena penyebabnya sudah pulih atau
  diperbaiki, tetapi bertahap: batch kecil, pantau lag, DLQ baru, dan `DEDUP`, hentikan kalau record mulai kembali ke DLQ.
  Alasan: record redrive mengantre di ujung partisi bersama order baru dan memakai kapasitas consumer yang sama, dan satu
  record yang masih gagal menahan partisi (K1). Varian: dedup `UNIQUE` dengan transaksi yang sama menjamin efek database
  sekali. Tidak dijamin: efek ke sistem luar.
- **Jawaban keliru yang lazim:** "Hapus topik DLQ dan mulai bersih."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** DLQ berisi order 3 dan 5 (bisnis) dan satu poison JSON. Kamu mengirim ulang
  order 3 dua kali dan poison sekali sesudah bug "diperbaiki". Berapa baris `fulfillment`, berapa `DEDUP duplikat`, dan
  berapa record baru di DLQ?
- **Perintah:**
  ```
  cd ~/labs/spring/7-06
  redrive() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --timeout-ms 5000 --formatter-property print.key=true --formatter-property key.separator='|' 2>/dev/null | grep -a "^$3|" | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic "$2" --reader-property parse.key=true --reader-property key.separator='|' 2>/dev/null; }
  kosong; buat lab-k5 1; buat lab-k5.DLQ 1; nyala > /dev/null; kirim lab-k5 6; mati; rusak lab-k5
  nyala --lab.konsumen=true --lab.topik=lab-k5 --lab.group=g-k5 --lab.gagal-order=o-00003,o-00005 --lab.retry=dlq > /dev/null
  sleep 28; dlq lab-k5.DLQ | cut -c1-100; hasil; mati
  redrive lab-k5.DLQ lab-k5 o-00003; redrive lab-k5.DLQ lab-k5 o-00003; redrive lab-k5.DLQ lab-k5 k1
  nyala --lab.konsumen=true --lab.topik=lab-k5 --lab.group=g-k5 --lab.retry=dlq > /dev/null
  sleep 10; hasil; grep -c 'DEDUP duplikat' app.log; dlq lab-k5.DLQ | grep ringkasan; mati
  ```
- **Hasil diharapkan:** Tahap satu: tiga baris DLQ dan `ringkasan` dua kelas, `fulfillment=4 order_unik=4`. Sesudah redrive:
  `fulfillment=5 order_unik=5 dedup=5` (hanya order 3 yang bertambah), satu `DEDUP duplikat`, dan `ringkasan` dengan
  `DeserializationException=2` (poison kembali ke DLQ). Order 5 belum diproses: ia memang belum kamu redrive.
- **Gerbang 2:** Kalau `fulfillment` tidak bertambah: `redrive` tidak menemukan key (periksa `grep "^o-00003|"` pada keluaran
  consumer) atau group `g-k5` sudah menyala dengan `gagal-order` lama. Kalau ada baris ganda: dedup tidak aktif
  (`lab.dedup`), tinjau 7-05.
