# Review hasil

Dijalankan setelah mentee selesai, dari folder proyek dengan `. $A/bantu.sh` sudah dimuat.
Aplikasi dan stub harus mati. Tabel hanya membaca berkas.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| 12 potongan ditinjau | `grep -cE '^### P[0-9]{2}' TINJAUAN.md` | `12` |
| Tiap potongan berlabel | `for w in Masalah Dampak Bukti Perbaikan Prioritas; do grep -c "$w:" TINJAUAN.md; done` | lima angka, masing-masing 12 atau lebih |
| Ada urutan perbaikan | `grep -c '^## Urutan perbaikan' TINJAUAN.md` | `1` |
| ADR lengkap | `grep -cE '^## (Konteks\|Keputusan\|Alternatif\|Konsekuensi\|Risiko)' ADR.md` | `5` |
| Pool tidak diperbesar | `grep -c 'maximum-pool-size=2' src/main/resources/application.properties` | `1` |
| Kontrak utuh | `diff -q KONTRAK.md $A/awal/KONTRAK.md; echo $?` | `0` |

## Uji perilaku (menulis, hanya di database lab)
```
bash $A/uji.sh | tee sesudah.txt
```
Hasil diharapkan, sama persis:
```
pemilik      sendiri=200 orang-lain=ditolak tanpa-token=401
bayar-lain   status=ditolak
actuator     health=200 env=tertutup
upload       sah=201 keluar-folder=tidak bukan-png=400 milik-orang=ditolak
async        respons-cepat=ya email-sesudah-shutdown=terkirim
log          baris-berisi-rahasia=0
bayar        normal=200 db=LUNAS
gateway-macet status=202 cepat=ya baca-order=200 db=MENUNGGU
pengingat    order=8 ganda=tidak
```

## Kunci temuan (hanya mentor)
Jangan tunjukkan sebelum mentee selesai. Kolom "Di proyek" = diperiksa `uji.sh`.

| P | Modul | Cacat | Di proyek | Prioritas wajar |
|---|---|---|---|---|
| 01 | 6-01 | nama berkas dari klien (path traversal), isi tidak diperiksa | ya | P0 |
| 02 | 6-06 | retry `POST` tanpa `Idempotency-Key`, tanpa jeda, `4xx` ikut diulang: refund ganda | tidak | P0 |
| 03 | 6-03 | token hanya di-decode: tanpa signature dan `exp`, peran bisa dikarang | tidak | P0 |
| 04 | 6-05 | baca lalu tandai, dua instance mengirim ganda | ya | P1 |
| 05 | 6-02 | antrean tanpa batas sehingga `max` tak terpakai; kegagalan `void` tak sampai ke pemanggil, tanpa retry atau jejak status | tidak | P1 |
| 06 | 6-02 | self-invocation: `@Async` tidak berlaku, request ikut menunggu | ya | P1 |
| 07 | 6-01 | batas 2GB, seluruh isi ke memori, percaya `Content-Type` | tidak | P1 |
| 08 | 6-04 | kartu dan email di log, actuator terbuka dengan nilai rahasia | ya | P0 |
| 09 | 6-06 | HTTP tanpa timeout di dalam transaksi: pool habis | ya | P1 |
| 10 | 6-04 | database di liveness (restart berantai); tag `orderId`/`email` (kardinalitas, data pribadi) | tidak | P1 |
| 11 | 6-03 | otentikasi tanpa otorisasi (IDOR); `singleRow` juga jadi `500` bila tak ada | ya | P0 |
| 12 | 6-05 | cron tanpa `zone`, satu thread scheduler (job lain tertahan), tidak idempotent | tidak | P1 |

## Catatan untuk mentor
- Kondisi awal: hampir semua baris gagal. Itu benar.
- Nama kelas dan cara perbaikan boleh berbeda. Yang dinilai perilaku dan alasan.
- `async`: `new Thread` membuat respons cepat tetapi email hilang saat shutdown.
- Klaim-lalu-kirim bisa kehilangan pengingat bila kirim gagal. Tanyakan di debrief.
