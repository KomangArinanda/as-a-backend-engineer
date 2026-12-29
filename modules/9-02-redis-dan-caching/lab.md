# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja
`~/labs/track9/9-02/` dari "Persiapan lab" di `index.md`. Fungsi `nyala`, `mati`,
`api`, `pm`, `rc` harus terdefinisi. Jalankan `rc FLUSHDB` sebelum mulai.

## Hasil akhir
`GET /api/produk/{id}` memakai cache-aside di Redis, `PUT` harga membuang salinan
yang basi, aplikasi tetap melayani bila Redis mati, dan `HASIL.md` berisi
pengukuran sebelum dan sesudah.

## Langkah
1. **Ukur dulu, sebelum mengubah kode.**
   ```
   nyala
   python3 ukur.py
   python3 ukur.py
   grep -c 'FROM produk p LEFT JOIN' app.log
   mati
   ```
   Catat baris kedua `ukur.py` dan jumlah query ke `HASIL.md`.
2. **Tulis cache-aside** di `ProdukService`, memakai `StringRedisTemplate` dan
   `tools.jackson.databind.ObjectMapper` (keduanya bisa diinjeksi).
   - Key: `produk:v1:<id>`. Value: JSON `Produk`.
   - TTL: properti `toko.cache.ttl` (tipe `java.time.Duration`).
   - Miss: baca database, simpan, kembalikan. Id yang tidak ada tetap `404`
     dan tidak disimpan.
   - Jitter dan lock **belum** diminta; keduanya muncul di Break-it.
3. **Invalidasi.** Setelah `UPDATE` harga berhasil, buang key produk itu.
4. **Tahan Redis mati.** Error saat membaca, menulis, atau membuang cache
   ditangkap (`DataAccessException`), dicatat sebagai `WARN`, dan request tetap
   dilayani dari database.
5. **Ukur sesudah**, dengan perintah yang sama seperti langkah 1 (mulai dari
   `rc FLUSHDB`, lalu `nyala`).
6. **Buktikan perilaku.**
   ```
   rc TTL produk:v1:7
   api /api/produk/7 -o /dev/null
   api /api/produk/7/harga -X PUT -H 'Content-Type: application/json' -d '{"harga":12345}'
   rc EXISTS produk:v1:7
   api /api/produk/7
   docker compose pause redis
   api /api/produk/7
   docker compose unpause redis
   api /api/produk/7/harga -X PUT -H 'Content-Type: application/json' -d '{"harga":10700}'
   ```
   `PUT` menjawab `204`, `EXISTS` `0`, `GET` berikutnya menampilkan `12345.00`,
   dan `GET` saat Redis dijeda tetap `200`.
7. **`HASIL.md`** berisi `## Sebelum`, `## Sesudah` (request per detik, p50, p95,
   jumlah query), `## Batas` (3 sampai 5 kalimat: apa yang tidak dibuktikan
   pengukuran ini, berapa lama data boleh basi, dan mengapa index pada
   `penjualan` tetap patut dipertimbangkan).

## Petunjuk khusus modul
- `TTL` menjawab `-2`: "Apakah key yang Anda tulis sama persis dengan yang Anda
  periksa? Lihat `rc --scan`."
- Hit tetapi error saat membaca: "Apa yang sebenarnya tersimpan? `rc GET` key-nya."
- Saat Redis dijeda request lama: "Berapa timeout client, dan berapa kali Redis
  dipanggil dalam satu request?"
- Angka sesudah tidak membaik: "Berapa query yang masih tercatat di `app.log`?"
