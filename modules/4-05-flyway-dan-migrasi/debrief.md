# Debrief

## Jelaskan balik
1. Apa yang dicatat `flyway_schema_history`, dan apa yang **tidak** ia ketahui tentang skemamu?
2. Kenapa skrip yang sudah jalan tidak diubah? Apa yang `repair` lakukan dan tidak lakukan?
3. Apa arti expand/contract untuk dua versi aplikasi yang hidup bersamaan?
4. Kenapa `ddl-auto=update`, `baseline-on-migrate`, dan `clean` berbahaya, masing-masing satu kalimat?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tabel `payments` berisi 50 juta baris dan dipakai terus di jam sibuk. Produk minta
  kolom `channel` wajib diisi, diturunkan dari kolom `method`, plus index `(channel, created_at)`.
  Deploy bergulir: versi lama dan baru jalan bersamaan sekitar 10 menit. Rekan mengusulkan satu
  migrasi: `ADD COLUMN ... NOT NULL`, `UPDATE` semua baris, `CREATE INDEX`." Jelaskan apa yang salah,
  rancang urutan rilisnya, dan sebutkan yang kamu pantau dan lakukan kalau ada langkah yang gagal.
- **Kriteria tuntas:** (1) Masalah: kode lama gagal `INSERT` karena `NOT NULL`; `UPDATE` 50 juta
  dalam satu transaksi menahan lock, membengkakkan tabel dan WAL, dan membuat start aplikasi
  lama; `CREATE INDEX` biasa menahan tulis. (2) Urutan: tambah nullable; kode baru menulis
  `channel`; backfill **di luar Flyway** per potongan kecil dan idempoten; index `CONCURRENTLY` di
  skrip sendiri dengan `transactional-lock=false` (atau dijalankan operator); baru `NOT NULL`,
  dengan lock pendek (mis. `CHECK ... NOT VALID` lalu `VALIDATE`). (3) Pantau `pg_stat_activity`,
  lock, `indisvalid`, keterlambatan replika; punya `lock_timeout`. (4) Gagal: roll forward,
  bersihkan index `INVALID`, `repair` hanya sesudah skema dicek. Diuji dulu di salinan berukuran
  produksi. TODO(mentor): bobot tiap poin dan batas "cukup".
