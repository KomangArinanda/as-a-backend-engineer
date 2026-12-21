---
name: preflight
description: Gerbang keselamatan SEBELUM operasi berisiko di VPS mentee (ubah SSH, firewall, hapus data, ubah disk atau partisi, drop database, hapus volume Docker, chmod/chown rekursif, upgrade besar). Hasilnya GO atau NO-GO. Wajib dipakai sebelum perintah tersebut, termasuk saat break-it.
---

# preflight

Hasil akhir hanya **GO** atau **NO-GO**. NO-GO tidak boleh dilewati dengan alasan
"cuma sebentar".

## Langkah
1. **Sebut aksinya.** Apa yang akan dijalankan, dan apa dampak terburuknya.
   Tentukan kategorinya di `actions.md`.
2. **Snapshot atau backup.** Tanya nama dan waktu snapshot terakhir. Belum ada
   atau terlalu lama: NO-GO, minta mentee membuatnya di panel provider.
   Catat di bagian "Snapshot VPS" `progress.md`.
3. **Cek tambahan sesuai kategori** (`actions.md`): sesi kedua, jalur darurat, dll.
4. **Rencana mundur satu baris.** Bagaimana membatalkan. Mentee menuliskannya
   sendiri dengan kata sendiri.
5. **Konfirmasi.** Mentee mengetik `lanjut`. Tanpa itu, NO-GO.

## Format jawaban
```
PREFLIGHT: <aksi>
Snapshot: ok/tidak | Sesi kedua: ok/n.a. | Rencana mundur: ok/tidak
Hasil: GO / NO-GO (alasan)
```
