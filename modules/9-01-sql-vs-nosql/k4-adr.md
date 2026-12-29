# K4. ADR: mencatat keputusan penyimpanan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** ADR (Architecture Decision Record) adalah catatan pendek satu
  keputusan: konteks, keputusan, alternatif, konsekuensi, dan status. Gunanya
  agar orang berikutnya tahu **mengapa**, sehingga bisa meninjau tanpa menebak.
- **Mekanisme:** Satu keputusan satu berkas bernomor, disimpan bersama kode
  (`docs/adr/0001-judul.md`). Bagian: **Status** (diusulkan, diterima,
  digantikan), **Konteks** (pola akses, angka, batasan), **Keputusan** (kalimat
  tegas), **Alternatif** beserta alasan ditolak, **Konsekuensi** baik dan buruk,
  serta **Kapan ditinjau ulang** dengan pemicu yang bisa diukur. ADR yang sudah
  diterima tidak diedit isinya. Bila berubah, tulis ADR baru yang menggantikan
  dan perbarui status yang lama.
- **Analogi:** Catatan dokter: diagnosis, alasan, dan kapan kontrol lagi.
  Analogi berhenti di sini: ADR dibaca banyak orang dan harus ringkas.
- **Contoh konkret:** "Idempotency key disimpan di tabel dengan `UNIQUE`, karena
  satu pembayaran tidak boleh tercatat dua kali; bila tabel dihapus
  constraint-nya, jaminan itu hilang."
- **Salah kaprah umum:** (1) "ADR dokumen desain lengkap." Satu atau dua
  halaman. (2) "Cukup tulis keputusannya." Tanpa alasan dan konsekuensi, tidak
  bisa ditinjau. (3) "Keputusan harus final." Keputusan baik menyebut kapan ia
  berhenti benar.
- **Pendalaman:** [S] Masukkan ADR ke review pull request. [B] Fitness function:
  tes otomatis yang menjaga keputusan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** ADR tim kurir berbunyi: "Posisi kurir disimpan di database
  wide-column karena datanya besar dan teknologinya modern. Status: diterima."
  Apa yang hilang, dan data apa yang Anda minta sebelum meninjaunya?
- **Pertanyaan varian:** ADR menyatakan "satu PostgreSQL cukup". Volume naik
  30 kali lipat. Apa yang harus sudah ada di ADR itu, dan apa yang Anda lakukan
  dengan berkasnya?
- **Kriteria tuntas:** Hilang: pola akses dan angka (tulis per detik, query yang
  dipakai, retensi), alternatif, konsekuensi (join, konsistensi, biaya
  operasi), dan pemicu tinjau ulang. "Modern" bukan alasan. Varian: asumsi
  angka dan pemicu; ADR baru yang menggantikan, ADR lama berstatus digantikan.
- **Jawaban keliru yang lazim:** "Edit saja ADR lamanya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Mana yang lebih besar, tabel `pesanan`
  ditambah `pesanan_item`, atau 20.000 struk yang sama dalam `jsonb`?
- **Perintah:** (angka untuk bagian Konteks)
  ```
  pm <<'SQL'
  DROP TABLE IF EXISTS lat_struk;
  CREATE TABLE lat_struk AS
  SELECT p.id, jsonb_build_object('kode', p.kode, 'total', p.total, 'items',
    (SELECT jsonb_agg(jsonb_build_object('nama', pr.nama, 'jumlah', i.jumlah, 'harga_satuan', i.harga_satuan) ORDER BY i.baris)
     FROM pesanan_item i JOIN produk pr ON pr.id = i.produk_id WHERE i.pesanan_id = p.id)) AS doc
  FROM pesanan p;
  SELECT relname, pg_size_pretty(pg_table_size(oid)) AS ukuran FROM pg_class WHERE relname IN ('pesanan', 'pesanan_item', 'lat_struk') ORDER BY 1;
  DROP TABLE lat_struk;
  SQL
  ```
- **Hasil diharapkan:** `lat_struk` kurang lebih dua kali ukuran tiap tabel,
  hampir sama dengan `pesanan` dan `pesanan_item` digabung (di mesin penulis
  kurang lebih 7,0 MB vs 3,6 MB dan 3,3 MB; angka Anda bisa berbeda).
- **Gerbang 2:** Nama field berulang di tiap dokumen, padahal `lat_struk` memuat
  lebih sedikit field daripada kedua tabel. Ukuran adalah satu angka
  konteks, bukan vonis: bandingkan juga pola baca dan tulisnya.
