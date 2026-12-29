# K1. Memilih List, Set, atau Map [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Struktur data adalah cara menyusun data di memori. **List** menyimpan urutan dan menerima nilai ganda, **Set** menyimpan nilai unik, **Map** menghubungkan key unik dengan value.
- **Mekanisme:** Pilih berdasarkan pertanyaan yang akan diajukan program. Urutan dan posisi: `ArrayList`. Sudah ada atau belum: `HashSet` (`LinkedHashSet` bila urutan masuk penting, `TreeSet` bila harus terurut). Ambil data lewat penanda: `HashMap` (`LinkedHashMap`, `TreeMap` dengan aturan yang sama). Satu fitur boleh memakai dua struktur sekaligus.
- **Analogi:** List seperti daftar hadir yang ditulis berurutan, Set seperti cap tanda masuk (sudah atau belum), Map seperti loker bernomor. Analogi berhenti di loker: key Map tidak harus angka berurutan.
- **Salah kaprah umum:** (1) "`HashMap` menjaga urutan masuk." Tidak ada jaminan. (2) "Satu struktur harus melayani semua kebutuhan." (3) "Set bisa diambil dengan nomor urut." Set tidak punya `get(0)`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi perpustakaan membutuhkan: (a) riwayat peminjaman sesuai kejadian, (b) mengambil data buku lewat ISBN, (c) daftar anggota yang pernah meminjam tanpa nama ganda. Struktur apa untuk masing-masing, dan mengapa?
- **Pertanyaan varian:** Sebuah undian harus menolak nomor tiket yang didaftarkan dua kali, lalu mencetak semua nomor dari yang terkecil. Struktur apa yang Anda pilih, dan mengapa?
- **Kriteria tuntas:** (a) `List`, karena urutan dan pengulangan penting. (b) `Map` dengan key ISBN. (c) `Set` (boleh `LinkedHashSet`). Varian: `TreeSet` (unik sekaligus terurut). Alasan harus menyebut kebutuhan, bukan nama struktur saja.
- **Jawaban keliru yang lazim:** "Semua `ArrayList` saja." "Map untuk (c) dengan value kosong" (bisa, tetapi Set menyatakan maksudnya).

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Nama yang datang: Rio, Ani, Ani, Dewa, Rio, Ani. Apa isi List, `LinkedHashSet`, dan `LinkedHashMap` hitungan?
- **Perintah:**
  ```
  mkdir -p ~/labs/struktur-data/coba
  cd ~/labs/struktur-data/coba
  cp <path-repo>/modules/struktur-data/aset/contoh/Koleksi.java .
  java -Xmx256m Koleksi.java
  ```
- **Hasil diharapkan:** `List : [Rio, Ani, Ani, Dewa, Rio, Ani]`, `Set  : [Rio, Ani, Dewa]`, `Map  : {Rio=2, Ani=3, Dewa=1}`.
- **Gerbang 2:** Mentee mengganti `LinkedHashSet` menjadi `TreeSet`, memprediksi urutannya lebih dulu, lalu menjelaskan bedanya.
