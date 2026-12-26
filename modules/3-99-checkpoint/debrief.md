# Debrief

Gerbang 4 (track). Bagian "Rubrik penilaian" untuk mentor; mentee tidak melihat bobotnya
sebelum selesai.

## Jelaskan balik
1. Ceritakan insiden dari awal sampai akhir dengan kata sendiri, tanpa membuka
   `INSIDEN.md`: apa yang kamu kerjakan lebih dulu dan kenapa, dan temuan mana yang
   hampir kamu lewatkan.
2. Ambil dua temuan dari area berbeda. Untuk tiap temuan: apa gejala yang kamu lihat,
   bukti yang membedakan hipotesismu dari tetangganya, dan perbaikan yang kamu tolak
   (dan kenapa).
3. Dari ADR kamu: kalau angka yang kamu pakai sebagai dasar berubah sepuluh kali
   lipat, keputusanmu bertahan atau berganti? Apa yang kamu ukur dulu?

## Pertanyaan transfer (gerbang 3, dan penutup gerbang 4)
- **Skenario:** Tabel `ledger_entries` berisi 200 juta baris, menerima kurang lebih
  2.000 tulis per detik, dan layanan tidak boleh berhenti. Kamu harus: (1) mengubah
  `amount` dari `double precision` menjadi `numeric(18,2)`, (2) menambah kolom
  `currency` `NOT NULL` dengan nilai `'IDR'`, (3) menambah `UNIQUE (account_id,
  ref_no)` dan foreign key ke `accounts`, (4) menambah index baru untuk laporan.
  Tidak ada jendela pemeliharaan. Rancang urutan langkahnya, sebut risiko tiap
  langkah (lock, durasi, beban tulis dan replikasi, ruang disk, tabel membengkak),
  cara memverifikasi tiap langkah, dan rencana mundurnya. Yang belum kamu ketahui,
  katakan dan sebut cara mengujinya.
- **Kriteria tuntas:** Menilai **penalaran**, bukan menghafal resep. Butir (b),
  pola kolom baru di (c), dan `USING INDEX` di (d) tidak diajarkan Track 3: itu
  nilai tambah, cukup mentee mengatakan belum tahu dan cara mengujinya di
  salinan. Yang wajib pada (c): menolak `ALTER COLUMN TYPE` langsung karena
  menulis ulang tabel sambil menguncinya. Acuan lengkap:
  (a) **Uji di salinan dulu**, ukur durasi dan lock di data sebesar produksi, jangan
  mengira dari 2 juta baris (di lab, `ALTER COLUMN TYPE` di 2,3 juta baris menulis
  ulang tabel dan memakan kurang lebih beberapa detik; skalakan, lalu sadari ia
  memegang lock eksklusif sepanjang itu). (b) `ADD COLUMN ... DEFAULT <konstanta>`
  tidak menulis ulang tabel (di lab: kurang lebih satu milidetik), jadi aman;
  default yang volatile atau mengubah tipe tidak. (c) Ubah tipe tanpa downtime lewat
  kolom baru: tambah kolom, isi **bertahap** dalam batch kecil dengan transaksi
  pendek (jeda antar batch, pantau lag replikasi dan bloat), tulis ke keduanya
  (aplikasi atau trigger), verifikasi sama, lalu tukar. Alasan: satu `UPDATE`
  raksasa menahan transaksi lama dan menggelembungkan tabel. (d) Constraint
  besar lewat `ADD CONSTRAINT ... NOT VALID` lalu `VALIDATE CONSTRAINT` (di lab:
  `NOT VALID` kurang lebih instan, `VALIDATE` kurang lebih seperempat detik
  di 2,3 juta baris); `UNIQUE` lewat `CREATE UNIQUE INDEX CONCURRENTLY` lalu
  `ADD CONSTRAINT ... USING INDEX`. (e) Index baru dengan `CREATE INDEX
  CONCURRENTLY`, dan **cek `indisvalid`** sesudahnya karena build yang gagal
  meninggalkan index INVALID (temuan T6). (f) `lock_timeout` pendek untuk tiap
  DDL supaya antre di belakang transaksi panjang tidak memblokir semua tulis,
  disertai retry. (g) Rencana mundur: tiap langkah punya cara kembali, dan langkah
  "tukar" dilakukan terakhir saat bisa dibatalkan. (h) Memverifikasi dengan
  query pembanding (hitungan, jumlah), bukan keyakinan. Bonus: menyebut risiko
  migrasi harus idempoten dan berjalan dari repo (3-99 `perbaikan.sql`), bahwa
  ruang disk dan WAL naik selama backfill, dan menimbang alat bawaan lawan
  skrip sendiri. Bukan jawaban: "matikan layanan dulu", "satu `ALTER TABLE` saja",
  atau "lakukan malam hari" tanpa mengukur durasi.
  TODO(verify): tingkat lock persis `VALIDATE CONSTRAINT` dan `CREATE INDEX
  CONCURRENTLY` (dokumen resmi), dan lag replikasi sungguhan butuh replika (di luar lab).

## Rubrik penilaian (mentor)
Tiap baris diberi skor 0 sampai penuh menurut indikator. Bukti: `INSIDEN.md`,
`perbaikan.sql`, hasil `review.md`, dan jawaban lisan.

| Kriteria | Indikator lulus | Indikator belum | Bobot |
|---|---|---|---|
| 1. Diagnosis berbasis bukti | Tiap temuan punya perintah dan hasil sebelum perbaikan; hipotesis dibedakan dari tetangganya | Klaim tanpa hasil, atau menebak lalu mengubah | 20 |
| 2. Kebenaran perbaikan | `review.md` lolos pada keenam area (T1 sampai T6); hasil query sama dengan pembanding | Sebagian area gagal, atau perbaikan menutup gejala (misal `sleep`, naik stok, index untuk semua) | 25 |
| 3. Akar masalah, bukan tambal sulam | Perbaikan menghapus penyebab dan menjaga ke depan (constraint, atomic `UPDATE`, ANALYZE plus autovacuum) | Perbaikan hanya membuat angka membaik di satu uji | 15 |
| 4. `perbaikan.sql` bisa diulang | Jalan dua kali tanpa error, dan pada database baru lolos review; penjaga untuk langkah yang tidak idempoten | Gagal di jalan kedua, atau ada perubahan yang hanya manual | 10 |
| 5. Keselamatan operasional | Sesi diperiksa sebelum dimatikan; `lock_timeout` atau serupa; order berlebih dibatalkan dengan jejak; urutan kerja mendahulukan data | Menghapus data uang tanpa jejak, mematikan sesi asal, `DROP TABLE` | 10 |
| 6. Laporan dan ADR | Kronologi jujur (termasuk salah jalan), pencegahan konkret per temuan, ADR dengan alternatif dan angka sendiri | Ringkasan umum, ADR tanpa alternatif atau angka | 10 |
| 7. Kemandirian | Petunjuk hanya level 1 dan 2; menemukan sendiri keenam area | Butuh level 3 atau 4, atau ada area yang tidak ditemukan | 10 |

**Lulus gerbang 4:** skor 75 atau lebih, kriteria 1 dan 2 masing-masing minimal 70% dari
bobotnya, kriteria 7 tidak nol, dan tidak melanggar larangan di `lab.md`. Pelanggaran
larangan atau area yang tidak ditemukan = belum lulus; mentee mengulang area itu dengan
skenario Break-it. Catat di `progress.md`: skor per kriteria, petunjuk per temuan,
dan satu kalimat jawaban mentee pada transfer.
Bila belum lulus: tandai konsep terkait **belum mantap** (Goyah), jangan menandai Track 3
selesai, dan jadwalkan Break-it ulang atau mock interview untuk area yang lemah.
