# K2. Pagination offset dan cursor [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Daftar dikirim sepotong-sepotong. Offset memakai nomor halaman (posisi); cursor memakai tanda baris terakhir yang sudah diterima.
- **Mekanisme:** Offset: database mengurutkan, melewati `page x size` baris, lalu mengambil `size`. Cursor (keyset): server mengembalikan tanda berisi nilai urutan baris terakhir, lalu meminta baris sesudahnya. Keduanya memerlukan urutan yang unik, sehingga `id` dipakai sebagai penentu terakhir.
- **Analogi:** Offset seperti "buka halaman 3", cursor seperti pembatas buku. Berhenti di sini: isi buku tidak bergeser, sedangkan tabel bisa.
- **Contoh konkret:** Hands-on di bawah: satu baris baru di depan membuat baris lama muncul lagi di halaman berikutnya.
- **Salah kaprah umum:** (1) "Urut berdasarkan waktu sudah cukup unik." (2) "`size` biar client yang menentukan tanpa batas."
- **Pendalaman:** [S] Offset dalam makin lambat karena baris yang dilewati tetap dibaca.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi obrolan memuat pesan lama saat pengguna menggulir ke atas, sementara pesan baru terus masuk. Anda memilih offset atau cursor, dan apa isi cursor-nya?
- **Pertanyaan varian:** Sebuah feed diurutkan berdasarkan jumlah suka, yang berubah setiap saat, dan memakai cursor. Apa yang bisa terjadi saat pengguna memuat potongan berikutnya?
- **Kriteria tuntas:** Cursor, berisi waktu pesan tertua yang sudah diterima dan `id` sebagai penentu; offset akan bergeser. Varian: baris berpindah melewati tanda posisi sehingga muncul dua kali atau terlewat, karena cursor mengandaikan nilai urutan stabil; pilih urutan yang tidak berubah atau bekukan peringkatnya.
- **Jawaban keliru yang lazim:** "Cursor selalu aman untuk urutan apa pun."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila satu pengumuman baru terbit di antara halaman 1 dan halaman 2 (masing-masing 3 baris), apa isi halaman 2?
- **Perintah:**
  ```
  pm -c 'BEGIN' \
    -c 'SELECT id FROM pengumuman ORDER BY dibuat_pada DESC, id DESC LIMIT 3' \
    -c "INSERT INTO pengumuman (judul, isi, kategori) VALUES ('Baru','x','AKADEMIK')" \
    -c 'SELECT id FROM pengumuman ORDER BY dibuat_pada DESC, id DESC LIMIT 3 OFFSET 3' \
    -c 'ROLLBACK'
  ```
- **Hasil diharapkan:** Id terakhir halaman 1 muncul lagi sebagai id pertama halaman 2 (misalnya `31, 30, 29` lalu `29, 28, 27`; angkanya bergantung isi data). `ROLLBACK` membatalkan baris uji.
- **Gerbang 2:** Mentee menjelaskan pergeseran posisi dengan kalimat sendiri.
