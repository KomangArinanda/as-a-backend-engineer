# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/track8/8-01`
(Persiapan dan fungsi bantu di `index.md`).

## Hasil akhir
Satu request yang terlacak dari klien sampai aplikasi, waktu tiap fasenya, dan `GET /api/produk/{id}`
yang mendukung `ETag`. Semua dirangkum di `LAPORAN.md`.

## Aturan yang harus berlaku
- `GET /api/produk/{id}` membalas `Cache-Control: no-cache` dan sebuah `ETag`.
- `If-None-Match` yang cocok dibalas `304` tanpa body.
- Sesudah harga berubah, `ETag` berubah dan `ETag` lama mendapat `200` berisi data baru.
- `ETag` diturunkan dari data produk, bukan dari waktu atau angka acak.
- `/katalog/{id}` tidak pernah menampilkan harga lama.

## Langkah
1. **Lihat keadaan awal.**
  ```
  sh $A/uji.sh | tee sebelum.txt
  ```
2. **Lacak satu request.** Kirim `k -v https://toko.lab/api/produk/1`, temukan `x-request-id`, lalu cari id
   itu di `docker compose logs web app`. Simpan dua baris log itu ke `jejak.txt`.
3. **Ukur fase.** Tanpa jarak simpan `fase https://toko.lab/api/produk/1` ke `fase-dekat.txt`. Lalu
   `jarak 50ms`, simpan ke `fase-jauh.txt`, dan ukur dua URL dalam satu perintah ke `fase-ulang.txt`:
  ```
  k -o /dev/null -o /dev/null -w @/fase.txt https://toko.lab/api/produk/1 https://toko.lab/api/produk/2 | tee fase-ulang.txt
  dekat
  ```
4. **Tambahkan ETag** di `src/main/java/lab/idp/toko/ProdukController.java`, lalu `pasang`.
5. **Buktikan.**
  ```
  sh $A/uji.sh | tee sesudah.txt
  ```
6. **`LAPORAN.md`** (kata sendiri), tiga bagian:
   - `## Fase`: tabel dekat, jauh, dan request kedua; fase mana yang tumbuh dan berapa RTT.
   - `## Jejak`: perjalanan satu request dan apa yang dicatat tiap komponen.
   - `## ETag`: apa yang dihemat `304`, apa yang tetap dibayar, dan dari mana `ETag` diturunkan.

`sesudah.txt` harus sama persis dengan ini:

```text
awal      status=200 etag=ya cache-control=no-cache
cocok     status=304 byte-body=0
ubah      etag=berubah
etag-lama status=200
katalog   harga=baru
```

## Petunjuk khusus modul
- `etag=tidak`: "Di mana response `GET` dibentuk, dan header apa lagi yang bisa ditambahkan?"
- `ubah etag=tetap`: "Bagian mana dari `ETag` Anda yang ikut berubah saat harga berubah?"
- `cocok status=200`: "Apa yang berbeda antara `ETag` di dua response berturut-turut?"
- `id` tidak muncul di log aplikasi: "Apakah request itu benar-benar sampai ke aplikasi?"
