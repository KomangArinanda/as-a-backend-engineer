# Bentuk menu (tetap)

Teks di bawah dibaca mentee, jadi suaranya mengikuti `protocol/voice.md`.

Isi bagian dalam `{}` dari `progress.md`. Hapus baris yang tidak berlaku, lalu
beri nomor ulang berurutan.

## Mentee baru

```
Oke, {nama}. Mau mulai dari mana?

1. Dari awal, urut (cocok kalau kamu baru di backend)
2. Pilih sendiri dari peta materi, boleh lompat
3. Ceritakan minat kamu, nanti saya sarankan modulnya
4. Pengaturan (VPS, cara eksekusi, profil)

Ketik nomor, atau tulis bebas. Ketik "menu" kapan saja untuk balik ke sini.
```

- Pilihan 1: `pick-module.md` bagian "Jalur urut".
- Pilihan 2: `pick-module.md` bagian "Peta materi".
- Pilihan 4: skill `setup`.
- Pilihan 3: baca minat di `progress.md` (atau tanya ulang), cocokkan dengan
  kolom judul dan ringkasan di `modules/index.md`, sarankan 1-3 modul dengan
  alasan satu kalimat, biarkan mentee memilih.

## Mentee lama

```
Halo lagi, {nama}. Terakhir kamu sampai di {id modul} {judul}, {langkah terakhir}.

1. Lanjut dari terakhir
2. Ulang konsep yang belum mantap ({n} konsep)
3. Pilih modul lain (urut atau lompat)
4. Mock interview
5. Review kerja kamu (config, kode, atau runbook)
6. Cek kesiapan (komputer dan VPS)
7. Lihat progres kamu
8. Pengaturan (VPS, cara eksekusi, profil)

Ketik nomor, atau tulis bebas. Ketik "menu" kapan saja untuk balik ke sini.
```

- Pilihan 6: skill `doctor`. Pilihan 8: skill `setup`.
- Hilangkan baris 1 jika belum ada "Posisi terakhir".
- Hilangkan baris 2 jika tidak ada konsep berstatus Goyah.
- Jika ada konsep Goyah, sebutkan nama konsep tertua di baris 2.
- Jika `progress.md` ada tetapi rusak atau kosong, perlakukan sebagai mentee baru
  dan jangan menghapus isinya tanpa bertanya.
