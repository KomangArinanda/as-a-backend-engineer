# Review hasil

Dijalankan di `~/labs/track9/9-01`, database harus jalan. Semua perintah hanya
membaca. Jalan pintas keluaran ringkas:

```
pq() { docker compose exec -T db psql -U idp -d idplab -At "$@"; }
```

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls POLA-AKSES.md HASIL.md sql/dokumen.sql sql/bukti.sql docs/adr/0001-penyimpanan-pesanan.md` | Kelima nama tercetak |
| Lima pola terpetakan | `grep -cE '^[\|] *A[1-5] *[\|]' POLA-AKSES.md` | `5` |
| Jenis store disebut | `grep -ciE 'relasional' POLA-AKSES.md; grep -ciE 'key-value' POLA-AKSES.md; grep -ciE 'search' POLA-AKSES.md` | Ketiganya `1` atau lebih |
| Dokumen lengkap | `pq -c "SELECT count(*) FROM pesanan_doc"` | `20000` |
| Item tidak hilang | `pq -c "SELECT sum(jsonb_array_length(doc->'items')) FROM pesanan_doc"` | `50000` |
| Bentuk dokumen | `pq -c "SELECT count(*) FROM pesanan_doc WHERE NOT doc ?& array['kode','status','dibuat_pada','pelanggan','toko','items','total']"` | `0` |
| Sama dengan tabel | `pq -c "SELECT count(*) FROM pesanan p LEFT JOIN pesanan_doc d USING (id) WHERE d.id IS NULL OR d.kode <> p.kode OR d.doc->>'status' IS DISTINCT FROM p.status OR (d.doc->>'total')::numeric IS DISTINCT FROM p.total"` | `0` |
| `kode` unik | `pq -c "SELECT count(*) FROM pg_indexes WHERE tablename = 'pesanan_doc' AND indexdef LIKE 'CREATE UNIQUE%(kode)'"` | `1` |
| Empat query diukur | `grep -ci 'explain' sql/bukti.sql` | `4` atau lebih |
| Dokumen dibongkar untuk A4 | `grep -c 'jsonb_array_elements' sql/bukti.sql` | `1` atau lebih |
| Bukti tidak menulis | `grep -ciE '^ *(insert\|update\|delete\|drop\|alter\|truncate\|create)' sql/bukti.sql` | `0` |
| Angka dicatat | `grep -ci 'buffers' HASIL.md; grep -ci 'execution time' HASIL.md` | Keduanya `1` atau lebih |
| Bagian ADR | `grep -cE '^## (Status\|Konteks\|Keputusan\|Alternatif\|Konsekuensi\|Kapan ditinjau ulang)' docs/adr/0001-penyimpanan-pesanan.md` | `6` |

## Catatan untuk mentor
- Jalankan `pm -f /sql/bukti.sql` untuk melihat hasil A3 dan A4. Omzet tertinggi
  adalah produk `147` (`32841000.00`), sama di tabel dan dokumen.
- Produk `8` muncul di 100 baris `pesanan_item` dan 100 dokumen, sedangkan di
  tabel `produk` cukup satu baris.
- Angka waktu dan `Buffers` berbeda antar mesin. Nilai arahnya: dokumen lebih
  sedikit membaca untuk satu struk, tabel lebih sedikit untuk agregasi.
- `POLA-AKSES.md` dinilai dari alasannya. A1 dan A4 relasional. A2 key-value,
  tetapi tabel dengan kolom kedaluwarsa sah untuk skala kecil. A3 boleh dokumen
  atau relasional dengan snapshot. A5 search, boleh dimulai dari PostgreSQL.
- Memasang lima server untuk lima pola tanpa angka adalah jawaban yang lemah.
