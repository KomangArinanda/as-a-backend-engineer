# Review hasil

Dijalankan sesudah mentee selesai, dari folder proyek dengan `. $A/bantu.sh` sudah dimuat. Tabel hanya
membaca berkas. Berkas ini hanya untuk mentor.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Temuan ditulis | `grep -cE '^### T[0-9]+' TINJAUAN.md` | `4` atau lebih |
| Tiap temuan berlabel | `for w in Masalah Dampak Bukti Perbaikan Prioritas; do grep -c "$w:" TINJAUAN.md; done` | lima angka, masing-masing tidak kurang dari jumlah temuan |
| Ada urutan | `grep -c '^## Urutan perbaikan' TINJAUAN.md` | `1` |
| ADR lengkap | `grep -cE '^## (Konteks\|Keputusan\|Alternatif\|Konsekuensi\|Risiko)' ADR.md` | `5` |
| Kontrak utuh | `diff -q KONTRAK.md $A/KONTRAK.md; echo $?` | `0` |
| Lingkungan utuh | `diff -q compose.yaml $A/compose.yaml; diff -q replica.sh $A/replica.sh; diff -q src/main/java/lab/idp/toko/Pembayaran.java $A/kode/Pembayaran.java; echo $?` | hanya `0` |
| Keadaan awal dicatat | `grep -c 'gagal$' sebelum.txt` | `6` |

## Uji perilaku (menulis, hanya di database lab)
```
nyala
bash $A/uji.sh | tee sesudah.txt
```
Bila semua janji dipenuhi, hasilnya `J1 lulus` sampai `J7 lulus`. **Wajib lulus:** `J3`, `J4`, `J5`, dan `J7`.
`J1`, `J2`, dan `J6` boleh `gagal` bila tercatat di ADR dengan alasan, pemilik, dan cara mengetahui.

## Kunci temuan (hanya mentor)

| Janji | Modul | Cacat di starter | Prioritas wajar |
|---|---|---|---|
| J1 | 9-02 | `ubahHarga` menghapus kunci `harga:{id}`, padahal cache memakai `produk:{id}` | P1 |
| J2 | 9-07 | daftar pesanan pemilik dibaca dari replica yang tertinggal | P1 |
| J3 | 9-05 | `GET` lalu `SET` tidak atomik, sehingga serbuan paralel lolos | P0 |
| J4 | 9-05 | periksa lalu tulis di dua instance tanpa lock atau constraint unik | P0 |
| J5 | 9-06 | pembayaran dipanggil di dalam transaksi: koneksi pool dan baris stok tertahan | P0 |
| J6 | 9-02 | cache-aside tanpa pencegah stampede | P2 |
| J7 | 9-02, 9-07 | penjaga: perbaikan J1 dan J2 tidak boleh mematikan cache atau replica | wajib tetap lulus |

## Perbaikan yang sah (contoh)
- J1: `redis.delete("produk:" + id)`.
- J2: baca daftar milik pembeli dari primary; laporan tetap ke replica.
- J3: `increment` lalu `expire` saat hasilnya 1, atau script Lua.
- J4: constraint unik pada `rekap(tanggal)` dengan `ON CONFLICT DO NOTHING`, atau lock ber-TTL di Redis.
  Constraint gagal dibuat selama masih ada tanggal ganda.
- J5: panggil `tagih()` di luar transaksi. Memperbesar pool saja tidak lulus.
- J6: `synchronized` dengan periksa ulang cache (paling banyak satu hitungan per instance), atau lock Redis.

## Catatan untuk mentor
- Kondisi awal: `J1` sampai `J6` gagal, `J7` lulus. Itu benar.
- J5: memindahkan `tagih()` menimbulkan pertanyaan baru: pembeli sudah ditagih tetapi penyimpanan gagal, atau
  stok habis. Tanyakan. Jawaban yang baik menyebut reservasi lalu konfirmasi, atau pengembalian dana. Cukup
  dijelaskan dan dicatat di ADR.
- Usulan MongoDB, Elasticsearch, dan sharding: tidak ada temuan yang disebabkan model data, pencarian teks,
  atau ukuran data. Jawaban yang baik menolaknya untuk insiden ini dan menyebut fakta yang akan mengubahnya.
