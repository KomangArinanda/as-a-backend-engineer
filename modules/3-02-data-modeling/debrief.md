# Debrief

## Jelaskan balik
1. Dengan kata sendiri: tiga anomali (update, insert, delete) di
   `orders_legacy`, dan satu keputusan desain yang menghilangkan masing-masing.
2. Kenapa `NUMERIC(15,2)` dan bukan `FLOAT` untuk uang, dan kenapa
   `TIMESTAMPTZ` dan bukan `TIMESTAMP` untuk `created_at`? Beri satu kejadian
   nyata yang dicegah tiap pilihan.
3. Apa bedanya `unit_price` di `order_items` dan `total_amount` di `orders`
   sebagai denormalisasi? Mana yang snapshot, mana yang turunan, dan siapa
   sumber kebenaran masing-masing?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Tim analitik ingin laporan "penjualan per kota pelanggan"
  cepat dan mengusulkan menaruh `customer_city` dan `customer_name` langsung
  di tabel `orders`, "supaya tidak perlu JOIN". Kolom `customers.city` sudah
  ada. Sebulan setelah dirilis, satu pelanggan pindah kota dan laporan
  menampilkan dua kota untuk orang yang sama. Di tabel `orders` juga ada
  kolom `status VARCHAR(16)` tanpa constraint ("supaya fleksibel").
  Jelaskan: (a) pertanyaan yang kamu ajukan sebelum menyetujui usulan itu,
  (b) kapan usulan itu boleh dan bagaimana kamu menjaganya, (c) apa yang
  bermasalah pada `status` tanpa constraint dan perbaikannya tanpa
  menyentuh setiap query laporan, (d) satu tabel anak `order_items` ingin
  menyimpan daftar item sebagai teks dipisah koma "karena kita tidak pernah
  JOIN ke sana": kenapa itu keliru.
- **Kriteria tuntas:** (a) Apakah JOIN benar-benar lambat dan sudah diukur
  (dengan index di FK)? Apa sumber kebenarannya (`customers`)? Siapa yang
  menjaga salinan tetap sama, dan query apa yang mengujinya? (b) Boleh bila
  ada ukuran nyata, satu penulis (trigger atau satu method service), uji
  konsistensi berkala, dan nama kota di order memang berarti "kota saat
  order" (snapshot sah, mis. alamat kirim) dan bukan kota pelanggan
  sekarang. Kalau maksudnya kota sekarang, salinannya liar. (c) Nilai di
  luar daftar masuk diam-diam (`'paid'`, `'Paid '`), laporan kurang, dan
  perbaikannya: bersihkan data (`upper(btrim(...))`) lalu `CHECK` atau
  tabel referensi dengan FK, bukan `lower()` di tiap query. (d) CSV tidak bisa
  di-JOIN, tidak punya FK, tidak bisa dijaga ejaannya, tidak punya
  tempat untuk quantity atau harga, dan asumsi "tidak pernah" adalah tebakan
  tentang masa depan. Perbaikan: tabel `order_items`. Bonus: menyebut
  `ADD CONSTRAINT ... NOT VALID` lalu `VALIDATE` untuk tabel besar, atau
  indeks di sisi FK ketika JOIN-nya dipakai.
