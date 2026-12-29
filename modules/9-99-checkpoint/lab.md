# Tugas mandiri: tangani insiden toko

Gerbang 4. Anda mengerjakan sendiri. Folder kerja: `~/labs/track9/9-99` (Persiapan ada di `index.md`).
**Jangan membuka folder `aset/`** di repo mentoring: di sana ada jawaban.

## Laporan yang masuk
- "Harga sudah saya ganti, tetapi pembeli masih melihat harga lama."
- "Saya baru saja memesan, tetapi daftar pesanan saya kosong."
- "Ada satu orang yang mendapat voucher puluhan kali."
- "Rekap satu tanggal tercatat dua kali, sehingga angka keuangan dobel."
- "Saat layanan pembayaran lambat, seluruh toko ikut lambat."
- "Sesaat sesudah jam ramai dimulai, database sibuk sekali menghitung hal yang sama."

Seorang rekan mengusulkan: "Pindahkan data ke MongoDB, pakai Elasticsearch, lalu lakukan sharding."

Janji layanan ada di `KONTRAK.md` di folder proyek. Baca sampai selesai lebih dulu. Ada janji yang melindungi
hal yang tidak boleh rusak ketika Anda memperbaiki yang lain.

## Peralatan lab

| Bagian | Keterangan |
|---|---|
| instance A dan B | `$S1` dan `$S2`, log di `a.log` dan `b.log`. Kode di `src/`; sesudah mengubahnya, jalankan `nyala` |
| `primary` | PostgreSQL utama; `pm` membuka `psql` |
| `replica` | PostgreSQL yang mengikuti primary; `pr` membuka `psql` |
| `redis` | server Redis; `rc` memberi perintah |

Alamat yang tersedia (header `X-User` berisi nama pembeli):

| Method dan alamat | Guna |
|---|---|
| `GET /api/produk/{id}` | halaman produk (produk 1 sampai 20) |
| `GET /api/produk/{id}/stok` | sisa stok |
| `POST /api/pesanan?produk={id}` | membuat pesanan |
| `GET /api/pesanan` | pesanan milik pembeli |
| `POST /api/voucher` | mengambil voucher |
| `GET /api/laporan` | total penjualan |
| `POST /admin/harga/{id}?harga={rupiah}` | admin mengubah harga |
| `POST /admin/rekap?tanggal={tahun-bulan-hari}` | membuat rekap harian |
| `POST /admin/bayar?ms={milidetik}` | alat latihan: lama layanan pembayaran, per instance. Biasanya 200 |

Contoh cara memanggil:

    curl -s -X POST -H 'X-User: sari' "$S1/api/pesanan?produk=3"
    curl -s -H 'X-User: sari' $S2/api/pesanan
    pm -c "SELECT * FROM rekap ORDER BY id DESC LIMIT 5"

## Bagian 1: amati, tulis `TINJAUAN.md`
Tulis **sebelum** mengubah apa pun. Satu bagian `### T1 <judul>` (lalu `T2`, dan seterusnya) untuk tiap temuan,
berisi baris berlabel `Masalah:`, `Dampak:`, `Bukti:`, `Perbaikan:`, dan `Prioritas:` (P0, P1, atau P2).
`Bukti:` adalah perintah beserta keluarannya, yang bisa diulang orang lain. Tutup dengan
`## Urutan perbaikan` dan alasannya.

Pemeriksa otomatis mencetak satu baris per janji. Ia memberi tahu **janji mana** yang belum dipenuhi, bukan
sebabnya. Ia menambah data latihan di database. Jalankan saat kedua instance hidup.

    bash $A/uji.sh | tee sebelum.txt

## Bagian 2: perbaiki yang paling berdampak
- Kerjakan menurut urutan Anda, satu perubahan setiap kali, lalu ulangi buktinya.
- Tidak semua janji wajib dipenuhi. Janji yang Anda biarkan gagal harus tercatat di ADR dengan alasan,
  pemilik, dan cara mengetahui bila akibatnya terjadi.
- **Bukan perbaikan:** menghapus fitur atau alamat, mengurangi jumlah instance, mematikan cache, mengubah
  `KONTRAK.md`, `Pembayaran.java`, `compose.yaml`, atau `replica.sh`.
- Boleh mengubah susunan tabel. Baris rekap buatan pemeriksa adalah data latihan dan boleh Anda rapikan.
- Simpan bukti akhir: `bash $A/uji.sh | tee sesudah.txt`, dan catat di `TINJAUAN.md` bukti **sesudah** perbaikan.

## Bagian 3: `ADR.md`
Judul `# ADR: <keputusan>`, lalu `## Konteks`, `## Keputusan`, `## Alternatif`, `## Konsekuensi`, dan
`## Risiko yang diterima`. Keputusannya menjawab: apakah toko ini boleh tetap dibuka, dengan syarat apa.
Sebutkan janji yang belum dipenuhi. Di `## Alternatif`, jawab usulan rekan Anda dengan alasan dari bukti.

## Keadaan akhir
Kedua instance hidup, `nyala` berhasil, dan lama pembayaran kembali normal.

## Petunjuk
Mintalah kepada mentor. Mentor menjawab bertahap; jangan membuka `petunjuk-mentor.md`.
