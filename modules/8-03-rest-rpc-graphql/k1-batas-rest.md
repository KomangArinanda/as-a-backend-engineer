# K1. Batas REST: over-fetching dan under-fetching [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Pada REST, server menentukan bentuk tiap resource. Satu layar sering menerima data yang tidak dipakai (over-fetching) dan tetap harus memanggil berkali-kali (under-fetching).
- **Mekanisme:** `GET /api/pesanan` hanya berisi pesanan. Nama pelanggan dan nama produk ada di resource lain, jadi klien mengikuti id satu per satu. Panggilan yang bergantung pada hasil sebelumnya tidak bisa dikirim bersamaan, sehingga latensi jaringan menumpuk.
- **Analogi:** Seperti loket yang hanya memberi formulir utuh per jenis: Anda mengantre di beberapa loket dan membawa pulang banyak isian yang tidak dibaca.
- **Salah kaprah umum:** (1) "REST berarti satu tabel satu endpoint." Resource boleh mewakili kebutuhan klien, bukan tabel. (2) "Field tambahan tidak berbahaya." Field internal yang ikut terkirim bisa dibaca siapa saja yang menerima response.
- **Pendalaman:** [S] Sparse fieldsets (`?fields=`), parameter `include`, dan endpoint gabungan per layar (Backend for Frontend).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah endpoint daftar mengembalikan 40 field. Aplikasi mobile hanya memakai 10, dan tim ingin menghapus 30 sisanya dari response. Apa yang Anda periksa dulu, dan apa cara yang lebih aman?
- **Pertanyaan varian:** Kapan over-fetching tidak layak diperbaiki?
- **Kriteria tuntas:** Response adalah kontrak: klien lain atau versi aplikasi lama bisa memakai field itu. Periksa pemakai (log akses, pemilik integrasi); aman dengan bentuk atau endpoint baru, atau field opsional, lalu penghapusan bertahap dengan pengumuman. Varian: jika ukurannya kecil dibanding biaya jaringan dan pemeliharaan, klien sedikit, dan tidak ada data sensitif; keputusan berdasarkan pengukuran.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa panggilan REST yang diperlukan untuk layar daftar pesanan pelanggan 1 (lima pesanan, tiga item tiap pesanan, delapan produk)?
- **Perintah:**
  ```
  cd ~/labs/track8/8-03
  mulai
  curl -s "$B/api/pesanan?pelangganId=1"; echo
  curl -s $B/api/pesanan/101; echo
  curl -s $B/api/pelanggan/1; echo
  curl -s $B/api/produk/1; echo
  sh $A/rest.sh
  ```
- **Hasil diharapkan:** Daftar pesanan tanpa nama pelanggan dan produk; detail berisi `produkId` saja; pelanggan memuat `alamat`, `catatanInternal`, dan field lain yang tidak dipakai layar; lalu `rest     panggilan=15 byte=3501`.
- **Gerbang 2:** Minta mentee menguraikan asal 15 panggilan dan menyebut mana yang harus menunggu panggilan lain.
