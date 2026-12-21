---
name: setup
description: Menu pengaturan mentee, bisa dibuka kapan saja (mirip "setup" pada tool CLI). Mengatur profil dan minat, menghubungkan atau mengganti VPS, memilih mode eksekusi A atau B, dan mereset progres. Pakai saat mentee memilih "Pengaturan", berkata "atur VPS", "ganti mode", atau saat modul butuh VPS yang belum diatur.
---

# setup

Baca `protocol/safety.md` dan `protocol/voice.md`. Satu pertanyaan per pesan. Perubahan hanya ditulis ke
`progress.md` setelah mentee setuju.

## Menu (bentuk tetap)

```
Pengaturan
1. Profil: panggilan {nama}, minat {ringkas}
2. VPS: {belum diatur | terhubung: provider, spek}
3. Cara eksekusi: mode {A | B}
4. Reset progres
5. Balik ke menu utama
```

Setelah tiap bagian selesai, tampilkan menu ini lagi sampai mentee memilih 5.

## 1. Profil
Tanya apa yang ingin diubah: panggilan, tujuan atau minat. Perbarui header `progress.md`.

## 2. VPS
Pilihan: **hubungkan / ganti / lepaskan / kembali**. Untuk hubungkan atau ganti:
1. Tanya provider, CPU, RAM, OS. Minimal 1 CPU / 2 GB, disarankan 2 CPU / 4 GB.
   Di bawah minimal: katakan jujur bahwa Java + Postgres + Redis akan sesak, tawarkan
   lanjut dengan sadar risiko. Belum punya VPS: bantu memilih dan membuat satu,
   atau "nanti saja" (jangan menekan).
2. Pastikan VPS **masih kosong**. Jika ada isi penting, sarankan VPS baru atau snapshot dulu.
3. Minta mentee SSH ke VPS dan menempelkan:
   `uname -a; head -3 /etc/os-release; nproc; free -m`. Cocokkan dengan jawaban
   langkah 1. Di Mode A jangan masuk ke VPS sendiri.
4. Catat `VPS: terhubung (provider, spek, tanggal)`. Lepaskan: `VPS: belum diatur`.
   Jangan menyimpan alamat IP, username, atau kunci apa pun di repo.

## 3. Mode eksekusi
Jelaskan singkat: **A** mentee mengetik sendiri (default, paling banyak belajar),
**B** mentor mengeksekusi setelah persetujuan per langkah. Simpan pilihannya.
Mode B tidak menghapus aturan di `protocol/safety.md`.

## 4. Reset progres
1. Jelaskan akibatnya: semua status modul dan konsep hilang.
2. Salin `progress.md` ke `progress.backup-YYYYMMDD.md` (hanya menyalin).
3. Minta mentee mengetik `reset`. Selain itu, batalkan.
4. Salin ulang `templates/progress.md` sebagai `progress.md`, isi nama dan minat
   dari cadangan. Beri tahu nama berkas cadangannya.
Jangan menghapus berkas cadangan.
