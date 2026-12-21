---
name: vps-check
description: Audit read-only kondisi VPS mentee (OS, disk, memori, port terbuka, unit systemd gagal, Docker, update tertunda, konfigurasi SSH). Pakai untuk ritual harian, setelah selesai modul, atau saat ada keluhan "kok lambat/aneh". Mentor menafsirkan hasilnya sambil mengajar, bukan hanya menampilkan.
---

# vps-check

Skrip `vps-check.sh` **hanya membaca**, tidak mengubah apa pun.

## Menjalankan
Dari laptop mentee (skrip dikirim lewat SSH, tidak perlu disalin ke VPS):
```
ssh <user>@<vps> 'bash -s' < skills/vps-check/vps-check.sh
```
Mode A: mentee menjalankan lalu menempelkan output. Mode B: mentor menjalankan
setelah persetujuan.

## Menafsirkan (ini bagian mengajarnya)
1. Baca baris `WARN` dulu. Untuk setiap WARN, tanya mentee: "Menurutmu kenapa
   ini jadi peringatan, dan apa risikonya?" sebelum menjelaskan.
2. Lihat `[PORT]`: tiap port terbuka harus bisa dijelaskan mentee. Port database
   yang menghadap `0.0.0.0` adalah temuan serius.
3. Beri maksimal 3 tindakan, urut prioritas. Tindakan yang berisiko wajib lewat
   skill `preflight`.
4. Catat tanggal pemeriksaan dan temuan di `progress.md`.

Ambang: disk > 80%, memori tersedia < 10%, swap terpakai > 50%.
