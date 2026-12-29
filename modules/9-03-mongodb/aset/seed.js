// Data lab 9-03: 100.000 produk dan 20.000 ulasan. Deterministik (tanpa angka acak).
const toko = db.getSiblingDB('toko');
toko.dropDatabase();
const kategori = ['laptop', 'baju', 'buku', 'sepatu', 'dapur'];
const merek = ['Nusa', 'Sagara', 'Tirta', 'Arunika', 'Bentala', 'Cakra', 'Dirga', 'Eka'];
function atribut(k, i) {
  if (k === 'laptop') return { ram_gb: [8, 16, 32][i % 3], layar_inci: [13, 14, 16][i % 3] };
  if (k === 'baju') return { ukuran: ['S', 'M', 'L', 'XL'][i % 4], warna: ['hitam', 'putih', 'biru'][i % 3] };
  if (k === 'buku') return { penulis: 'Penulis ' + (i % 500), halaman: 100 + (i % 400) };
  if (k === 'sepatu') return { nomor: 36 + (i % 9), bahan: ['kulit', 'kanvas'][i % 2] };
  return { bahan: ['baja', 'kayu', 'kaca'][i % 3], kapasitas_liter: 1 + (i % 5) };
}
let batch = [];
for (let i = 1; i <= 100000; i++) {
  const k = kategori[(i - 1) % 5];
  batch.push({ _id: i, nama: k + ' ' + merek[i % 8] + ' ' + i, kategori: k, merek: merek[i % 8],
    harga: 10000 + ((i * 7919) % 990) * 1000, stok: i % 50, aktif: i % 10 !== 0, atribut: atribut(k, i) });
  if (batch.length === 5000) { toko.produk.insertMany(batch); batch = []; }
}
const awal = Date.UTC(2026, 0, 1);
batch = [];
for (let i = 1; i <= 20000; i++) {
  batch.push({ _id: i, produk_id: 1 + ((i - 1) % 1000), rating: 1 + (i % 5), isi: 'Ulasan nomor ' + i,
    waktu: new Date(awal + i * 60000) });
  if (batch.length === 5000) { toko.ulasan.insertMany(batch); batch = []; }
}
print('produk=' + toko.produk.countDocuments() + ' ulasan=' + toko.ulasan.countDocuments());
