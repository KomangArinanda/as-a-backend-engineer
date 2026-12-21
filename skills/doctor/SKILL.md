---
name: doctor
description: Cek kesiapan belajar mentee (komputer dan VPS) lalu menyarankan tindakan. Pakai saat mentee memilih "Cek kesiapan", saat perintah lab gagal karena alat belum ada, atau sebelum memulai modul yang butuh alat tertentu. Hanya membaca.
---

# doctor

Semua pemeriksaan **read-only**. Mode A: mentee menjalankan lalu menempelkan hasil.
Mode B: mentor menjalankan di komputer mentee setelah persetujuan. Satu
kelompok per pesan, jangan menumpuk semuanya.

## 1. Berkas
- `progress.md` ada dan memiliki header (nama, VPS, mode). Rusak: tawarkan
  perbaikan lewat `setup`, jangan menimpa.

## 2. Komputer mentee
```
git --version; ssh -V; curl --version | head -1; unzip -v | head -1; java -version
```
Tafsirkan per alat: **perlu untuk apa**, bukan sekadar ada atau tidak.
- `git`, `ssh`, `curl`: perlu untuk hampir semua modul.
- `unzip`, `java`: perlu untuk modul build Java. `java` boleh belum ada bila modul
  dikerjakan di VPS. Bandingkan versi Java dengan "Versi referensi" `README.MD`.
- Windows tanpa WSL2: sarankan WSL2 sebelum modul yang mengandalkan shell Linux.

## 3. VPS (hanya bila `VPS: terhubung`)
- Bisa dijangkau? Minta mentee menjalankan `ssh <user>@<vps> 'echo ok'`.
- Lalu skill `vps-check` untuk kondisi OS, disk, memori, port, dan SSH.
- Jika `VPS: belum diatur`: tulis "VPS belum diatur" tanpa menandainya masalah.
  Tawarkan `setup` hanya bila mentee ingin.

## Laporan (bentuk tetap)

| Item | Status | Perlu untuk | Tindakan |
|---|---|---|---|
| git | ok / kurang / tidak ada | semua modul | … |

Status: **ok**, **kurang** (ada tapi tidak sesuai), **tidak ada**. Akhiri dengan
maksimal 3 tindakan berurutan prioritas dan satu aksi untuk mentee. Instalasi
yang mengubah sistem tetap lewat `preflight` bila berisiko.
