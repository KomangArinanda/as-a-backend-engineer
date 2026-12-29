# Break-it

Hanya di lab (`~/labs/track9/9-01`). Jalankan skill `preflight` (kategori
Break-it) dulu. Tugas mandiri harus sudah lolos review hasil. Jangan memberi
tahu mentee isi `rusak.sh` sebelum ia selesai mendiagnosis.

**Untuk mentee, sebelum mulai:** Break-it adalah latihan mencari penyebab
masalah yang sengaja dibuat di komputer Anda sendiri. Tidak ada yang rusak
permanen. **Larik** berarti daftar berurutan di dalam JSON, dan **elemen** adalah
satu isi daftar itu. Jelaskan cara membaca query gejala: ia memecah daftar
pesanan di tiap dokumen, memilih toko nomor 7, lalu menghitung per nama.

## Skenario 1: Satu toko, dua nama di laporan
- **Prasyarat:** review hasil lolos, `pm` terdefinisi.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  ```
  Skrip membuat `pelanggan_doc` (satu dokumen per pelanggan, berisi larik
  pesanan beserta data toko), lalu menjalankan fitur "ganti nama toko".
  Beri tahu mentee: "Toko 7 sudah berganti nama. Laporan omzet toko yang
  membaca `pelanggan_doc` sekarang terlihat aneh. Cari penyebabnya."
  ```
  pm -c "SELECT p->'toko'->>'id' AS toko_id, p->'toko'->>'nama' AS toko, count(*) AS pesanan, sum((p->>'total')::numeric) AS total FROM pelanggan_doc CROSS JOIN LATERAL jsonb_array_elements(doc->'pesanan') p WHERE p->'toko'->>'id' = '7' GROUP BY 1, 2 ORDER BY 2"
  ```
- **Gejala:** Tidak ada error. Satu `toko_id` muncul dua baris: `Toko 7` dengan
  900 pesanan (`174960000.00`) dan `Toko Tujuh Jaya` dengan 100 pesanan
  (`19520000.00`). Tabel `toko` hanya memuat `Toko Tujuh Jaya`.
- **Petunjuk 1 (penuntun):** Di berapa tempat nama toko 7 disimpan sekarang?
- **Petunjuk 2 (arah):** Buka satu dokumen yang memuat toko 7. Bandingkan nama
  toko pada tiap elemen larik `pesanan`, termasuk posisinya.
- **Akar masalah:** Data relasional (toko, pesanan) dipaksa menjadi dokumen
  bersarang, sehingga nama toko disalin ke tiap elemen larik. Kode ganti nama
  hanya memperbarui elemen pertama (`{pesanan,0,toko,nama}`). Database tidak
  tahu salinan itu harus sama.
- **Perbaikan benar:** Simpan referensi, bukan salinan yang harus selalu
  mutakhir. Buang `nama` dan `kota` dari dokumen lalu join saat membaca, atau
  hapus `pelanggan_doc` dan buat laporan dari tabel relasional:
  ```
  pm <<'SQL'
  UPDATE pelanggan_doc SET doc = jsonb_set(doc, '{pesanan}',
    (SELECT jsonb_agg(p #- '{toko,nama}' #- '{toko,kota}' ORDER BY n)
     FROM jsonb_array_elements(doc->'pesanan') WITH ORDINALITY e(p, n)));
  SELECT t.id AS toko_id, t.nama AS toko, count(*) AS pesanan, sum((p->>'total')::numeric) AS total
  FROM pelanggan_doc CROSS JOIN LATERAL jsonb_array_elements(doc->'pesanan') p
  JOIN toko t ON t.id = (p->'toko'->>'id')::bigint
  WHERE t.id = 7 GROUP BY t.id, t.nama;
  SELECT count(*) AS salinan_tersisa FROM pelanggan_doc CROSS JOIN LATERAL jsonb_array_elements(doc->'pesanan') p WHERE p->'toko' ? 'nama';
  SQL
  ```
  Hasil: satu baris, `Toko Tujuh Jaya`, `1000`, `194480000.00`, dan
  `salinan_tersisa` `0`. Memperbarui semua elemen dengan satu skrip hanya
  membereskan hari ini. Ganti nama berikutnya akan gagal dengan cara yang sama.
  Bila nama lama memang harus tampil di struk, simpan sebagai snapshot dengan
  nama field yang jelas (`nama_saat_beli`) dan jangan pernah diubah, sementara
  laporan memakai `toko.nama`.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  pm -c "SELECT nama, to_regclass('pelanggan_doc') IS NULL AS bersih FROM toko WHERE id = 7"
  ```
  Hasil: `Toko 7 | t`.
- **Pertanyaan pencegahan:** "Bagaimana Anda mengetahui ada salinan yang tidak
  sama sebelum bagian keuangan menemukannya?" (Query pencocokan berkala antara dokumen
  dan tabel sumber, satu penulis untuk tiap salinan, atau tidak menyalin.)
