# Tugas mandiri: aplikasi peminjaman buku

Folder kerja: `~/labs/spring/proyek-mini` (Persiapan ada di `index.md`). Kerjakan berurutan. Sesudah
mengubah kode, jalankan `nyala`, lalu `bash $A/uji.sh <nomor tahap>`. Pemeriksa membuat data uji sendiri,
jadi boleh diulang. Baris `gagal` menyebut harapan dan hasil; mulai dari baris gagal paling atas.

Sumber kode ada di `src/main/java/lab/idp/pinjam/`. Cari bagian kosong dengan `grep -rn TODO src`.

## Tahap 1: tabel peminjaman (90 menit)
Tabel `buku` sudah ada (`src/main/resources/db/migration/V1__buku.sql`), tabel `peminjaman` belum.

1. Buat `RANCANGAN.md`. Tulis kebutuhan perpustakaan dalam kalimat Anda, lalu daftar tabel dan kolomnya.
2. Baca `entity/Peminjaman.java`. Tulis migrasi `V2__peminjaman.sql` yang cocok dengan entity itu.

Aturannya: tiap peminjaman menunjuk satu buku yang benar-benar ada; nama peminjam paling panjang 100
karakter; hanya waktu pengembalian yang boleh kosong (artinya buku belum kembali); waktu disimpan beserta
zona waktunya.

3. Di `application.properties`, ganti `ddl-auto=none` menjadi `validate`.

**Hasil:** `TAHAP 1 LULUS`, dan `pm -c '\d peminjaman'` menampilkan tabel Anda.

## Tahap 2: endpoint ubah dan hapus buku (75 menit)
Tulis dulu di `RANCANGAN.md` tabel semua endpoint: metode, path, isi request, status sukses, status gagal.
Lalu lengkapi dua `TODO` di `controller/BukuController.java`. Method di `BukuService` sudah tersedia.

| Perilaku | Status sukses | Buku tidak ada |
|---|---|---|
| mengubah judul, penulis, dan stok satu buku | `200` beserta buku hasil ubahan | `404` |
| menghapus satu buku | `204` tanpa isi | `404` |

**Hasil:** `TAHAP 2 LULUS`.

## Tahap 3: aturan peminjaman (120 menit)
Lengkapi `pinjam` dan `kembalikan` di `service/PeminjamanService.java`, serta `TODO` di `BukuService.hapus`.
Untuk mengambil buku yang stoknya akan diubah, pakai `bukuRepository.kunciById` (penjelasan di K3).
Exception `TidakDitemukanException` dan `KonflikException` sudah dipetakan ke `404` dan `409`.

| Aturan | Bila dilanggar |
|---|---|
| Buku yang dipinjam harus ada | `404` |
| Buku hanya bisa dipinjam bila stoknya masih ada; meminjam mengurangi stok satu | `409` |
| Peminjaman yang dikembalikan harus ada | `404` |
| Satu peminjaman hanya bisa dikembalikan sekali; mengembalikan menambah stok satu | `409` |
| Buku yang punya riwayat peminjaman tidak boleh dihapus | `409` |

**Hasil:** `TAHAP 3 LULUS`.

## Tahap 4: validasi input (60 menit)
Lengkapi aturan di `dto/BukuRequest.java` dan `dto/PinjamRequest.java`, lalu pastikan aturan itu benar-benar
diperiksa saat request masuk. Bentuk error `400` sudah disediakan di `web/ApiExceptionHandler.java`.

| Field | Aturan |
|---|---|
| `judul` | wajib, tidak boleh hanya spasi, paling panjang 150 |
| `penulis` | wajib, tidak boleh hanya spasi, paling panjang 100 |
| `stok` | wajib, nol atau lebih |
| `bukuId` | wajib |
| `peminjam` | wajib, tidak boleh hanya spasi, paling panjang 100 |

**Hasil:** `TAHAP 4 LULUS`.

## Tahap 5: kebutuhan baru, tahun terbit (90 menit)
Pengurus meminta: "Catat juga tahun terbit buku." Field JSON bernama `tahunTerbit`. Boleh kosong, karena
buku yang sudah tercatat tidak punya data itu. Bila diisi, paling kecil 1450. Kolom database bernama
`tahun_terbit`.

Ubah skema dengan migrasi **baru** berversi 3, lalu teruskan field itu ke semua tempat yang memerlukannya.
Sebelum mengetik, tulis di `RANCANGAN.md` daftar berkas yang menurut Anda harus berubah.

**Hasil:** `TAHAP 5 LULUS`.

## Tahap 6: selesaikan dan dokumentasikan (90 menit)
Tulis `README.md` di folder proyek untuk orang yang belum pernah melihat proyek ini. Wajib ada empat judul:
`## Menjalankan` (dari nol, termasuk berkas apa yang harus dibuat sendiri), `## Endpoint` (metode, path,
status), `## Aturan` (aturan bisnis), dan `## Keterbatasan` (yang belum ditangani, dengan jujur). Jangan
menulis password asli; pakai contoh seperti `<password>`.

Lalu baca ulang sebagai orang asing: ikuti langkah `Menjalankan` Anda sendiri persis seperti tertulis.

**Hasil:** `TAHAP 6 LULUS`. Pemeriksa ini juga mengulang tahap 1 sampai 5.

## Keadaan akhir
`TAHAP 6 LULUS`, `RANCANGAN.md` dan `README.md` lengkap.

## Petunjuk
Minta kepada mentor. Mentor menjawab bertahap, dimulai dari pertanyaan penuntun.
