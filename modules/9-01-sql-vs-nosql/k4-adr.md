# K4. ADR: mencatat keputusan penyimpanan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a, ikuti urutannya)
- **Masalahnya:** Kelompok tugas Anda sepakat memakai format laporan tertentu.
  Dua bulan kemudian ada yang bertanya "kenapa begini?" dan tidak ada yang ingat.
  Akhirnya debat diulang, atau aturan dihapus lalu sesuatu rusak.
- **Inti:** Tulis satu halaman per keputusan penting: keadaan saat itu, apa
  yang dipilih, dan akibatnya. Namanya **ADR** (Architecture Decision Record,
  catatan keputusan rancangan sistem).
- **Istilah:** **Konteks**: keadaan dan angka saat memutuskan. **Konsekuensi**:
  akibat baik dan buruk. **Pemicu tinjau ulang**: kondisi terukur yang membuat
  keputusan diperiksa lagi.
- **Analogi:** Catatan dokter: keluhan, keputusan, kapan kontrol. Analogi
  berhenti di sini: ADR dibaca satu tim, bukan satu pasien.
- **Mekanisme:** Satu berkas bernomor, misalnya `docs/adr/0001-judul.md`,
  disimpan bersama kode. Bagiannya: Status (diusulkan, diterima, digantikan),
  Konteks, Keputusan, Alternatif, Konsekuensi, Kapan ditinjau ulang. Isi ADR
  yang sudah diterima tidak ditulis ulang; perubahan keputusan dicatat sebagai
  ADR baru.
- **Contoh nyata:** "Satu nomor tagihan hanya boleh tercatat sekali. Aturan unik
  dijaga database. Menghapusnya membuka tagihan ganda."
- **Salah kaprah:** "Harus panjang." "Cukup tulis hasilnya." Tanpa alasan, orang
  tidak bisa menilai apakah keputusan masih benar.
- **Pendalaman:** [S] ADR ikut ditinjau bersama perubahan kode. [B] Tes otomatis
  yang menjaga keputusan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Catatan tim kurir berbunyi: "Posisi kurir disimpan di database
  wide-column karena datanya besar dan teknologinya modern. Status: diterima."
  Apa yang hilang, dan angka apa yang Anda minta?
- **Pertanyaan varian:** Ketua baru ingin membatalkan aturan lama karena
  "sekarang sudah beda". ADR lama punya pemicu "anggota lebih dari 500". Apa yang
  Anda periksa sebelum setuju?
- **Kriteria tuntas:** Hilang: pola akses, angka (tulis per detik, lama
  disimpan), alternatif, akibat buruk, pemicu. "Modern" bukan alasan. Varian:
  hitung anggota sekarang, periksa apakah alasan di Konteks berubah, lalu catat
  keputusan baru tanpa menimpa yang lama.
- **Jawaban keliru yang lazim:** "Kalau sudah diterima, tidak boleh dipertanyakan."

## Hands-on
- **Tujuan:** mendapatkan satu angka untuk bagian Konteks.
- **Prediksi (pertanyaan ke mentee):** Mana yang lebih besar: tabel `pesanan`
  ditambah `pesanan_item`, atau 20.000 struk yang sama dalam bentuk JSON?
- **Perintah:** buat salinan JSON. `jsonb_build_object` membuat satu objek JSON,
  `jsonb_agg` mengumpulkan beberapa objek menjadi daftar.
  ```
  pm <<'SQL'
  DROP TABLE IF EXISTS lat_struk;
  CREATE TABLE lat_struk AS
  SELECT p.id, jsonb_build_object('kode', p.kode, 'total', p.total, 'items',
    (SELECT jsonb_agg(jsonb_build_object('nama', pr.nama, 'jumlah', i.jumlah, 'harga_satuan', i.harga_satuan) ORDER BY i.baris)
     FROM pesanan_item i JOIN produk pr ON pr.id = i.produk_id WHERE i.pesanan_id = p.id)) AS doc
  FROM pesanan p;
  SQL
  ```
- **Ukur lalu hapus.** `pg_table_size` memberi ukuran tabel dalam byte,
  `pg_size_pretty` mengubahnya ke kB.
  ```
  pm -c "SELECT relname, pg_size_pretty(pg_table_size(oid)) AS ukuran FROM pg_class WHERE relname IN ('pesanan', 'pesanan_item', 'lat_struk') ORDER BY 1"
  pm -c "DROP TABLE lat_struk"
  ```
- **Hasil diharapkan:** `lat_struk` kurang lebih dua kali ukuran tiap tabel,
  hampir sama dengan `pesanan` dan `pesanan_item` digabung (di mesin penulis
  kurang lebih 7,0 MB vs 3,6 MB dan 3,3 MB; angka Anda bisa berbeda).
- **Gerbang 2:** Nama field berulang di tiap dokumen, padahal `lat_struk` memuat
  lebih sedikit field daripada kedua tabel. Ukuran adalah satu angka
  konteks, bukan vonis: bandingkan juga pola baca dan tulisnya.
