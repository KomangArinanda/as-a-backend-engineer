# Tugas mandiri (Lab 4.7 dan 4.15)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/6-01` (dari Persiapan di `index.md`). Fungsi `nyala`, `mati`, `api` dan variabel `A`
harus terdefinisi. Folder `latihan` sudah dihapus.

## Hasil akhir
`POST /api/v1/files` menerima PNG, JPEG, dan PDF sampai 2 MB, dan `GET /api/v1/files/{id}`
mengirimnya balik dengan aman. MIME palsu, ukuran berlebih, dan nama berbahaya ditolak dengan
Problem Details (4-07). Plus `ANCAMAN.md`.

## Aturan yang harus berlaku
| Hal | Aturan |
|---|---|
| Permintaan | `multipart/form-data`, bagian bernama `file`; selain itu `415` atau `400` |
| Ukuran | berkas maksimal 2 MB (seluruh request 3 MB): `413`; berkas kosong: `400` |
| Tipe | ditentukan dari isi saja; di luar `image/png`, `image/jpeg`, `application/pdf`: `415` |
| Nama asli | kosong, lebih dari 100 karakter, atau berisi `/`, `\`, karakter kontrol, atau hanya `..`: `400` |
| Simpan | isi di `data/upload/<uuid>` tanpa ekstensi; nama dan tipe di `data/meta/<uuid>` |
| Jawaban upload | `201`, header `Location`, body `id`, `nama`, `tipe`, `ukuran` |
| Unduh | `Content-Type` dari server, `attachment` dengan nama asli, `nosniff`, dikirim sebagai stream |
| Unduh gagal | id bukan UUID: `400`; tidak ada: `404` |

## Langkah
1. **Konfigurasi.** Batas multipart di `application.properties`. Folder data tetap `app.data-dir`.
2. **Penyimpanan.** Package `arsip`: service yang memeriksa nama dan tipe lalu menyalin stream, dan
   satu exception domain tanpa status HTTP.
3. **Web.** Package `web`: controller dan satu `ApiExceptionHandler` turunan
   `ResponseEntityExceptionHandler`.
4. **Buktikan yang ditolak.** `nyala && sh $A/uji.sh | tee hasil.txt` harus sama dengan:
  ```
  mime-palsu         415 problem+json
  skrip              415 problem+json
  teks-jadi-png      415 problem+json
  kosong             400 problem+json
  terlalu-besar      413 problem+json
  nama-naik          400 problem+json
  nama-backslash     400 problem+json
  nama-folder        400 problem+json
  nama-panjang       400 problem+json
  tanpa-bagian       400 problem+json
  bukan-multipart    415 problem+json
  id-ngawur          400 problem+json
  id-tidak-ada       404 problem+json
  ```
5. **Buktikan yang diterima.** PNG di atas 1 MB harus lolos, dan unduhannya identik:
  ```
  mkdir -p contoh
  { printf '\211PNG\r\n\032\n\000\000\000\015IHDR'; head -c 1500000 /dev/zero; } > contoh/foto.png
  printf '%%PDF-1.4\n%%%%EOF\n' > contoh/surat.pdf
  api /api/v1/files -i -F 'file=@contoh/foto.png;filename=foto liburan é.png'
  api /api/v1/files -F file=@contoh/surat.pdf
  ID=$(ls -S data/upload | head -1)
  curl -s -D - -o contoh/unduhan localhost:$APP_PORT/api/v1/files/$ID | grep -E '^(HTTP|Content|X-)'
  cmp contoh/unduhan contoh/foto.png && echo identik
  mati
  ```
6. **Lab 4.15, `ANCAMAN.md`.** (a) `## Matriks`: minimal 6 baris tabel dengan kolom Ancaman, Jalur,
   Mitigasi, Bukti (perintah atau nama kasus `uji.sh`), Sisa risiko. Wajib ada: MIME palsu,
   ukuran, path traversal, disk penuh, polyglot atau malware, unduhan tanpa hak.
   (b) `## Desain streaming`: di mana byte berada dari klien sampai disk dan sebaliknya.
   (c) `## Yang belum ditangani`: minimal 2 butir, jujur.

## Petunjuk khusus modul
- `terlalu-besar` berhasil tetapi PNG 1,5 MB ditolak: "Batas bawaan berapa?"
- `teks-jadi-png` lolos: "Apa saja yang kamu berikan ke Tika?"
- `bukan-multipart` menjawab `500`: "Bagaimana mapping tahu ia hanya menerima multipart?"
- `id-ngawur` `500`: "Tipe parameter `{id}` apa?"
- `kosong` menjawab `415`: "Mana yang diperiksa dulu?"
