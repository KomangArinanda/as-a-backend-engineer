# K6. Reset offset dan replay [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Offset ter-commit milik **group**, bukan milik record. Dengan `kafka-consumer-groups.sh --reset-offsets` kamu
  memindahkan posisi group itu: mundur untuk **replay** (memproses ulang sesudah bug diperbaiki), maju untuk **melewati**
  record (misalnya satu poison pill yang diputuskan dibuang). Syaratnya group harus tidak aktif. Replay hanya aman
  kalau consumer idempotent (7-05): record yang efeknya sudah ada akan dilewati oleh dedup.
- **Mekanisme:** Tanpa `--execute` perintah hanya mencetak rencana (dry run) dan menulis `WARN: No action will be
  performed as the --execute option is missing`. Pilihan target: `--to-earliest`, `--to-latest`, `--to-offset N`,
  `--shift-by N` (relatif dari offset ter-commit, bisa negatif), `--to-datetime`, `--by-duration` (mundur sekian
  lama). Dua yang terakhir dijalankan sebagai dry run: `--by-duration PT1H` dan `--to-datetime 2020-01-01T00:00:00.000` memberi `NEW-OFFSET 0` di lab (semua record lebih baru dari batas itu). Eksekusinya belum dijalankan. Kalau group masih punya anggota, Kafka menolak:
  `Assignments can only be reset if the group ... is inactive, but the current state is Stable`. Jadi hentikan semua
  instance dulu. Sesudah reset, consumer yang menyala melanjutkan dari offset baru. Untuk satu partisi saja pakai
  `--topic nama:0`. Catatan bahaya: dedup 7-05 hanya mengingat sampai retensinya. Replay lebih lama dari retensi dedup
  memproses ulang efek (7-05 K5). Alternatif di dalam kode: `ConsumerSeekAware` melakukan `seek` dari listener. [B]
- **Fakta tambahan (studi kasus halaman):** Target `--shift-by` itu **relatif**: terukur, group di offset 10, `--shift-by -3
  --execute` dua kali memberi offset 7 lalu 4, consumer membaca enam record (enam `DEDUP duplikat`), `fulfillment` tetap 10.
  `--to-offset 7 --execute` dua kali memberi 7 dan 7. Peringatan dry run di Kafka 4.x: `In version 5.0, this command will
  require either --dry-run or --execute`. Dry run eksplisit `--dry-run` tidak mencetak peringatan itu.
- **Analogi:** Memundurkan penanda halaman di buku. Kamu membaca ulang bab yang sama dengan penanda yang baru.
  Analogi ini berhenti di satu titik: membaca ulang tidak mengubah apa pun, sedangkan memproses ulang record bisa
  mengubah database.
- **Contoh konkret:** Group `g-k6` sudah membaca 10 record. `--shift-by -3 --execute` memindahkan ke offset 7. Consumer
  menyala lagi dan melihat tiga record, tiga kali `DEDUP duplikat dilewati`, dan `fulfillment` tetap 10.
- **Salah kaprah umum:** (1) "Reset offset aman karena hanya angka." Ia memicu pemrosesan ulang sungguhan. (2) "Bisa
  reset sementara aplikasi jalan." Ditolak, dan menghentikan sebagian instance tidak cukup. (3) "Replay satu bulan itu
  gratis." Retensi topik harus masih menyimpan record itu, dan dedup harus masih mengingatnya (atau efeknya ganda).
  (4) "Melewati record dengan `--to-offset` sama dengan DLQ." Tidak ada salinan dan tidak ada catatan, record
  yang dilewati hanya ada di log topik sampai retensi habis.
- **Pendalaman:** [S] Pakai `--dry-run` eksplisit di skrip, karena bawaan akan berubah ke wajib memilih. [B] Group
  terpisah (`g-laporan`) untuk replay baca-saja supaya efek consumer utama tidak tersentuh.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Bug perhitungan diskon diperbaiki dan kamu ingin memproses ulang event 3 hari terakhir di consumer
  `penagihan` yang idempotent dengan retensi dedup 7 hari. Apa langkahnya, dan apa hasilnya pada efek yang sudah benar
  dan yang salah?
- **Pertanyaan varian:** Operator menjalankan `--reset-offsets --to-earliest --execute` ke group yang masih menyala di
  dua pod. Apa yang terjadi, dan apa yang dilakukan operator berikutnya?
- **Kriteria tuntas:** Hentikan semua pod, `--reset-offsets --by-duration` atau `--to-datetime` dengan dry run dulu,
  lalu `--execute`, lalu nyalakan. Dedup masih mengingat event 3 hari, jadi replay **dilewati**: efek yang salah tidak
  diperbaiki. Perlu perbaikan data atau penghapusan baris dedup untuk event itu (jaga transaksi). Varian: ditolak dengan
  pesan `inactive`, tidak ada yang berubah, operator menghentikan pod lalu mengulang.
- **Jawaban keliru yang lazim:** "Reset ke earliest lalu semuanya otomatis benar."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Group sudah membaca 10 record. Reset `--shift-by -3`. Berapa `fulfillment`
  sesudah consumer menyala lagi, dan berapa `DEDUP duplikat`?
- **Perintah:**
  ```
  cd ~/labs/spring/7-06
  reset() { local g=$1 t=$2; shift 2; kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --group $g --topic $t --reset-offsets "$@"; }
  kosong; buat lab-k6 1; nyala > /dev/null; kirim lab-k6 10; mati
  nyala --lab.konsumen=true --lab.topik=lab-k6 --lab.group=g-k6 > /dev/null; sleep 8; hasil; mati
  reset g-k6 lab-k6 --shift-by -3
  reset g-k6 lab-k6 --shift-by -3 --execute
  nyala --lab.konsumen=true --lab.topik=lab-k6 --lab.group=g-k6 > /dev/null; sleep 8; hasil; grep -c 'DEDUP duplikat' app.log
  reset g-k6 lab-k6 --to-earliest --execute 2>&1 | grep -i 'inactive'
  mati
  reset g-k6 lab-k6 --to-offset 10 --execute | tail -2
  ```
- **Hasil diharapkan:** `fulfillment=10 order_unik=10 dedup=10` di kedua `hasil`. Dry run mencetak `NEW-OFFSET 7` dan `WARN: No action`.
  `grep -c` memberi `3`. Perintah saat group aktif mencetak `Error: Assignments can only be reset if the group 'g-k6' is
  inactive`. Reset terakhir (setelah `mati`) berhasil dan memindahkan ke `10`.
- **Gerbang 2:** Kalau reset menolak padahal aplikasi sudah dimatikan: tunggu sampai `session.timeout.ms` habis, atau
  cek `grup g-k6` sampai tidak ada anggota. Kalau `DEDUP` nol dan `fulfillment` jadi 13: `lab.dedup` bukan `unique`.
