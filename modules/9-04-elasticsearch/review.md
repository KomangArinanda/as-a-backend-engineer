# Review hasil

Dijalankan di `~/labs/track9/9-04`. Semua perintah hanya membaca.
`A=docs/adr/0001-pencarian-katalog.md`.

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls mapping.json queries.json SINKRON.md $A` | Keempatnya tercetak |
| JSON sah | `python3 -m json.tool mapping.json` dan `python3 -m json.tool queries.json` | Tercetak rapi, tanpa error |
| Dua tipe teks dipakai | `grep -cE '"(text\|keyword)"' mapping.json` | lebih dari 0 |
| Ada filter | `grep -c '"filter"' queries.json` | `1` atau lebih |
| Sinkronisasi lengkap | `grep -cE '^## (Cara\|Gagal\|Hapus)' SINKRON.md` | `3` |
| ADR lengkap | `grep -cE '^## (Status\|Konteks\|Keputusan\|Alternatif\|Konsekuensi\|Kapan)' $A` | `6` |

## Catatan untuk mentor
Angka `grep` hanya memeriksa keberadaan. Baca isinya:
- `nama`, `deskripsi` `text`; `merek`, `kategori` `keyword`; `harga`, `stok`
  angka; `aktif` `boolean`; `dibuat_pada` `date`.
- Kata pencarian di `must` dengan bobot lebih pada `nama`; merek, kategori,
  harga, dan `aktif` di `filter`.
- `SINKRON.md` menjawab kegagalan dan penghapusan. Salin ulang berkala sah bila
  jedanya memenuhi satu menit dan bebannya untuk 40.000 produk dibahas.
- Memilih PostgreSQL adalah jawaban sah bila alasannya kuat.
