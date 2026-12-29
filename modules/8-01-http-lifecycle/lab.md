# Tugas mandiri

Anda mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/track8/8-01`
(Persiapan dan fungsi bantu ada di `index.md`).

## Hasil akhir
Anda (1) menemukan jejak satu request di catatan dua program, (2) mengukur lama tiap tahapnya, dan
(3) membuat alamat `GET /api/produk/{id}` mengirim `ETag`. `{id}` berarti nomor produk, misalnya `1`.
Semuanya dirangkum di berkas `LAPORAN.md`.

## Aturan yang harus berlaku
- `GET /api/produk/{id}` membalas `Cache-Control: no-cache` (sudah ada) dan sebuah `ETag`.
- Request dengan `If-None-Match` yang cocok dibalas `304` tanpa body.
- Sesudah harga berubah, `ETag` ikut berubah, dan `ETag` lama mendapat `200` berisi data baru.
- `ETag` dibuat dari data produk, bukan dari jam atau angka acak.
- `/katalog/{id}` (jalur yang memakai shared cache) tidak menampilkan harga lama.

## Langkah
`perintah | tee berkas` menampilkan hasil di layar sekaligus menyimpannya ke berkas.

1. **Lihat keadaan awal.** `uji.sh` adalah pemeriksa otomatis. Wajar bila hasilnya belum sesuai.
  ```
  sh $A/uji.sh | tee sebelum.txt
  ```
2. **Lacak satu request.**
   - Jalankan `k -v https://toko.lab/api/produk/1` dan cari baris `x-request-id`.
   - Jalankan `docker compose logs web app` dan cari nomor itu. `web` adalah Nginx, `app` aplikasi.
   - Simpan kedua baris catatan itu: `docker compose logs web app | grep NOMOR > jejak.txt` (ganti
     `NOMOR` dengan nomor Anda).
3. **Ukur tiap tahap, tanpa jarak buatan.**
  ```
  fase https://toko.lab/api/produk/1 | tee fase-dekat.txt
  ```
4. **Ukur lagi dengan jarak buatan.** Perintah ketiga meminta dua alamat sekaligus, jadi ada dua hasil.
  ```
  jarak 50ms
  fase https://toko.lab/api/produk/1 | tee fase-jauh.txt
  k -o /dev/null -o /dev/null -w @/fase.txt https://toko.lab/api/produk/1 https://toko.lab/api/produk/2 | tee fase-ulang.txt
  dekat
  ```
5. **Tambahkan `ETag`.** Buka `src/main/java/lab/idp/toko/ProdukController.java` dengan editor teks.
   - Method `lihat` adalah bagian yang menjawab `GET`. `p` adalah data satu produk: `p.id()`, `p.nama()`,
     `p.harga()`, dan `p.versi()` (naik satu tiap harga diubah).
   - `ResponseEntity.ok()...body(p)` menyusun jawaban. Tambahkan pemanggilan `eTag(...)` berisi teks pilihan
     Anda (ingat K5: kapan teks itu harus sama, kapan harus berbeda).
   - Simpan, lalu jalankan `pasang`. Perintah ini membangun ulang dan menyalakan aplikasi. Data kembali ke
     nilai awal.
6. **Buktikan.**
  ```
  sh $A/uji.sh | tee sesudah.txt
  ```
7. **Tulis `LAPORAN.md`** dengan kata-kata sendiri, tiga bagian:
   - `## Fase`: tabel hasil dekat, jauh, dan request kedua; tahap mana yang bertambah lama dan berapa RTT.
   - `## Jejak`: urutan perjalanan satu request dan apa yang dicatat tiap program.
   - `## ETag`: apa yang dihemat `304`, apa yang tetap dibayar, dan dari apa `ETag` Anda dibuat.

`sesudah.txt` harus sama persis dengan ini:

```text
awal      status=200 etag=ya cache-control=no-cache
cocok     status=304 byte-body=0
ubah      etag=berubah
etag-lama status=200
katalog   harga=baru
```

## Petunjuk khusus modul (untuk mentor)
- `etag=tidak`: "Di baris mana jawaban `GET` disusun, dan apa yang belum ditempelkan?"
- `ubah etag=tetap`: "Bagian mana dari teks `ETag` Anda yang ikut berubah saat harga berubah?"
- `cocok status=200`: "Bandingkan `ETag` pada dua jawaban berturut-turut. Samakah?"
- Nomor tidak muncul di catatan aplikasi: "Apakah request itu benar-benar sampai ke aplikasi?"
- `pasang` gagal: baca baris error pertama bersama-sama; ajarkan sintaks Java yang kurang.
