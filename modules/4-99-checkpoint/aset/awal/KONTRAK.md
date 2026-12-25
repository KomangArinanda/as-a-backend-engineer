# order-service: kontrak (dokumen tim)

## API
| Endpoint | Sukses | Gagal |
|---|---|---|
| `GET /api/orders?page=&size=` (`size` 1 sampai 100, bawaan 20) | `200` `{content:[{id,orderNo,customerName,jumlahItem,total}],page,size,totalElements}` | `400` |
| `GET /api/orders/{id}` | `200` `{id,orderNo,customerName,status,total,catatan,items:[{produk,jumlah,harga}]}` | `404` |
| `GET /api/pelanggan/{id}/ringkasan` | `200` `{pelangganId,nama,jumlahOrder,totalBelanja}` | `404` |
| `POST /api/orders` `{customerId,catatan?,items:[{produk,jumlah}]}` | `201` `{id}` | `400` input salah atau produk tak dikenal, `404` pelanggan tak ada, `409` stok tidak cukup |

- `items` minimal satu, `jumlah` minimal 1, `catatan` maksimal 255 karakter.
- Error: `application/problem+json`, tanpa nama class, SQL, nama constraint, atau stack trace.
- Data internal pelanggan tidak pernah keluar lewat API.

## Konfigurasi
| Kunci | Arti |
|---|---|
| `toko.ongkir` | ongkos kirim dalam rupiah, ditambahkan ke total; wajib, lebih dari nol, beda per lingkungan, tanpa nilai bawaan |

## Aturan data
- Order gagal tidak menyisakan order, item, atau pengurangan stok.
- Tiap percobaan order yang formatnya sah meninggalkan satu baris `audit_log`
  (`aksi = 'ORDER_DICOBA'`), juga ketika order gagal.

## Standar layanan
- 20 order bersamaan dengan stok cukup semuanya berhasil, dengan ukuran pool bawaan.
- Jumlah statement SQL satu halaman daftar tidak tumbuh bersama `size`.
- Koneksi database tidak ditahan selama respons ditulis. Startup tanpa peringatan soal itu.
- Skema hanya berubah lewat migrasi Flyway. `ddl-auto` tetap `validate`.
