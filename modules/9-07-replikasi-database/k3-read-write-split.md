# K3. Read/write split [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Perpustakaan punya satu meja untuk meminjam dan untuk bertanya
  letak buku. Antrean pertanyaan menahan antrean peminjaman.
- **Inti:** Aplikasi mengirim tulisan ke primary dan sebagian pembacaan ke
  replica. Pembacaan yang harus terbaru tetap ke primary.
- **Istilah:** *read/write split*, *pool* (kumpulan koneksi siap pakai, modul
  9-06), *read-after-write* (membaca data yang baru saja Anda tulis).
- **Analogi:** Papan pengumuman hasil salinan untuk dibaca ramai-ramai, buku asli
  di ruang dosen. Analogi berhenti di sini: papan disalin sesekali, replica
  disalin terus menerus.
- **Mekanisme:**
  1. Aplikasi memegang dua pool: satu ke primary, satu ke replica.
  2. Kode memilih pool per pekerjaan.
  3. Tulisan dan pembacaan penentu keputusan ke primary.
  4. Pembacaan yang boleh sedikit tertinggal ke replica.
- **Contoh konkret:** `DatabaseConfig.java` (dua pool) dan `PesananRepository.java`.
- **Salah kaprah umum:** "Database otomatis memilih sendiri replica untuk SELECT."
  "Semua SELECT aman dipindah ke replica."
- **Rangkuman:** dua pool; pilih berdasarkan toleransi data lama; bila ragu, primary.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sesudah pengguna mengganti password, permintaan login berikutnya memeriksa password lewat replica. Apa yang bisa dialami pengguna, dan bagaimana Anda mengaturnya?
- **Pertanyaan varian:** Halaman video menampilkan jumlah penonton. Dari server mana angka itu dibaca?
- **Kriteria tuntas:** Password baru bisa ditolak (atau yang lama diterima) selama replica tertinggal; pemeriksaan password dibaca dari primary. Varian: replica cukup, sedikit terlambat tidak merugikan.
- **Jawaban keliru yang lazim:** "Login hanya membaca, jadi ke replica."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Aplikasi awal sudah punya dua pool. Dari server mana ia membaca daftar menu saat ini?
- **Perintah:**
  ```
  grep -n "JdbcTemplate jdbc = " src/main/java/lab/idp/toko/PesananRepository.java
  nyala
  curl -s localhost:58970/api/menu; echo
  curl -s -X POST 'localhost:58970/api/pesanan?pemesan=Sari&menu=1'; echo
  mati
  ```
- **Hasil diharapkan:** Dua baris `jdbc = primary`. Menu tampil dengan `"dari":"primary"`. Pesanan menjawab `{"id":...}`; nomornya bisa berbeda.
- **Gerbang 2:** Memiliki pool ke replica belum cukup; kode yang menentukan pool mana yang dipakai.
