# K4. Refresh dan sinkronisasi dari database [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Database tetap sumber data utama; index pencarian adalah salinan.
  Salinan bisa terlambat sebentar (refresh) atau salah terus (pengiriman gagal).
- **Istilah:** **Refresh**: saat perubahan menjadi terlihat oleh pencarian.
  **Dual-write**: aplikasi menulis sendiri ke dua tempat. **Outbox**: tabel
  antrean perubahan di database. **Worker**: program latar yang mengerjakan
  antrean.
- **Mekanisme:** Refresh bawaan pada pemasangan Elasticsearch sendiri berjalan
  tiap satu detik, untuk index yang menerima pencarian dalam 30 detik terakhir.
  `refresh=wait_for` membuat permintaan menunggu sampai perubahan terlihat.
  Dual-write tidak punya transaksi bersama: tulisan database bisa berhasil
  sementara kiriman ke index gagal. Pada outbox, data dan catatan perubahan
  disimpan dalam satu transaksi; worker mengirim dan mengulang sampai berhasil.
  `_id` dokumen sama dengan id produk, sehingga kiriman ulang menimpa, bukan
  menggandakan. Nomor versi dari database (`version_type=external`) membuat
  kiriman lama ditolak.
- **Analogi:** Papan pengumuman yang menyalin buku induk. Analogi berhenti di
  sini: petugas manusia ingat yang terlewat, program hanya tahu yang dicatat.
- **Contoh konkret:** Harga berubah, transaksi menyimpan harga baru dan satu
  baris outbox, worker memperbarui dokumen produk itu.
- **Salah kaprah umum:** (1) "Refresh lambat adalah data hilang." (2) "Cukup
  `try` lalu catat log." Log tidak mengirim ulang. (3) "Outbox membuat salinan
  seketika." Ia membuat salinan pada akhirnya sama.
- **Sumber:**
  https://www.elastic.co/docs/manage-data/data-store/near-real-time-search ,
  https://www.elastic.co/docs/reference/elasticsearch/rest-apis/refresh-parameter ,
  https://www.elastic.co/docs/api/elasticsearch/operation/operation-index .
  Outbox adalah pola rancangan umum, dibahas lagi di 7-09.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan membalik urutan: kirim ke index dulu, baru commit
  database. "Sekarang aman," katanya. Apa yang masih bisa salah?
- **Pertanyaan varian:** Tiap dokumen produk di index memuat nama merek. Sebuah
  merek berganti nama di tabel `merek`. Apa yang harus masuk outbox?
- **Kriteria tuntas:** Kiriman berhasil lalu commit gagal: index memuat data
  yang tidak pernah ada di database. Varian: semua produk merek itu, dalam
  transaksi yang sama atau lewat satu tugas yang dipecah worker, karena index
  menyimpan salinan nama di tiap dokumen.
- **Jawaban keliru yang lazim:** "Percepat refresh."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Worker mati selama lima menit. Apakah
  perubahan yang terjadi saat itu hilang?
- **Perintah:**
  ```
  cd ~/labs/track9/9-04
  printf 'langkah | database | outbox | index\n' > k4.txt
  ```
  Isi empat baris: harga diubah, worker mati, worker hidup, sesudah refresh.
- **Hasil diharapkan:** Database benar sejak baris pertama, outbox menyimpan
  perubahan selama worker mati, index menyusul sesudah worker hidup dan
  refresh. Tidak hilang.
- **Gerbang 2:** Kapan baris outbox boleh ditandai terkirim?
