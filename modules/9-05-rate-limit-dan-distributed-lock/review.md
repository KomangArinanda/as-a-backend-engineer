# Review hasil

Dijalankan di `~/labs/track9/9-05` sesudah tugas mandiri, sebelum Break-it.
Perintah hanya membaca. `R=src/main/resources`.

| Poin [W] | Perintah (read-only) | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls HASIL.md $R/ember.lua $R/ambil.lua $R/lepas.lua` | Keempatnya tercetak |
| Jatah dihitung | `grep -c 'math.min' $R/ember.lua` | `1` atau lebih |
| Ember tersimpan | `rc HGETALL kuota:budi` | berisi `token` dan `waktu` |
| Ember berumur | `rc PTTL kuota:budi` | lebih dari `0` (jalankan paling lama 100 detik sesudah tes) |
| Lock bersyarat dan berumur | `grep -c "'NX', *'PX'" $R/ambil.lua` | `1` atau lebih |
| Token naik | `rc GET fence:rekap` | angka `1` atau lebih |
| Lepas milik sendiri | `grep -cE "'(GET\|DEL)'" $R/lepas.lua` | `2` atau lebih |
| Lock tidak tertinggal | `rc EXISTS lock:rekap` | `0` |
| Rekap tersimpan | `pm -At -c 'SELECT total FROM rekap'` | `100` |
| Dua instance memakai satu catatan | keluaran langkah 2 di `HASIL.md` | `budi` kedua `lolos=0` |
| Catatan | `grep -cE '^## (Rate limit\|Lock\|Batas)' HASIL.md` | `3` |

## Catatan untuk mentor
- Angka di `HASIL.md` adalah bukti utama. Bila meragukan, minta mentee
  menjalankan ulang langkah 2 dan 3 dan memperlihatkan keluarannya.
- `lepas.lua` yang langsung `DEL` tanpa membandingkan lolos uji biasa, tetapi
  salah. Tanyakan apa yang terjadi bila lock sudah berpindah pemilik.
- `ember.lua` tanpa `math.min` membuat user yang lama diam menimbun token.
- Jawaban `## Batas` yang baik menyebut: tanpa Redis keputusan tidak bisa dibuat
  (pilih menolak atau meloloskan), lock bisa habis saat job masih jalan, dan
  header `X-User` tidak membuktikan identitas.
