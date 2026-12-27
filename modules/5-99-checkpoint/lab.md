# Tugas mandiri

Gerbang 4. Kamu mengerjakan sendiri. Mentor tidak menyebut masalahnya; ia hanya menjawab
permintaan petunjuk lewat tangga di `petunjuk-mentor.md`. Folder kerja: `~/labs/spring/5-99`
(`toko` dan `tes-api`; persiapan ada di `index.md`, kalau belum, jalankan `siapkan.sh`).
**Jangan membuka `aset/uji.sh`, `aset/kunci/`, dan `aset/app/`** di repo modul: itu kunci jawaban.

## Tiket INC-5099 (P1): layanan pesanan, Senin pagi

Layanan `toko` melayani `POST /customers`, `POST /orders`, `POST /orders/checkout`,
`GET /orders/{id}`, `POST /orders/{id}/bayar`, `POST /orders/{id}/batal`, dan
`POST /orders/kadaluarsa` (membatalkan order `BARU` yang lebih tua dari 24 jam). Aturan diskon:
subtotal **Rp500.000 ke atas** mendapat potongan 10 persen. Suite di `toko/src/test` (kelas
`Awal*Test`) dan `tes-api` (`AwalApiTest`) hijau, dan rilis Jumat lolos. Lima laporan masuk:

1. **Finance:** order dengan subtotal tepat Rp500.000,00 dibayar penuh, tanpa diskon. Order
   Rp500.001 benar mendapat diskon.
2. **Tim mobile:** request `POST /orders` dengan satu item berjumlah `0` dijawab `500`. Kontrak
   kita: `400` dengan daftar kesalahan per field.
3. **Operasi:** setelah job `POST /orders/kadaluarsa` jalan, ada order yang sudah `DIBAYAR` ikut
   menjadi `DIBATALKAN`.
4. **Support:** `POST /orders/checkout` saat gateway menolak dijawab `502` (benar), tetapi baris
   `orders` dan `order_items` tertinggal di database dan muncul di laporan "order menggantung".
5. **SRE:** gateway yang menjawab setelah 1,2 detik tetap dianggap sukses. Batas yang kita
   tetapkan (`PAYMENT_TIMEOUT_MS` di `.env`) setengah detik dengan dua percobaan, jadi seharusnya
   `502` setelah dua kali gagal.

## Aturan main
- Satu laporan sama dengan satu bug. Beri nama kelas tesmu `B<nomor laporan>...Test`, misalnya
  `B1DiskonBatasTest`. Tes toko di `toko/src/test/java/lab/idp/toko`, tes automation di
  `tes-api/src/test/java/lab/idp/api`. Satu bug boleh punya lebih dari satu kelas. Penilai hanya
  menghitung kelas yang **levelnya tepat** (ia membaca anotasinya, bukan namanya).
- Urutan wajib per bug: tes **merah** pada kode berbug (simpan pesan gagalnya), perbaiki akar
  masalah, tes **hijau**. Tes yang tidak pernah merah tidak dihitung.
- Tesmu harus bisa dikompilasi dan dijalankan pada **kode awal**: penilai menjalankannya pada
  salinan kode asli. Jangan menambah kelas atau metode publik di `src/main` untuk memperbaiki bug
  (ubah isinya saja). Perbaikan boleh di kode produksi atau di `compose.yaml`.
- **Bukan perbaikan:** menghapus validasi atau constraint, melonggarkan asersi, menaikkan timeout
  agar tes lolos, `Thread.sleep`, atau mengubah tes `Awal*`. Perbaikan menghapus akar, bukan
  menutup gejala.
- Tes deterministik: tanpa `Thread.sleep`, tanpa jam sistem (pakai `Clock` tetap), tanpa urutan
  antar tes. Tes automation membuat datanya sendiri dan memakai harga unik (`hargaUnik()`).
- Pilih levelmu sendiri. Mentor tidak akan mengatur urutan atau levelnya.

## Hasil akhir
Di `~/labs/spring/5-99`:
- Lima kelas tes (atau lebih), minimal satu per bug `B1` sampai `B5`, **masing-masing di level
  yang tepat**, merah pada kode awal dan hijau pada kodemu.
- Kode `toko` yang diperbaiki (dan `compose.yaml` bila perlu). Seluruh suite hijau.
- `PETA.md` di `~/labs/spring/5-99`, satu baris per bug, dengan kolom: `Bug`, `Gejala`,
  `Lapisan penyebab`, `Level tesku`, `Level yang buta dan kenapa` (satu kalimat tiap baris).
- `bash $REPO/modules/5-99-checkpoint/aset/uji.sh` berakhir `UJI LOLOS`.

## Langkah (kerangka, bukan petunjuk)
1. **Siapkan dan kenali.** Muat variabel (`index.md`). Jalankan suite awal toko (`./mvnw test`) dan
   naikkan Compose (`docker compose up -d --build --wait`). Jalankan `tes-api` (`./mvnw test`
   di `~/labs/spring/5-99/tes-api`). Semuanya hijau. Baca tiket dua kali.
2. **Triase.** Untuk tiap laporan, tulis di `PETA.md` hipotesismu: di lapisan mana penyebabnya
   hidup, sebelum menulis satu tes pun.
3. **Tes merah.** Tulis tes di level hipotesismu. Merah: baca pesan gagalnya, cocokkan dengan
   gejala. Hijau pada kode berbug: level itu buta (atau tesmu salah), pindah level.
4. **Perbaiki.** Satu bug, satu perubahan. Setelah mengubah kode toko, bangun ulang dan naikkan
   Compose: `./mvnw -q -DskipTests package` lalu `docker compose up -d --build --wait`.
5. **Seluruh suite.** `./mvnw test` di `toko` dan di `tes-api`, keduanya hijau.
6. **Penilai.** Jalankan `uji.sh` (beberapa menit). Ia membuang dan menaikkan lagi Compose
   `idp-lab-5-99` milikmu. Baca tabelnya: kolom `Level`, `Sebelum`, `Sesudah`, `Acuan`.
7. **Bersihkan.** `docker compose down -v` di `toko`. Tidak ada container atau volume
   `idp-lab-5-99` tersisa.

## Petunjuk
Minta ke mentor. Mentor menjawab bertahap dari `petunjuk-mentor.md`; mentee jangan membuka berkas itu.
