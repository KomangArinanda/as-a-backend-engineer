# K1. Dari gejala ke penyebab: peta satu halaman [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di insiden nyata kamu diberi gejala, bukan masalah. Keterampilan yang diuji
  adalah memetakan gejala ke beberapa hipotesis, lalu mengumpulkan satu bukti yang
  **membedakan** hipotesis itu dari tetangganya, sebelum mengubah apa pun.
- **Mekanisme:** Enam langkah, berurutan. (1) **Klasifikasi:** memblokir (layanan tidak
  start), merusak atau membocorkan data, atau hanya boros. (2) **Ukur:** log, respons
  HTTP, `psql`, jumlah statement, `git log`. (3) **Hipotesis:** satu kalimat yang bisa
  salah. (4) **Bukti pembeda.** (5) **Ubah satu hal.** (6) **Ukur lagi** dengan cara
  yang sama. Data yang sudah terlanjur salah dipisahkan dari bug-nya: bug diperbaiki,
  data dilaporkan dan dikoreksi dengan persetujuan.
- **Analogi:** Dokter UGD. Ia membuka jalan napas dulu (memblokir), menghentikan
  pendarahan (data), baru mengurus yang hanya mengganggu. Analogi ini berhenti di satu
  titik: pasien tidak bisa dibangun ulang dari nol, database lab bisa.
- **Salah kaprah umum:** (1) "Tidak bisa diulang di laptop, berarti tidak ada bug."
  Satu pengguna tidak sama dengan dua puluh. (2) "Error-nya sudah hilang, berarti beres."
  Mematikan pemeriksaan juga menghilangkan error. (3) "Satu insiden, satu penyebab."
  Perbaikan pertama sering hanya membuka gejala berikutnya.
- **Pendalaman:** [S] Peta ini sengaja tidak lengkap, tambahkan barismu sendiri. [B] Ubah
  tiap bukti menjadi pemeriksaan otomatis supaya gejala yang sama tertangkap sebelum rilis.

### Peta gejala ke alat

| Gejala | Hipotesis pertama | Bukti yang membedakan | Modul |
|---|---|---|---|
| Gagal start | bean tidak ditemukan atau ganda, konfigurasi tak lolos, skema tidak cocok, migrasi ditolak | baris pertama `Description:` atau `Caused by` terdalam di log | 4-01, 4-02, 4-05 |
| Data tertukar antar pengguna | state request disimpan di bean bersama | benar saat berurutan, salah saat paralel | 4-01 K3 |
| Konfigurasi salah di produksi | kunci salah eja, profil salah, nilai bawaan menutupi | nilai dipakai vs kunci di berkas; start tanpa konfigurasi | 4-02 |
| `LazyInitializationException` | relasi disentuh di luar persistence context | baris stack trace: siapa yang menyentuh, transaksi sudah selesai? | 4-03, 4-04 K6 |
| Ratusan query per request | relasi LAZY diisi satu per satu | jumlah statement naik bersama ukuran halaman | 4-04 K1 |
| Checksum mismatch | skrip yang sudah jalan diubah | `flyway_schema_history` dan riwayat `git` | 4-05 K4 |
| Data setengah tersimpan | tidak ada transaksi, exception tidak memicu rollback, proxy terlewati | log transaksi, jenis exception, apakah satu transaksi | 4-08 |
| Error 500 membocorkan detail, data internal keluar | handler meneruskan pesan exception, entity diserialisasi | badan respons untuk input buruk | 4-06, 4-07 |
| Pool habis saat ramai | koneksi ditahan terlalu lama, atau satu request memegang dua | pesan timeout pool, beban paralel | 4-08 K3 |

## Contoh di halaman (domain lain, bukan soal checkpoint)
Halaman `pages/k1-peta-keputusan.html` sengaja tidak memuat peta di atas, karena
peta itu memberi arah diagnosis tiket. Jangan tampilkan peta selama tugas mandiri.
- Bengkel: nomor antrean diurutkan sebagai teks, jadi 9, 10, 2 tampil 10, 2, 9.
  Nomor 1 sampai 9 saja tampak benar.
- Kartu anggota: pola tanggal `YYYY` (tahun menurut minggu) mencetak 31 Desember 2026
  sebagai 2027 (`Locale.US`). Perbaikannya `yyyy`.
- TODO(verify): tampilan halaman di lebar 375px, mode terang dan gelap, kuis,
  diagram per langkah, dan Pip (belum dibuka di browser).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu punya dua dugaan tentang jadwal bioskop yang salah tampil. Satu-
  satunya pengecekan pembeda yang terpikir olehmu mengharuskan menghapus beberapa jadwal
  di data yang sedang dipakai penonton. Apa yang kamu lakukan?
- **Pertanyaan varian:** Pintu parkir otomatis kadang tidak terbuka, kira-kira sebulan
  sekali. Kamu belum pernah berhasil membuatnya terjadi. Apa yang kamu kerjakan
  sekarang, dan apa yang kamu katakan ke pelapor?
- **Kriteria tuntas:** Pertanyaan pertama: tidak menghapus data yang sedang dipakai.
  Mencari jalan yang tidak merusak (pengecekan yang hanya membaca, atau mengulang di
  salinan atau data buatan), atau kalau tidak ada, meminta persetujuan pemilik data
  dengan cara mengembalikannya. Menyebut juga hasil apa yang membedakan kedua dugaan.
  Varian: menyiapkan supaya kejadian berikutnya meninggalkan bukti (catatan waktu,
  masukan, dan keadaan di titik yang membedakan dugaan), dan jujur ke pelapor bahwa
  sebabnya belum diketahui, apa yang dipantau, dan cara sementara membuka pintu.
- **Jawaban keliru yang lazim:** "Hapus saja, nanti diisi lagi." Atau "Sudah saya ubah
  sesuatu, seminggu aman, tiketnya ditutup."

## Hands-on
Latihan forensik singkat di `psql`: dari jejak di database, apakah dua baris ditulis
dalam satu transaksi? Kolom sistem `xmin` menyimpan id transaksi penulis baris. Hanya
tabel sementara, `idplab` tidak berubah.
- **Prediksi (pertanyaan ke mentee):** Empat order ditulis: (1) tanpa `BEGIN`, (2) di
  dalam `BEGIN ... COMMIT`, (3) di dalam transaksi yang item-nya ditolak `CHECK`, (4)
  tanpa `BEGIN` dengan item yang ditolak. Order mana yang tersisa, dan mana yang satu
  transaksi dengan item-nya?
- **Perintah:**
  ```
  cd ~/labs/db && docker compose up -d --wait
  docker compose exec -T db psql -U idp -d idplab -q <<'EOF'
  CREATE TEMP TABLE o (id int, cara text);
  CREATE TEMP TABLE i (order_id int CHECK (order_id > 0));
  INSERT INTO o VALUES (1, 'autocommit');
  INSERT INTO i VALUES (1);
  BEGIN;
  INSERT INTO o VALUES (2, 'satu transaksi');
  INSERT INTO i VALUES (2);
  COMMIT;
  BEGIN;
  INSERT INTO o VALUES (3, 'transaksi gagal');
  INSERT INTO i VALUES (-3);
  COMMIT;
  INSERT INTO o VALUES (4, 'autocommit gagal');
  INSERT INTO i VALUES (-4);
  SELECT o.id, o.cara, o.xmin = i.xmin AS satu_transaksi
  FROM o LEFT JOIN i ON i.order_id = o.id ORDER BY o.id;
  EOF
  ```
- **Hasil diharapkan:** Dua `ERROR: new row for relation "i" violates check constraint`,
  lalu tiga baris. Order 1: `f`. Order 2: `t`. Order 3 tidak ada. Order 4: `autocommit
  gagal` dengan `satu_transaksi` kosong.
- **Gerbang 2:** Kalau order 3 diduga tersisa: tanya apa yang dilakukan `COMMIT` pada
  transaksi yang sudah gagal. Order 4 adalah sidik jari "data setengah tersimpan".
