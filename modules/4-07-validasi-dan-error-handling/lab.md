# Tugas mandiri (Lab 4.5 dan 4.6)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/4-07` (dari Persiapan di `index.md`). Fungsi `nyala`, `mati`, `api`, `pm` dan
variabel `A`, `J` harus terdefinisi. Folder `latihan` dari K1 sampai K5 sudah dihapus.

## Hasil akhir
`POST /api/v1/orders` dan endpoint lain menolak input buruk dengan **satu bentuk** error
(Problem Details), status yang tepat, tanpa bocoran, dan tidak ada data buruk tersimpan.
Plus `ERROR.md`.

## Aturan yang harus berlaku
| Input | Aturan | Gagal |
|---|---|---|
| `customerId` | wajib, positif; pelanggan harus ada | `400`; tidak ada: `404` |
| `items` | 1 sampai 50, nama produk tidak berulang | `400` |
| `productName` | tidak kosong, maksimal 100 karakter | `400` |
| `quantity` | wajib, 1 sampai 1000 | `400` |
| `unitPrice` | wajib, positif, maksimal 2 desimal | `400` |
| total order | maksimal satu juta | `422` |
| `orderNo` di `/nomor/{orderNo}` | `ORD-` lalu 5 digit, atau 8 heksadesimal huruf kecil | `400` |
| `status` di `PUT /{id}/status` | `PENDING` atau `PAID`; hanya `PENDING` ke `PAID` | `400`; transisi: `409` |

## Langkah
1. **Lihat keadaan awal.** Skrip `uji.sh` berisi kasus gagal. Di kode awal banyak yang lolos atau
   `500`; catat mana. Ia bisa menulis data buruk, jadi sesudahnya kembalikan seed:
  ```
  nyala && sh $A/uji.sh | tee sebelum.txt; mati
  pm -c "DELETE FROM order_items WHERE order_id > 50" -c "DELETE FROM orders WHERE id > 50" -c "UPDATE orders SET status = CASE WHEN id % 3 = 0 THEN 'PAID' ELSE 'PENDING' END"
  ```
2. **Lab 4.5, validasi.** Anotasi di `dto`, `@Valid` di controller, dan dua constraint buatanmu di
   package `validasi` (format nomor order, produk unik). Transisi status di service, melempar
   `KonflikStatusException`.
3. **Lab 4.6, satu handler.** `web/ApiExceptionHandler` turunan `ResponseEntityExceptionHandler`.
   Kegagalan validasi (body **dan** parameter) menambah `errors`: daftar `{"field","message"}`.
   Petakan `ResourceNotFoundException`, `KonflikStatusException`, `BatasOrderException`,
   parameter `sort` yang tidak dikenal, dan sisanya ke `500` generik ber-`errorId`. Hapus
   `@ResponseStatus` dari exception domain.
4. **Buktikan.**
  ```
  nyala && sh $A/uji.sh | tee sesudah.txt
  api /api/v1/orders -i -H "$J" -d '{"customerId":1,"items":[{"productName":"Kopi Susu","quantity":2,"unitPrice":18000}]}'
  mati
  ```
   `sesudah.txt` harus sama persis dengan tabel di bawah; `POST` sah tetap `201` dengan `Location`.
5. **`ERROR.md`** (kata sendiri): tabel satu baris per kasus `uji.sh` dengan kolom kasus, perintah
   `curl`, status, field di `errors`, dan alasan status; lalu `## Kenapa tidak bocor` dan
   `## Perubahan yang mematahkan klien` (2 sampai 3 butir).

```
body-kosong      400 problem+json  customerId,items
item-kosong      400 problem+json  items
field-buruk      400 problem+json  customerId,items[0].productName,items[0].quantity,items[0].unitPrice
angka-hilang     400 problem+json  items[0].quantity
produk-kembar    400 problem+json  items
json-rusak       400 problem+json
tipe-salah       400 problem+json
di-atas-batas    422 problem+json
pelanggan-hilang 404 problem+json
order-hilang     404 problem+json
id-bukan-angka   400 problem+json
nomor-ngawur     400 problem+json  orderNo
sort-ngawur      400 problem+json
status-ngawur    400 problem+json  status
status-mundur    409 problem+json
metode-salah     405 problem+json
```

## Petunjuk khusus modul
- Field kosong lolos: "Constraint itu menganggap `null` sah atau tidak?"
- Item bersarang tidak divalidasi: "`@Valid` diletakkan di mana untuk elemen list?"
- `orderNo` jadi `500`: "Ada `@Validated` di class? Jalur validasi mana yang dipakai?"
- `errors` kosong untuk `orderNo`: "Exception apa yang dilempar, dan method mana yang di-override?"
- `metode-salah` jadi `500`: "Siapa yang menangani `405` sebelum kamu menulis `catch Exception`?"
- `sort-ngawur` `500`: "Apa nama exception di log untuk `errorId` itu?"
