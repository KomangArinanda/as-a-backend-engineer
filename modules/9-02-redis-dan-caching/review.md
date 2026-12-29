# Review hasil

Dijalankan di `~/labs/track9/9-02` dengan database, Redis, dan aplikasi jalan
(`nyala`). Perintah tidak mengubah database atau kode; `GET` hanya mengisi cache.
`S=src/main/java/lab/idp/toko/ProdukService.java`.

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls HASIL.md $S` | Keduanya tercetak |
| Produk dilayani | `api /api/produk/7` | `"terjual":1000`, `status 200` |
| Key sesuai | `rc EXISTS produk:v1:7` | `1` |
| Tersimpan string | `rc TYPE produk:v1:7` | `string` |
| Isi JSON produk | `rc GET produk:v1:7` | memuat `"id":7` dan `"terjual":1000` |
| Ber-TTL | `rc TTL produk:v1:7` | lebih dari `0`, paling banyak 600 bila TTL bawaan (tanpa jitter) |
| Hit tanpa query | `n=$(grep -c 'FROM produk p LEFT JOIN' app.log); api /api/produk/7 >/dev/null; echo $(( $(grep -c 'FROM produk p LEFT JOIN' app.log) - n ))` | `0` |
| 404 tidak disimpan | `api /api/produk/999; rc EXISTS produk:v1:999` | `status 404`, lalu `0` |
| Ada invalidasi | `grep -c 'delete(' $S` | `1` atau lebih |
| Error cache ditangkap | `grep -c 'DataAccessException' $S` | `1` atau lebih |
| TTL dari properti | `grep -c 'toko.cache.ttl' $S` | `1` atau lebih |
| Tanpa `keys(` | `grep -c 'keys(' $S` | `0` |
| Angka dicatat | `grep -cE '^## (Sebelum\|Sesudah\|Batas)' HASIL.md` | `3` |

## Catatan untuk mentor
- Uji Redis mati dan `PUT` mengubah keadaan, jadi ada di `lab.md` langkah 6.
  Minta mentee memperlihatkan keluarannya.
- Angka waktu berbeda antar mesin. Nilai arahnya: query database turun dari satu
  per request menjadi kira-kira satu per produk, dan latency turun. Run pertama
  sesudah aplikasi baru menyala selalu lebih lambat.
- Periksa urutan: database ditulis dulu, baru key dibuang. Bila penulisan memakai
  `@Transactional`, pembuangan harus sesudah commit.
- Jawaban `## Batas` yang baik menyebut data basi, jalur tulis lain, dan bahwa
  satu mesin lab tidak mewakili produksi.
