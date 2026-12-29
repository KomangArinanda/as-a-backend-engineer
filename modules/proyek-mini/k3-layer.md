# K3. Layer: controller, service, repository [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Controller menerjemahkan HTTP, service memegang aturan bisnis dan batas transaksi, repository berbicara dengan database. DTO adalah bentuk data di luar, entity bentuk data di dalam.
- **Mekanisme:** `@Transactional` pada service membuat semua perubahan di satu method berhasil bersama atau batal bersama, dan membuat perubahan pada entity yang sedang dikelola ditulis saat commit (dirty checking, 4-03). `kunciById` di proyek ini mengunci baris buku sampai transaksi selesai, sehingga dua peminjam buku terakhir dilayani bergantian (dibahas lengkap di 4-08).
- **Analogi:** Restoran: pelayan, koki, gudang. Berhenti di sini: koki yang membatalkan pesanan tidak bisa membuat bahan utuh kembali, sedangkan transaksi bisa.
- **Contoh konkret:** `nonaktifkan` anggota tanpa `@Transactional`: respons menyebut `aktif:false`, database tetap `true`.
- **Salah kaprah umum:** (1) "Controller boleh langsung memakai repository supaya pendek." Aturan jadi tercecer. (2) "Respons benar berarti data tersimpan."
- **Pendalaman:** [S] ArchUnit menjaga arah dependency (4-06).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aturan "satu mahasiswa paling banyak meminjam tiga ruang" diletakkan di layer mana, dan apa yang salah bila diletakkan di controller?
- **Pertanyaan varian:** Jadwal malam hari menonaktifkan anggota lama. Aturan "anggota yang masih berutang tidak boleh dinonaktifkan" sekarang ada di controller. Apa yang terjadi, dan apa yang Anda ubah?
- **Kriteria tuntas:** Di service, karena semua jalur masuk melewatinya; di controller, jalur lain melewatkannya. Varian: jadwal tidak melewati controller sehingga anggota berutang ikut dinonaktifkan; pindahkan aturan ke service.
- **Jawaban keliru yang lazim:** "Di controller, karena request datang ke sana."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berkas mana yang memanggil `bukuRepository`, dan adakah controller di antaranya?
- **Perintah:**
  ```
  grep -rln 'bukuRepository' src/main/java
  grep -rn 'Transactional' src/main/java
  ```
- **Hasil diharapkan:** Hanya `BukuService.java` dan `PeminjamanService.java`; anotasi ada di kedua service, tidak di controller.
- **Gerbang 2:** Mentee menunjukkan urutan panggilan untuk `POST /api/buku`.
