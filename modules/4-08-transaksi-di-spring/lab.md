# Tugas mandiri (Lab 4.3, 4.4, dan 4.13)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/4-08` (dari Persiapan di `index.md`). Fungsi `nyala`, `mati`, `api`, `pm` dan
variabel `A`, `J` harus terdefinisi. Folder `latihan` dari K1 sampai K6 sudah dihapus.

## Hasil akhir
`CheckoutService` dan `AuditLogService` yang benar: gagal berarti tidak ada data separuh jadi,
tetapi jejak audit tetap ada. Plus `TRANSAKSI.md`.

## Aturan yang harus berlaku
| Kasus `uji.sh` | Yang harus terjadi |
|---|---|
| `sukses` | `201`; order, item, stok, dan poin tersimpan |
| `stok-habis` | `409`; **tidak ada** order, item, atau pengurangan stok |
| `bayar-ditolak` | `422`; **tidak ada** order, item, atau pengurangan stok |
| `poin-gagal` | `201`; order tetap tersimpan, poin tidak |
| `banyak` | `200`; pesanan baik tersimpan, pesanan gagal tidak menyisakan apa pun |
| semua | satu baris audit `CHECKOUT_DICOBA` per percobaan, walau gagal |

URL dan status di `web/LabController` tidak berubah. Kamu boleh mengubah service apa yang ia
panggil, menambah kelas baru, dan mengubah konstruktor `LabController`.

## Langkah
1. **Lihat keadaan awal.** `uji.sh` mengembalikan data lab, lalu menulis. Kolom angkanya adalah
   **perubahan** di database.
  ```
  nyala && sh $A/uji.sh | tee sebelum.txt; mati
  ```
   Tandai di catatanmu baris mana yang melanggar aturan.
2. **Lab 4.13, rollback.** Tambahkan transaksi di `checkout`. Jalankan `uji.sh` lagi. Jelaskan
   tiap baris yang masih salah, termasuk `500` yang baru muncul. Baca `app.log`.
3. **Lab 4.4, audit.** Jejak percobaan harus selamat walau checkout rollback.
4. **Lab 4.13, rollback-only.** Kegagalan poin tidak boleh membatalkan order. Pilih caranya dan
   tulis alasannya.
5. **Lab 4.3, self-invocation.** `checkoutBanyak` harus memberi tiap pesanan transaksinya
   sendiri, tanpa trik memanggil diri sendiri.
6. **Buktikan.**
  ```
  nyala --logging.level.org.springframework.orm.jpa.JpaTransactionManager=DEBUG && sh $A/uji.sh | tee sesudah.txt
  grep -cE 'Suspending current transaction' app.log
  mati
  ```
7. **`TRANSAKSI.md`** (kata sendiri), tiga bagian:
   - `## Hasil`: tabel kasus, sebelum, sesudah, dan penyebabnya.
   - `## Keputusan`: aturan rollback, propagation tiap service, dan kenapa.
   - `## Biaya koneksi`: berapa koneksi yang dipegang satu request `/checkout` pada puncaknya, apa
     risikonya, dan bagaimana menguranginya.

`sesudah.txt` harus sama persis dengan ini:
```
sukses         201 orders=+1 items=+1 stok=-2 audit=+1 poin=+36
stok-habis     409 orders=+0 items=+0 stok=+0 audit=+1 poin=+0
bayar-ditolak  422 orders=+0 items=+0 stok=+0 audit=+1 poin=+0
poin-gagal     201 orders=+1 items=+1 stok=-2 audit=+1 poin=+0
banyak         200 orders=+1 items=+1 stok=-2 audit=+2 poin=+36
```

## Petunjuk khusus modul
- `stok-habis` masih menyimpan order: "Exception apa yang dilempar, checked atau unchecked?"
- `audit=+0` sesudah transaksi ditambahkan: "Catatan itu ikut transaksi siapa?"
- `poin-gagal` jadi `500`: "Siapa yang menandai rollback-only, dan kapan kamu baru diberi tahu?"
- Coba `NESTED` tetapi poin selalu gagal: "Baca pesan di log. Apa yang ditolak?"
- `banyak` masih menyimpan separuh: "Panggilan dari `checkoutBanyak` lewat proxy atau tidak?"
