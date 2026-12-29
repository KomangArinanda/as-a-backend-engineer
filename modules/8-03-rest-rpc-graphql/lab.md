# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/track8/8-03`
(Persiapan dan fungsi bantu di `index.md`). K2 dan K3 harus sudah selesai.

## Cerita
Toko sudah bisa menampilkan daftar pesanan. Sekarang pelanggan ingin mengetuk satu pesanan dan melihat
rinciannya. Anda membuat layar itu bisa dibaca lewat ketiga gaya, lalu memilih satu.

## Bekal Java (mentor menjelaskan satu per satu sebelum mentee mulai)
Contoh memakai perpustakaan supaya mentee memindahkan sendiri ke toko.
1. `b.judul()` membaca isian `judul` dari objek `b`.
2. `Optional` adalah kotak berisi satu benda atau kosong. `ada.orElse(null)` berarti "isinya, atau `null`".
   ```java
   var ada = data.cariBuku(id);
   if (ada.isEmpty()) { /* tidak ketemu */ }
   var buku = ada.get();   // hanya bila tidak kosong
   ```
3. Menjawab gagal di gRPC, lalu berhenti dengan `return`:
   ```java
   out.onError(io.grpc.Status.NOT_FOUND.withDescription("buku tidak ada").asRuntimeException());
   return;
   ```
4. Field `repeated` diisi satu per satu dengan `add<NamaField>(...)`.
5. Kelas hasil generate berada di `lab.idp.pesanan.rpc`; tiap `message` baru perlu baris `import`.

| Perintah di `Data.java` | Hasil | Isian yang berguna |
|---|---|---|
| `data.cariPesanan(id)` | `Optional` pesanan | `id()`, `status()`, `total()`, `alamatKirim()`, `pelangganId()` |
| `data.pelanggan(id)` | pelanggan | `nama()` |
| `data.item(pesananId)` | daftar item | `produkId()`, `qty()` (jumlah), `harga()` |
| `data.produk(id)` | produk | `nama()` |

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
Kerjakan satu langkah, coba, baru lanjut. `mulai` gagal? Jalankan `./mvnw -q -DskipTests compile` dan
baca baris `ERROR` pertama.

1. **Catat dasar REST.** Lihat `curl -s $B/api/pesanan/101`. Tulis alamat lain yang masih harus diminta
   supaya layar lengkap.
2. **Kontrak gRPC.** Di `pesanan.proto`: satu baris `rpc` di `service`, satu message request, satu message
   jawaban, dan satu message untuk tiap item. Jalankan `mulai`; harus `app siap`.
3. **Isi fungsi** `ambilPesanan` di `PesananRpc.java`, meniru bentuk `daftarPesanan` (diawali
   `@Override`). Kerjakan kasus pesanan ada, baru kasus tidak ada.
4. **Schema GraphQL.** Tambah `pesanan(...)` di `type Query` dan field baru di `type Pesanan`.
5. **Resolver.** Tambah satu fungsi `@QueryMapping` di `PesananGraphql.java`. Coba dengan `gql`.
6. **Buktikan.** `tee` menampilkan hasil sekaligus menyimpannya ke berkas.
  ```
  mulai && sh $A/uji.sh | tee sesudah.txt
  ```
7. **`LAPORAN.md`** (kata sendiri), tiga bagian:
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
