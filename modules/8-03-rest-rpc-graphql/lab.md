# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/track8/8-03`
(Persiapan dan fungsi bantu di `index.md`). K2 dan K3 harus sudah selesai.

## Hasil akhir
Layar "detail pesanan 101" (status, total, alamat kirim, nama pelanggan, dan tiap item dengan nama
produk, qty, harga) bisa dibaca lewat REST (sudah ada), gRPC, dan GraphQL. Perbandingannya dan
keputusan Anda dirangkum di `LAPORAN.md`.

## Aturan yang harus berlaku
- gRPC: method `AmbilPesanan` pada `PesananService`. Request berisi `int64 id = 1`. Satu panggilan
  mengembalikan semua data layar. Pesanan yang tidak ada dijawab status `NOT_FOUND`.
- GraphQL: query `pesanan(id: ID!): Pesanan` dengan field `alamatKirim`. Pesanan yang tidak ada
  menghasilkan `null` tanpa `errors`.
- Jangan mengubah `Data.java` dan `RestPesanan.java`; `Data.cariPesanan(id)` mengembalikan `Optional`.
- Field dan message kontrak lama tidak diubah nomornya.

## Langkah
1. **Catat dasar REST.** Tulis urutan panggilan REST untuk layar ini sebelum menjalankan apa pun.
2. **Tambahkan method gRPC** di `pesanan.proto` dan `PesananRpc.java`.
3. **Tambahkan query GraphQL** di schema dan `PesananGraphql.java`.
4. **Buktikan.**
  ```
  mulai && sh $A/uji.sh | tee sesudah.txt
  ```
5. **`LAPORAN.md`** (kata sendiri), tiga bagian:
   - `## Angka`: jumlah panggilan dan byte tiap gaya, dan apa yang tidak ikut terhitung.
   - `## Kontrak`: di mana kontrak tiap gaya ditulis dan kapan kesalahan klien diketahui.
   - `## Keputusan`: gaya yang Anda pilih untuk layar ini, alasan, dan biayanya.

`sesudah.txt` harus berbentuk seperti ini (angka `byte` Anda boleh berbeda pada `grpc`):

```text
rest     panggilan=5 byte=...
grpc     status=0 isi=lengkap lebih-kecil=ya byte=...
graphql  isi=lengkap lebih-kecil=ya byte=...
tak-ada  grpc-status=5 graphql={"data":{"pesanan":null}}
```

## Petunjuk khusus modul
- `grpc status=12`: "Apakah server sudah tahu method itu? Apa nama persisnya di `.proto`?"
- `status=2` atau `13` untuk pesanan yang tidak ada: "Apa yang dilakukan kode Anda saat `Optional` kosong, dan bagaimana gRPC menyampaikan error?"
- `FieldUndefined`: "Apakah field itu ada di schema?"
- `isi=kurang(...)`: "Data itu berasal dari objek yang mana, dan siapa yang mengisinya?"
