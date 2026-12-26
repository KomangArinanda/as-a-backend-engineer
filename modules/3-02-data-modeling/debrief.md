# Debrief

## Jelaskan balik
1. Dengan kata sendiri: tiga anomali (update, insert, delete) di
   `orders_legacy`, dan satu keputusan desain yang menghilangkan masing-masing.
2. Kenapa `NUMERIC(15,2)` dan bukan `FLOAT` untuk uang, dan kenapa
   `TIMESTAMPTZ` dan bukan `TIMESTAMP` untuk `created_at`? Untuk tiap pilihan,
   karang satu kejadian yang dicegah di aplikasi pilihanmu sendiri, bukan contoh
   dari halaman materi.
3. Apa bedanya `unit_price` di `order_items` dan `total_amount` di `orders`
   sebagai denormalisasi? Mana yang snapshot, mana yang turunan, dan siapa
   sumber kebenaran masing-masing?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Aplikasi pusat kebugaran mencatat tabel `kunjungan`. Tim
  analitik ingin laporan "kunjungan per tingkat keanggotaan" cepat, lalu
  mengusulkan menyalin `tingkat` dari tabel `member` ke tiap kunjungan. Sebulan
  sesudah rilis, seorang member naik tingkat dan dua laporan memberi angka
  berbeda. Kolom `member.tingkat` bertipe `VARCHAR(16)` tanpa aturan apa pun dan
  sudah berisi beberapa ejaan. Tabel `member` juga memuat `id_cabang`,
  `nama_cabang`, dan `alamat_cabang`. Jelaskan: (a) pertanyaan yang kamu ajukan
  sebelum menyetujui salinan `tingkat`, (b) kapan salinan itu boleh, dan
  bagaimana menjaganya, (c) cara membereskan `tingkat` tanpa menyentuh tiap query
  laporan, (d) apa yang salah dengan kolom cabang, apa akibatnya saat cabang
  pindah alamat, dan bentuk penggantinya.
- **Kriteria tuntas:** (a) Apakah `JOIN` benar-benar lambat dan sudah diukur
  (dengan index di FK)? "Tingkat" di laporan maksudnya saat berkunjung atau
  sekarang? Siapa sumber kebenarannya, siapa satu penulisnya, apa query ujinya?
  (b) Boleh kalau maksudnya tingkat saat berkunjung: itu snapshot yang diisi
  dalam transaksi yang sama dan tidak ikut berubah (beri nama yang jelas, mis.
  `tingkat_saat_datang`). Kalau maksudnya tingkat sekarang, pakai `JOIN`; salinan
  hanya setelah terukur lambat, dengan satu penulis dan query uji. (c) Bersihkan
  data dulu (mis. `upper(btrim(...))`), lalu pasang `CHECK ... IN` atau tabel
  referensi dengan FK. (d) `nama_cabang` dan `alamat_cabang` ditentukan
  `id_cabang`, bukan member (transitif, melanggar 3NF). Alamat harus diubah di
  banyak baris dan bisa tidak sepakat. Pindahkan ke tabel `cabang`, `member`
  cukup menyimpan `id_cabang` sebagai FK.
  Bonus: `NOT VALID` lalu `VALIDATE CONSTRAINT` untuk tabel besar.
