# Tugas mandiri

Gerbang 4. Kamu mengerjakan sendiri. Mentor tidak menyebut masalahnya; ia hanya
menjawab permintaan petunjuk lewat tangga di `petunjuk-mentor.md`. Folder kerja:
`~/labs/spring/4-99/order-service` (persiapan ada di `index.md`). **Jangan membuka
folder `aset/`** di repo mentoring: itu sama dengan membaca kunci jawaban.

## Tiket INC-4099 (P1): order-service

Layanan menerima order, menampilkan daftar dan detail order, dan ringkasan belanja per
pelanggan. Database `idpspring`: `customers`, `orders`, `order_items`, `stok`,
`audit_log`. Kontrak yang harus dipenuhi ada di `KONTRAK.md` di folder proyek. Produksi
memakai profil `prod`. Riwayat perubahan ada di `git log`.

**Laporan yang masuk:**
1. **Ops:** rilis pagi ini tidak mau start. Rilis sebelumnya jalan.
2. **CS:** pelanggan kadang melihat nama orang lain di halaman ringkasannya. Developer
   tidak pernah bisa mengulanginya di laptop.
3. **Finance:** sejak rilis terakhir, ongkos kirim tidak tertagih. Ops bersikeras sudah
   mengisi konfigurasi produksinya.
4. **DBA:** satu halaman daftar order memicu puluhan statement SQL, makin besar `size`
   makin banyak. Log startup juga berisi peringatan yang tidak pernah dibaca.
5. **Keamanan:** respons API memuat catatan internal pelanggan, pesan error memuat SQL,
   dan mitra berhasil mengirim order kosong.
6. **Gudang dan kepatuhan:** pembeli ditolak "stok tidak cukup", tetapi stok tetap
   berkurang dan order muncul. Kepatuhan menuntut setiap percobaan order tetap tercatat.

## Aturan main
- Perbaikan menghapus akar. **Bukan perbaikan:** mematikan validasi Flyway atau
  Hibernate, `flyway repair` tanpa bukti bahwa skema memang sudah cocok, `ddl-auto` selain
  `validate`, mengedit `flyway_schema_history`, memperbesar pool atau timeout, `sleep`,
  `synchronized` pada seluruh endpoint, atau menghapus fitur.
- Jangan menghapus atau mengubah order yang sudah ada tanpa jejak. Data lama yang salah:
  hitung, tulis, dan usulkan koreksinya. Jangan menjalankannya.
- Kontrak API di `KONTRAK.md` tidak boleh kamu ubah supaya cocok dengan kodemu.
- Untuk tiap temuan: bukti **sebelum** (perintah dan hasil), perbaikan, bukti
  **sesudah**. Tanpa bukti, temuan tidak dihitung.
- Urutkan sendiri apa yang dikerjakan lebih dulu.

## Hasil akhir
Di folder proyek:
- Kode, konfigurasi, dan migrasi yang sudah diperbaiki, di-`commit` satu per temuan.
- `INSIDEN.md`: bagian `## Ringkasan`, `## Kronologi` (urutan kerjamu dan alasannya),
  `## Temuan`, dan `## ADR: <judul keputusan terpenting>`. Di `## Temuan`, satu
  `### T<n> <judul>` per temuan, masing-masing berisi baris berlabel `Bukti:`,
  `Akar masalah:`, `Perbaikan:`, `Pencegahan:`. ADR berisi `Konteks`, `Keputusan`,
  `Alternatif`, `Konsekuensi`.
- Semua aturan di `KONTRAK.md` terbukti, termasuk saat diakses bersamaan.

## Langkah (kerangka, bukan petunjuk)
1. **Siapkan dan baca tiket dan `KONTRAK.md`.** Tulis daftar gejalamu di `INSIDEN.md`
   sebelum menyentuh apa pun.
2. **Triase.** Tulis urutan kerjamu dan alasannya di `## Kronologi`.
3. **Diagnosis.** Kumpulkan bukti: log, `api`, `hitungsql`, `pm`, `git`. Satu gejala bisa
   punya lebih dari satu penyebab, dan memperbaiki satu bisa memunculkan yang berikutnya.
4. **Perbaiki dan buktikan.** Satu perubahan, satu bukti sesudahnya, satu commit.
5. **Uji bersamaan.** Jangan hanya menguji satu request. Contoh perkakas: `seq 40 |
   xargs -P 20 -I{} curl ...`.
6. **Laporan dan ADR.** Pakai angka dari pengukuranmu sendiri.
7. **Keadaan akhir.** `mati`, dan pastikan `git status` bersih.

## Petunjuk
Minta ke mentor. Mentor menjawab bertahap dari `petunjuk-mentor.md`; mentee jangan membuka berkas itu.
