# K2. Waktu: `Instant`, zona WIB/WITA/WIT, dan simpan UTC [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `Instant` adalah satu titik pada garis waktu, sama di seluruh dunia. Jam dinding (`LocalDateTime`) baru menunjuk satu titik setelah diberi zona. Simpan titik waktu sebagai UTC, lalu ubah ke zona pembaca hanya saat ditampilkan atau dikelompokkan menurut hari.
- **Mekanisme:** WIB (`Asia/Jakarta`) = UTC+7, WITA (`Asia/Makassar`) = UTC+8, WIT (`Asia/Jayapura`) = UTC+9. Masuk: `jamDinding.atZone(zonaPencatat).toInstant()`. Keluar: `instant.atZone(zonaPembaca)`. Satu hari di suatu zona adalah rentang dari 00:00 sampai sebelum 00:00 hari berikutnya.
- **Analogi:** `Instant` seperti momen kembang api; tiap kota membaca jam yang berbeda pada dindingnya. Analogi berhenti pada aturan zona: aturan dapat diubah pemerintah, sehingga pakai nama zona, bukan menambah jam sendiri.
- **Salah kaprah umum:** (1) "Server di Indonesia, jadi jamnya WIB." Zona mesin adalah pengaturan, dan server sering memakai UTC. (2) "Simpan jam lokal tanpa zona, semua orang tahu maksudnya." (3) "Hari ini sama untuk semua cabang."

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kasir Jakarta mencatat transaksi A pada `2026-05-10 14:00` dan kasir Jayapura mencatat B pada `2026-05-10 15:00`, keduanya jam setempat tanpa zona. Mana yang lebih dulu, dan data apa yang seharusnya disimpan?
- **Pertanyaan varian:** Tulis dua `Instant` pembatas untuk laporan bulan Agustus 2026 cabang Makassar, beserta operator perbandingannya.
- **Kriteria tuntas:** Pertama: B lebih dulu (06:00 UTC, sedangkan A 07:00 UTC); simpan `Instant` hasil konversi dengan zona cabang, dan bila perlu tampilan lokal simpan juga nama zonanya. Varian: `2026-07-31T16:00:00Z` ≤ t < `2026-08-31T16:00:00Z`; batas akhir eksklusif.
- **Jawaban keliru yang lazim:** "A lebih dulu karena 14 lebih kecil dari 15." "Batas akhir 23:59."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Satu `Instant` `2026-08-16T16:30:00Z`. Tanggal dan jam berapa di WIB, WITA, dan WIT?
- **Perintah:**
  ```
  cd ~/labs/uang-waktu-encoding/coba
  cp <path-repo>/modules/uang-waktu-encoding/aset/contoh/Waktu.java .
  java -Xmx256m Waktu.java
  java -Xmx256m -Duser.timezone=Europe/London Waktu.java
  ```
- **Hasil diharapkan:** WIB `2026-08-16 23:30`, WITA `2026-08-17 00:30`, WIT `2026-08-17 01:30`; `10.00 di WIB` = `03:00:00Z`, `10.00 di WIT` = `01:00:00Z`; hari 17 Agustus WITA dari `2026-08-16T16:00:00Z` sampai `2026-08-17T16:00:00Z`. Keluaran kedua sama persis karena zona selalu disebut.
- **Gerbang 2:** Mentee menjelaskan mengapa mengubah `user.timezone` tidak mengubah keluaran.
