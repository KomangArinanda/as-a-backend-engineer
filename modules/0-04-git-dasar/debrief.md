# Debrief

## Jelaskan balik
1. Apa beda working tree, staging area, dan commit?
2. Apa gunanya branch bagi orang yang bekerja sendirian?
3. Apa beda commit dan push, serta apa beda Git dan GitHub?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tiga mahasiswa membuat situs acara kampus. Selama ini mereka saling mengirim zip lewat
  chat. Di folder itu ada daftar nomor telepon panitia dan hasil ekspor gambar yang dibuat ulang otomatis.
  Dosen akan meminta mereka menunjukkan persis keadaan saat demo pertama, sementara satu orang ingin
  mencoba tampilan baru menjelang demo." Rancang cara kerja mereka sejak hari pertama.
- **Kriteria tuntas:** (1) `.gitignore` untuk daftar telepon dan hasil ekspor dibuat **sebelum** commit
  pertama. (2) Satu remote bersama; tiap orang clone, pull sebelum mulai, commit kecil, lalu push.
  (3) Keadaan demo pertama ditemukan lewat commit dengan pesan jelas pada `git log` (hash dicatat).
  (4) Tampilan baru dikerjakan di branch terpisah dan di-merge hanya bila siap. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
