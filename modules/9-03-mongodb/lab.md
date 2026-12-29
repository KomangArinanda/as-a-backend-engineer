# Tugas mandiri: katalog produk

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja
`~/labs/track9/9-03/` dari "Persiapan lab" di `index.md`. Fungsi `mq`, `nyala`,
`mati`, `api`, dan `waktu` harus terdefinisi.

## Hasil akhir
Empat endpoint katalog berjalan, query utamanya memakai index (dibuktikan dengan
`explain`), dan `HASIL.md` berisi model serta pengukurannya.

## Sedikit tentang Spring Data MongoDB
`@Document("produk")` menandai bahwa satu objek `Produk` sama dengan satu dokumen
di koleksi `produk`. `@Id` menandai field `_id`. `MongoTemplate` adalah objek dari
Spring untuk menjalankan operasi. Contoh mencari, mengurutkan, dan membatasi
(belum menjawab tugas):
```java
// import static org.springframework.data.mongodb.core.query.Criteria.where;
Query q = Query.query(where("merek").is("Nusa").and("stok").gt(0))
    .with(Sort.by("nama")).limit(10);
List<Produk> hasil = mongo.find(q, Produk.class);
```
Operasi lain: `mongo.findById(id, Produk.class)` dan `mongo.insert(objek)`.
Aggregation:
```java
// import static org.springframework.data.mongodb.core.aggregation.Aggregation.*;
var pipeline = newAggregation(
    match(where("stok").gt(0)),
    group("merek").count().as("jumlah"),
    sort(Sort.Direction.DESC, "jumlah"));
var hasil = mongo.aggregate(pipeline, "produk", org.bson.Document.class).getMappedResults();
```

## Langkah
1. **Modelkan dulu.** Toko akan menjual kamera: punya `sensor`, dan beberapa
   **varian** (warna, harga, stok). Simpan dua kamera contoh di
   `db.getSiblingDB("latihan")`. Di `HASIL.md`, bagian `## Model`: apa yang Anda
   embed, apa yang di-reference, dan alasannya, termasuk mengapa `ulasan` berada
   di koleksi sendiri.
2. **Ukur sebelum membuat index** dan catat di `## Sebelum`:
   ```
   mq --eval 'ringkas(db.produk.find({kategori: "laptop", harga: {$lte: 100000}}).sort({harga: 1}).limit(20))'
   mq --eval 'ringkas(db.ulasan.find({produk_id: 7}).sort({waktu: -1}).limit(5))'
   ```
3. **Index.** Tulis `js/index.js` yang membuat index untuk kedua query itu di
   database `toko` (awali dengan `const toko = db.getSiblingDB('toko');`), lalu:
   ```
   mq --file /js/index.js
   ```
   Ulangi langkah 2 dan catat di `## Sesudah`. Sasarannya: tidak ada `COLLSCAN`
   maupun `SORT`, dan dokumen diperiksa sama dengan yang dikembalikan.
4. **Isi `KatalogService`** (`src/main/java/lab/idp/katalog/`). Jangan mengubah
   controller.
   - `detail(id)`: produk beserta 5 ulasan terbaru. Produk tidak ada: `404`
     (lempar `ResponseStatusException`).
   - `cari(kategori, maksHarga)`: harga paling banyak `maksHarga`, termurah dulu,
     paling banyak 20.
   - `tambahUlasan(id, baru)`: dokumen baru di `ulasan`. Produk tidak ada: `404`.
     `rating` di luar 1 sampai 5: `400`.
   - `ringkasan()`: hanya produk `aktif`; per kategori jumlah dan harga rata-rata
     yang dibulatkan, urut nama kategori, memakai aggregation di database.
5. **Buktikan.**
   ```
   nyala
   api /api/produk/7
   api '/api/produk?kategori=laptop&maksHarga=100000'
   api /api/produk/7/ulasan -X POST -H 'Content-Type: application/json' -d '{"rating":5,"isi":"Bagus"}'
   api /api/produk/999999/ulasan -X POST -H 'Content-Type: application/json' -d '{"rating":5,"isi":"x"}'
   api /api/laporan/kategori
   ```
   Status berurutan: `200`, `200`, `201`, `404`, `200`. Ringkasan memuat
   `{"kategori":"dapur","jumlah":10000,"hargaRata":505049}`.
6. **`HASIL.md`** memuat `## Model`, `## Sebelum`, `## Sesudah`, dan `## Batas`
   (3 sampai 5 kalimat: apa yang tidak dibuktikan lab satu server ini, dan biaya
   index).

## Petunjuk khusus modul
- Error `TUGAS: ...` di `app.log`: method itu belum diisi.
- Hasil kosong padahal data ada: "Cocokkah nama field di query dengan yang ada di
  dokumen? Lihat `mq --eval 'db.ulasan.findOne()'`."
- Masih ada `SORT`: "Field apa yang disaring sama persis, dan field apa yang
  diurutkan? Bagaimana urutannya di index Anda?"
- `id` ulasan gagal dibuat: jangan isi `id`; serahkan pada database (`null`).
