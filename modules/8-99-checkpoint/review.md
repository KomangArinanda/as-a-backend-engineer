# Review hasil

Dijalankan sesudah mentee selesai, dari folder proyek dengan `. $A/bantu.sh` sudah dimuat. Tabel hanya
membaca berkas. Berkas ini hanya untuk mentor.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Temuan ditulis | `grep -cE '^### T[0-9]+' TINJAUAN.md` | `4` atau lebih |
| Tiap temuan berlabel | `for w in Masalah Dampak Bukti Perbaikan Prioritas; do grep -c "$w:" TINJAUAN.md; done` | lima angka, masing-masing tidak kurang dari jumlah temuan |
| Ada urutan | `grep -c '^## Urutan perbaikan' TINJAUAN.md` | `1` |
| ADR lengkap | `grep -cE '^## (Konteks\|Keputusan\|Alternatif\|Konsekuensi\|Risiko)' ADR.md` | `5` |
| Dua instance tetap ada | `grep -c 'server app' nginx/conf.d/upstream.conf` | `2` |
| Kontrak utuh | `diff -q KONTRAK.md $A/KONTRAK.md; echo $?` | `0` |
| Keadaan awal dicatat | `grep -c 'gagal' sebelum.txt` | `7` |

## Uji perilaku (menulis, hanya di database lab)
```
bash $A/uji.sh | tee sesudah.txt
```
Bila semua janji dipenuhi, hasilnya `J1 lulus` sampai `J8 lulus`. **Wajib lulus:** `J1`, `J2`, `J3`, `J4`, dan
`J8`. `J5`, `J6`, dan `J7` boleh `gagal` bila tercatat di ADR dengan alasan, pemilik, dan cara mengetahui.

## Kunci temuan (hanya mentor)

| Janji | Modul | Cacat di starter | Prioritas wajar |
|---|---|---|---|
| J1 | 8-01, 8-02 | response pribadi `public, max-age`, shared cache tidak membedakan pengguna | P0 |
| J2 | 8-02 | `/admin/` terbuka lewat gateway: siapa pun bisa membuat instance sakit | P0 |
| J3 | 8-02 | `503` tidak dicoba ke instance lain | P1 |
| J4 | 8-04 | pengumuman hanya di memori satu instance (`app.penyiar=lokal`) | P1 |
| J5 | 8-04 | batas diam gateway lebih pendek daripada heartbeat; client bisa menyambung ulang | P1 atau P2 |
| J6 | 8-03 | N+1 pada `item` | P1 atau P2 |
| J7 | 8-01 | `keepalive_timeout 0` | P2 |
| J8 | 8-01 | penjaga: perbaikan J1 tidak boleh mematikan semua cache | wajib tetap lulus |

## Catatan untuk mentor
- Kondisi awal: `J1` sampai `J7` gagal, `J8` lulus. Itu benar.
- Sesudah `J1` diperbaiki di aplikasi, salinan lama di gateway masih bisa disajikan sampai habis umurnya.
  Tanyakan apakah mentee memperhatikannya dan apa yang dilakukan pada insiden nyata (buang salinan, beri tahu
  pemilik data).
- `J3`: `POST` tidak dicoba ulang secara bawaan, dan itu benar.
- `J4`: cara lain yang sah, misalnya tiap instance membaca status dari database secara berkala, diterima bila
  seketika menurut kontrak dan biayanya disebut.
