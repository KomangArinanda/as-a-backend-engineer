# Tugas mandiri

Mentee mengerjakan sendiri, mentor memberi petunjuk bertahap. Folder kerja `~/labs/track10/10-01/` dari
"Persiapan lab" di `index.md`. Fungsi `nyala`, `mati`, `pm` dan variabel `T` harus terdefinisi.

## Gambaran tugas
Aplikasi `toko` adalah **monolit**: satu program berisi modul pesanan dan modul katalog, memakai satu database.
Anda memindahkan urusan katalog ke service `katalog` dengan database sendiri. Kode service `katalog` sudah
lengkap. Anda mengisi dua baris di `KatalogHttp.java`, mengubah tiga baris pengaturan, memindahkan data, lalu
menulis satu catatan keputusan.

## Bekal sebelum mengisi
- **RestClient** adalah alat di Spring untuk mengirim request HTTP. Variabel `http` di berkas itu sudah siap
  dan sudah mengarah ke service katalog.
- Potongan yang tersedia (`.body(...)` mengubah jawaban JSON menjadi objek Java):

| Keperluan | Potongan |
|---|---|
| Mengambil data | `http.get().uri("/alamat/{id}", id).retrieve().body(Tipe.class)` |
| Mengirim perintah | `http.post().uri("/alamat/{id}/aksi?jumlah={j}", id, jumlah).retrieve().toBodilessEntity()` |
| Menyerahkan ke penerjemah kegagalan | `return panggil(() -> ...);` atau `panggil(() -> ...);` |

## Langkah
1. **Lihat keadaan awal.** `nyala`, lalu:
   ```
   curl -s localhost:59010/api/produk/1; echo
   curl -s -X POST 'localhost:59010/api/pesanan?produk=1&jumlah=2'; echo
   curl -s -X POST 'localhost:59010/api/pesanan?produk=1&jumlah=2&gagal=true' -o /dev/null -w '%{http_code}\n'
   pm -U toko -d tokodb -Atc 'SELECT stok FROM produk WHERE id = 1'
   ```
   Tebak dulu angka stok terakhir. Hasil: produk "Buku tulis", `{"pesanan":1,"total":10000}` (urutan isian JSON
   bisa berbeda), `500`, lalu `98`. Simpan angka ini untuk dibandingkan.
2. **Isi `$T/katalog/KatalogHttp.java`**: `TODO 1` (mengambil produk) dan `TODO 2` (mengurangi stok). Ganti
   seluruh isi `return panggil(...)` atau `panggil(...)`, termasuk baris `throw`.
3. **Ubah `toko/src/main/resources/application.properties`**: `katalog.mode=http`,
   `katalog.connect-timeout=500ms`, `katalog.read-timeout=2s`. *Timeout* adalah batas waktu menunggu.
4. **Pindahkan data.** Hentikan dulu aplikasi agar tidak ada tulisan baru, salin tabel `produk` ke
   `katalogdb`, lalu lepaskan hubungan lama:
   ```
   mati
   docker compose exec -T db pg_dump -U idp -d tokodb -t produk --no-owner --no-privileges | pm -U katalog -d katalogdb -q >/dev/null
   pm -U toko -d tokodb -c 'ALTER TABLE pesanan DROP CONSTRAINT pesanan_produk_id_fkey'
   pm -U toko -d tokodb -c 'ALTER TABLE produk RENAME TO produk_lama'
   ```
   `pg_dump` menulis ulang isi tabel sebagai perintah SQL. Tanda `|` mengalirkannya ke database baru. *Foreign
   key* adalah aturan "nilai ini harus ada di tabel lain"; aturan itu tidak bisa menyeberang ke database lain.
   Tabel lama tidak dihapus, hanya diganti nama, supaya masih ada jalan pulang.
5. **Buktikan pemisahan.** `nyala`, lalu:
   ```
   curl -s localhost:59010/api/produk/1; echo
   curl -s -X POST 'localhost:59010/api/pesanan?produk=1&jumlah=2'; echo
   curl -s localhost:59010/api/laporan; echo
   pm -U katalog -d katalogdb -Atc 'SELECT stok FROM produk WHERE id = 1'
   curl -s -X POST 'localhost:59010/api/pesanan?produk=1&jumlah=2&gagal=true' -o /dev/null -w '%{http_code}\n'
   pm -U katalog -d katalogdb -Atc 'SELECT stok FROM produk WHERE id = 1'
   pm -U toko -d tokodb -Atc 'SELECT count(*) FROM pesanan'
   ```
   Tebak dulu dua angka stok. Hasil: produk dengan `estimasiKirim` `2 hari`, pesanan baru, laporan berisi "Buku
   tulis" terjual 4, stok `96`, `500`, stok `94`, lalu jumlah pesanan `2`.
6. **Tulis `HASIL.md`** dengan judul `## Sebelum`, `## Sesudah`, dan `## Harga pemisahan`. Isi dua judul
   pertama dengan keluaran Anda. Di judul ketiga, tulis 3 sampai 5 kalimat: apa yang terjadi pada stok saat
   langkah `gagal=true` sebelum dan sesudah pemisahan, dan mengapa.
7. **Tulis `adr/0001-pisahkan-katalog.md`** dari `adr-templat.md` (`mkdir -p adr && cp adr-templat.md
   adr/0001-pisahkan-katalog.md`). Semua tanda `<...>` harus diganti.
8. `mati`.

## Petunjuk khusus modul
- `TODO 1 belum diisi` di `toko.log`: "Baris `throw` itu masih ada. Apa yang seharusnya menggantikannya?"
- Jawaban `503` pada produk: "Apakah service katalog menyala? Apa kata `katalog.log`?"
- `katalog.log` menyebut `relation "produk" does not exist`: "Database mana yang dibaca katalog, dan sudahkah
  tabelnya sampai di sana?"
- Stok di `katalogdb` tidak berubah: "Apakah `katalog.mode` sudah `http`, dan aplikasi sudah dibangun ulang?"
