# K1. Dari kebutuhan ke tabel [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Sebelum menulis kode, ubah cerita pengguna menjadi daftar benda, informasi tiap benda, dan hubungan antarbenda. Benda menjadi tabel, informasi menjadi kolom, hubungan menjadi foreign key.
- **Mekanisme:** Cari kata benda (buku, peminjaman). Kejadian yang berulang dan perlu diingat mendapat tabel sendiri, satu baris per kejadian. Aturan "selalu ada" menjadi `NOT NULL`, "harus menunjuk yang ada" menjadi foreign key, batas panjang menjadi `VARCHAR(n)`, batas nilai menjadi `CHECK`.
- **Analogi:** Formulir dan buku tamu: data buku adalah kartu katalog, tiap peminjaman satu baris baru di buku tamu. Berhenti di sini: database menolak sendiri isian yang melanggar aturan.
- **Contoh konkret:** Persewaan sepeda: kolom `penyewa` di tabel `sepeda` menimpa nama lama; tabel `sewa` menyimpan keduanya.
- **Salah kaprah umum:** (1) "Cukup tambah kolom di tabel yang sudah ada." Riwayat tertimpa. (2) "Aturan cukup dicek di aplikasi." Data bisa masuk lewat jalur lain.
- **Pendalaman:** [S] normalisasi (3-02).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kantin ingin mencatat setiap kali sebuah meja dipakai: oleh siapa, kapan mulai, kapan selesai. Tabel apa yang Anda buat, dan kolom mana yang boleh kosong?
- **Pertanyaan varian:** Bengkel menyimpan `tanggal_servis_terakhir` di tabel `motor`. Pertanyaan apa yang tidak akan pernah bisa dijawab?
- **Kriteria tuntas:** Tabel `meja` dan tabel pemakaian dengan foreign key; hanya waktu selesai boleh kosong. Varian: riwayat servis sebelumnya (berapa kali, kapan saja).
- **Jawaban keliru yang lazim:** "Tambah kolom `dipakai_oleh` di tabel meja."

## Hands-on
Di folder proyek, sesudah Persiapan di `index.md`.
- **Prediksi (pertanyaan ke mentee):** Menurut Anda, tabel apa yang sudah ada di database ini, dan apa yang belum?
- **Perintah:**
  ```
  pm -c '\dt'
  pm -c '\d buku'
  pm -c 'SELECT * FROM buku'
  cat src/main/java/lab/idp/pinjam/entity/Peminjaman.java
  ```
- **Hasil diharapkan:** Tabel `buku` dan `flyway_schema_history`; `buku` berisi 3 baris; entity `Peminjaman` menyebut buku, peminjam, dan dua waktu, tetapi tabelnya belum ada.
- **Gerbang 2:** Mentee menjelaskan mengapa peminjaman bukan kolom di `buku`.
