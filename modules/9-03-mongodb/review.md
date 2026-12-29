# Review hasil

Dijalankan di `~/labs/track9/9-03` dengan MongoDB dan aplikasi jalan (`nyala`).
Semua perintah hanya membaca.
`S=src/main/java/lab/idp/katalog/KatalogService.java`.
`Q='db.produk.find({kategori: "laptop", harga: {$lte: 100000}}).sort({harga: 1}).limit(20)'`.

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls HASIL.md js/index.js $S` | Ketiganya tercetak |
| Daftar pakai index | `mq --eval "ringkas($Q)"` | tanpa `COLLSCAN` dan `SORT`; `dikembalikan=20`, `dokumen=20` |
| Ulasan pakai index | `mq --eval 'ringkas(db.ulasan.find({produk_id: 7}).sort({waktu: -1}).limit(5))'` | tanpa `COLLSCAN` dan `SORT`; `dokumen=5` |
| Tidak ada TUGAS tersisa | `grep -c 'UnsupportedOperationException' $S` | `0` |
| Aggregation di database | `grep -c 'newAggregation' $S` | `1` atau lebih |
| Detail | `api /api/produk/7` | `"ulasanTerbaru"` berisi 5, `status 200` |
| Produk tidak ada | `api /api/produk/999999` | `status 404` |
| Daftar urut | `api '/api/produk?kategori=laptop&maksHarga=100000'` | 20 laptop, `harga` naik, `status 200` |
| Ringkasan | `api /api/laporan/kategori` | 5 kategori, dapur `"jumlah":10000` |
| Catatan | `grep -cE '^## (Model\|Sebelum\|Sesudah\|Batas)' HASIL.md` | `4` |

## Catatan untuk mentor
- `201`, `400`, dan `404` pada penambahan ulasan mengubah data, jadi ada di
  `lab.md` langkah 5. Minta mentee memperlihatkan keluarannya.
- Index yang sah tidak harus persis sama. Nilai dari hasil `ringkas`.
- Bagian `## Model` yang baik menyebut: varian sedikit dan dibaca bersama kamera
  (embed, dengan catatan stok per varian diubah dengan query atomik); ulasan terus
  bertambah (koleksi sendiri).
- Waktu berbeda antar mesin; yang dinilai tahap dan jumlah dokumen diperiksa.
