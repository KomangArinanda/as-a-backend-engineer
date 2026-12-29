# Review hasil

Dijalankan di `~/labs/track10/10-01` sesudah tugas mandiri, sebelum Break-it. Perintah hanya membaca.

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls HASIL.md adr/0001-pisahkan-katalog.md` | keduanya tercetak |
| TODO 1 dan 2 | `grep -c 'throw new UnsupportedOperationException' $T/katalog/KatalogHttp.java` | `0` |
| Mode dan timeout | `grep -E '^katalog\.(mode\|connect-timeout\|read-timeout)=' toko/src/main/resources/application.properties` | `http`, `500ms`, `2s` |
| Data pindah | `pm -U katalog -d katalogdb -Atc 'SELECT count(*) FROM produk'` | `3` |
| Tabel lama lepas | `pm -U toko -d tokodb -Atc "SELECT to_regclass('produk') IS NULL, to_regclass('produk_lama') IS NOT NULL"` | `t\|t` |
| Foreign key lepas | `pm -U toko -d tokodb -Atc "SELECT count(*) FROM pg_constraint WHERE contype='f'"` | `0` |
| Batas ditegakkan | `pm -U toko -d katalogdb -Atc 'SELECT 1'` | galat `permission denied` |
| Catatan | `grep -cE '^## (Sebelum\|Sesudah\|Harga pemisahan)' HASIL.md` | `3` |
| ADR terisi | `grep -c '<' adr/0001-pisahkan-katalog.md` | `0` |

## Catatan untuk mentor
- `## Harga pemisahan` yang baik menyebut: dulu pengurangan stok ikut dibatalkan bersama transaksi, sekarang
  stok sudah tersimpan di database lain sehingga tetap berkurang walau pesanan gagal. Bila hanya "lebih lambat",
  minta mentee membandingkan kedua angka stoknya.
- Stok yang berkurang tanpa pesanan **tidak diperbaiki** di modul ini. Cukup disadari; pola penanganannya
  (misalnya membatalkan lewat langkah balasan) di luar cakupan.
- Jawaban di ADR boleh "tetap monolit" bila alasannya jujur, asalkan keempat bagian terisi.
