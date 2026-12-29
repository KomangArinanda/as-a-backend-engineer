# Tugas mandiri: papan pengumuman yang rapi

Folder kerja: `~/labs/spring/api-design` (Persiapan ada di `index.md`). Kerjakan berurutan. Sesudah mengubah
kode, jalankan `nyala`, lalu `bash $A/uji.sh <nomor tahap>`. Baris `gagal` menyebut harapan dan hasil; mulai
dari baris gagal paling atas.

Sumber kode ada di `src/main/java/lab/idp/papan/`. Cari bagian kosong dengan `grep -rn TODO src`. Controller,
entity, DTO, dan penanganan error sudah jadi.

## Tahap 1: pagination offset (50 menit)
Sekarang `GET /api/pengumuman` mengirim semua baris. Lengkapi `daftar` di `service/PengumumanService.java`.

| Aturan | Perilaku |
|---|---|
| Urutan | terbaru lebih dulu; bila waktunya sama, `id` terbesar lebih dulu |
| `size` | bawaan 10, paling banyak 50 (nilai lebih besar diturunkan) |
| `page` | mulai dari 0; di luar data menghasilkan `data` kosong dengan `200` |
| `page` negatif atau `size` kurang dari 1 | `400` (`PermintaanSalahException`) |

Alat yang dipakai: `PageRequest`, `Sort`, dan `findAll` milik repository (4-06).

**Hasil:** `TAHAP 1 LULUS`.

## Tahap 2: feed dengan cursor (60 menit)
`GET /api/pengumuman/feed?size=7&cursor=...` mengirim potongan berikutnya. Jawabannya `data` dan
`berikutnya`; `berikutnya` bernilai `null` bila sudah habis.

1. Di `repository/PengumumanRepository.java`, lengkapi syarat query `sesudah`. Tulis dulu dengan kalimat
   biasa: baris mana yang berada **sesudah** posisi (waktu, id) bila urutannya terbaru lebih dulu?
2. Di service, lengkapi `feed`. `service/Kursor.java` sudah bisa menulis dan membaca cursor. Petunjuk: ambil
   satu baris lebih banyak daripada yang diminta untuk tahu apakah masih ada lanjutan.

Batas `size` sama dengan tahap 1.

**Hasil:** `TAHAP 2 LULUS`.

## Tahap 3: filter dan sort yang aman (40 menit)
Lengkapi `daftar` lagi.

| Parameter | Nilai yang diterima |
|---|---|
| `kategori` | kosong, `AKADEMIK`, `BEASISWA`, `KEGIATAN` |
| `urut` | `terbaru` (bawaan), `terlama`, `judul` |

Nilai lain dijawab `400`. Tiap urutan harus tetap punya penentu `id`: arahnya menurun untuk `terbaru`,
menaik untuk `terlama` dan `judul`.

**Hasil:** `TAHAP 3 LULUS`.

## Tahap 4: terbitkan dokumentasi (45 menit)

    bash $A/tambah-openapi.sh

1. Isi `web/OpenApiConfig.java`: judul `API Papan Pengumuman`, versi kontrak `1.0.0`, dan satu kalimat
   penjelasan.
2. Beri tiap dari lima method di controller anotasi `@Operation(summary = "...")` dari
   `io.swagger.v3.oas.annotations`.
3. `nyala`, buka `http://127.0.0.1:8640/swagger-ui.html`, lalu simpan dokumennya:

       curl -s http://127.0.0.1:8640/v3/api-docs > openapi.json

**Hasil:** `TAHAP 4 LULUS`. Pemeriksa ini juga mengulang tahap 1 sampai 3.

## Keadaan akhir
`TAHAP 4 LULUS` dan `openapi.json` ada di folder proyek. Tulis di `CATATAN.md` satu perubahan yang aman dan
satu yang merusak client untuk API ini.

## Petunjuk
Minta kepada mentor. Mentor menjawab bertahap, dimulai dari pertanyaan penuntun.
