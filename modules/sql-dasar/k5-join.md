# K5. JOIN [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `JOIN` memasangkan baris dari dua tabel berdasarkan syarat, biasanya foreign key sama dengan primary key.
- **Mekanisme:** `JOIN ... ON` menghasilkan satu baris untuk setiap pasangan yang memenuhi syarat. `JOIN` (inner) membuang baris tanpa pasangan; `LEFT JOIN` mempertahankan semua baris tabel kiri dan mengisi sisi kanan dengan `NULL` (kosong).
- **Analogi:** Mencocokkan daftar pesanan dengan buku anggota lewat nomor anggota. Analogi berhenti di sini: database memasangkan menurut syarat yang Anda tulis, sekalipun syarat itu keliru.
- **Contoh konkret:** `FROM pesanan p JOIN mahasiswa m ON m.id = p.mahasiswa_id`; `p` dan `m` adalah nama pendek (alias).
- **Salah kaprah umum:** (1) "`JOIN` tahu sendiri kolom mana yang berhubungan." (2) "Satu mahasiswa selalu satu baris hasil."
- **Pendalaman:** [S] Tiga tabel atau lebih digabung dengan menambah `JOIN ... ON` satu per satu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Laporan "semua mahasiswa dan pesanannya" ditulis `FROM pesanan p LEFT JOIN mahasiswa m ON m.id = p.mahasiswa_id`, tetapi Eka, yang belum pernah memesan, tetap tidak muncul. Mengapa?
- **Pertanyaan varian:** `LEFT JOIN` dari `mahasiswa` sudah benar, lalu ditambah `WHERE p.status = 'lunas'`. Mengapa Eka hilang lagi?
- **Kriteria tuntas:** `LEFT JOIN` mempertahankan tabel kiri, di sini `pesanan`; `mahasiswa` harus di kiri. Varian: `status` milik Eka `NULL`, sehingga `WHERE` membuang barisnya; pindahkan syarat ke `ON`.
- **Jawaban keliru yang lazim:** "Datanya hilang dari database."

## Hands-on
Di dalam `psql` (lihat Persiapan di `index.md`).
- **Prediksi (pertanyaan ke mentee):** Bila `pesanan` digabung dengan `item_pesanan`, kira-kira berapa baris hasilnya?
- **Perintah:**
  ```sql
  SELECT p.id, m.nama, p.tanggal
  FROM pesanan p
  JOIN mahasiswa m ON m.id = p.mahasiswa_id
  ORDER BY p.id;
  SELECT m.id, m.nama, p.id AS pesanan
  FROM mahasiswa m
  LEFT JOIN pesanan p ON p.mahasiswa_id = m.id
  ORDER BY m.id, p.id;
  SELECT count(*) FROM pesanan p
  JOIN item_pesanan i ON i.pesanan_id = p.id;
  ```
- **Hasil diharapkan:** 7 baris pesanan dengan nama pembeli; lalu 9 baris, Eka Putri (5) dan Budi Santoso (6) dengan kolom `pesanan` kosong; terakhir `10`, satu baris per item.
- **Gerbang 2:** Mentee menjelaskan mengapa Ayu muncul dua kali dan mengapa Eka hanya muncul pada `LEFT JOIN`.
