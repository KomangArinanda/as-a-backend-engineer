# Review hasil

Dijalankan setelah mentee selesai, dari folder proyek dengan `. $A/bantu.sh` sudah
dimuat. Perintah di tabel hanya membaca (kode, `git`, `GET`, `SELECT`); dua baris T2
menyalakan ulang aplikasi. Muat bantuan review, lalu nyalakan aplikasi:
```
nyala
M=src/main/resources/db/migration
LAMA=$(git rev-list --max-parents=0 HEAD)
campur() { seq 200 | xargs -P 20 -I{} sh -c 'i=$(({} % 20 + 1)); curl -s "localhost:'$APP_PORT'/api/pelanggan/$i/ringkasan" | grep -q "\"pelangganId\":$i," || echo x' | wc -l | tr -d ' '; }
tolak() { nyala "$@" > /dev/null && echo start || { grep -q 'toko.ongkir' app.log && echo tolak || echo gagal-lain; }; }
```
Kalau `nyala` tidak menjawab `app siap`, temuan migrasi atau konfigurasi belum beres:
periksa `app.log`. Baris HTTP dan log di tabel tidak bermakna saat aplikasi mati (hitungan
`grep -c` bisa `0` dan tampak lolos).

| Temuan | Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|---|
| T3 | Skrip yang sudah jalan kembali utuh | `git diff $LAMA --stat -- $M/V1__skema.sql $M/V2__data.sql \| wc -l \| tr -d ' '` | `0` |
| T3 | Riwayat tidak diutak-atik | `pm -tAc "SELECT checksum FROM flyway_schema_history WHERE version = '1'"` | `230511969` |
| T3 | Kolom ditambah lewat migrasi baru | `pm -tAc "SELECT count(*) FROM flyway_schema_history WHERE success AND version NOT IN ('1', '2')"` | 1 atau lebih |
| T3 | Tidak ada pelonggaran | `grep -rhE 'validate-on-migrate\|ignore-migration-patterns\|ddl-auto *[=:] *(update\|create)' src/main/resources \| wc -l \| tr -d ' '` | `0` |
| T1 | Ringkasan paralel tidak tertukar | `campur` | `0` |
| T2 | Tidak ada nilai bawaan di kode | `grep -rn 'toko.ongkir:' src/main/java \| wc -l \| tr -d ' '` | `0` |
| T4 | Statement halaman 10 baris | `hitungsql '/api/orders?size=10'` | `4` atau kurang |
| T4 | Statement halaman 50 baris | `hitungsql '/api/orders?size=50'` | `4` atau kurang |
| T4 | Tanpa paging di memori dan open-in-view | `grep -cE 'HHH90003004\|open-in-view is enabled' app.log` | `0` |
| T5 | Data internal tidak keluar | `api /api/orders/1 \| grep -ciE 'internalNote\|RAHASIA'` | `0` |
| T5 | Order tak ada | `api /api/orders/999999 \| tail -1` | `status 404` |
| T5 | Format error standar | `curl -s -D - -o /dev/null localhost:$APP_PORT/api/orders/999999 \| grep -ci 'problem+json'` | `1` |
| T5 | Ukuran halaman dibatasi | `api '/api/orders?size=1000' \| tail -1` | `status 400` |
| T2 | Tanpa konfigurasi, menolak start | `PROFIL= tolak` | `tolak` |
| T2 | Nilai tidak masuk akal ditolak | `tolak --toko.ongkir=-1` | `tolak` |
| - | Data lama tidak diubah diam-diam | `pm -tAc "SELECT count(*) FROM orders o WHERE id <= 200 AND total_amount = (SELECT sum(quantity * unit_price) FROM order_items i WHERE i.order_id = o.id)"` | `20` |
| - | INSIDEN.md punya empat bagian | `grep -cE '^## (Ringkasan\|Kronologi\|Temuan\|ADR)' INSIDEN.md` | `4` |
| - | Enam temuan atau lebih | `grep -c '^### T[0-9]' INSIDEN.md` | 6 atau lebih |
| - | Tiap temuan berlabel | `for w in 'Bukti:' 'Akar masalah:' 'Perbaikan:' 'Pencegahan:'; do grep -c "$w" INSIDEN.md; done` | empat angka, masing-masing 6 atau lebih |

## Uji perilaku (menulis, hanya di database lab)
Menulis order uji, lalu mengembalikan stok, order, dan audit ke awal.
```
nyala && bash $A/uji.sh | tee sesudah.txt
```
Hasil diharapkan, sama persis:
```
ringkasan-paralel salah=0
daftar query-10=hemat query-50=hemat
detail 200 bersih
order-tak-ada 404 bersih
pelanggan-tak-ada 404 bersih
size-berlebihan 400 bersih
sukses 201 bersih orders=+1 items=+2 stok=-3 audit=+1
total-sukses 63000.00
stok-habis 409 bersih orders=+0 items=+0 stok=+0 audit=+1
jumlah-minus 400 bersih orders=+0 items=+0 stok=+0 audit=+0
items-kosong 400 bersih orders=+0 items=+0 stok=+0 audit=+0
tanpa-customer 400 bersih orders=+0 items=+0 stok=+0 audit=+0
produk-asing 400 bersih orders=+0 items=+0 stok=+0 audit=+1
pelanggan-asing 404 bersih orders=+0 items=+0 stok=+0 audit=+1
order-paralel gagal=0
```
Lalu `mati`.

## Kunci temuan (hanya mentor)
Jangan tunjukkan sebelum mentee selesai.
- **T1 State di singleton** (4-01). `RingkasanService` menyimpan `pelanggan` di field;
  request lain menimpanya di antara tulis dan baca. Benar saat berurutan. Acuan: variabel
  lokal.
- **T2 Konfigurasi senyap** (4-02). `application-prod.properties` menulis
  `toko.ongkos-kirim`, kode membaca `${toko.ongkir:0}`. 20 order terakhir (181 sampai
  200) tanpa ongkir. Acuan: `@ConfigurationProperties` + `@Validated` + `@NotNull
  @Positive`, tanpa bawaan, kunci `toko.ongkir`.
- **T3 Skrip lama diedit** (4-05). Commit kedua menambah `catatan` di `V1`. Acuan: isi
  `V1` dari commit pertama, `ADD COLUMN` di `V3`. `flyway repair` menyamakan checksum
  tetapi kolomnya tetap tidak ada.
- **T4 N+1 dan open-in-view** (4-03, 4-04). Halaman 10 baris: 22 statement, 50 baris: 72.
  Acuan: `@EntityGraph` untuk `customer`, `@BatchSize` untuk `items` (3 statement),
  `@Transactional(readOnly = true)`, `spring.jpa.open-in-view=false`. `join fetch` koleksi
  dengan paging memicu `HHH90003004`.
- **T5 Batas API** (4-06, 4-07). Entity jadi respons (`internalNote`), handler meneruskan
  pesan exception, tanpa validasi (`items` kosong `201`, jumlah minus `500`). Acuan: DTO,
  Bean Validation, batas `size`, `ProblemDetail`, `404`.
- **T6 Transaksi** (4-08). `StokHabisException` checked: commit separuh. Acuan:
  `rollbackFor`. Audit harus selamat dari rollback: paling bersih, kelas fasad tanpa
  transaksi memanggil audit lalu service order. `REQUIRES_NEW` di dalam transaksi order
  lolos uji satu per satu tetapi gagal di `order-paralel` (dua koneksi per request, pool
  habis; log `Connection is not available`).

## Catatan untuk mentor
- Pada kondisi awal aplikasi tidak start, jadi hampir semua baris gagal. Itu benar.
- Nama kelas dan cara perbaikan boleh berbeda. Yang dinilai perilaku dan alasannya.
- Buka `INSIDEN.md` dan `git log -p`: bukti harus berupa hasil perintah, bukan klaim.
  Tanya: "Dari temuan ini, mana yang bisa muncul lagi tanpa ada yang tahu?"
