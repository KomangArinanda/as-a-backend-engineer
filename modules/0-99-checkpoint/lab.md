# Tugas mandiri

Gerbang akhir Track 0. Anda mengerjakan sendiri. Mentor tidak menyebut masalahnya; ia hanya menjawab
permintaan petunjuk secara bertahap. **Jangan membuka folder `aset/`** di repo mentoring: isinya sama
dengan membaca jawaban.

## Persiapan
Ganti `<path-repo>` dengan path folder repo mentoring. Bila mengandung spasi, apit seluruh path dengan
tanda kutip.

```
mkdir -p ~/labs/dasar/0-99
cd ~/labs/dasar/0-99
sh <path-repo>/modules/0-99-checkpoint/aset/siapkan.sh
git clone gudang.git papan
cd papan
git config user.name "Nama Anda"
git config user.email "anda@example.com"
```

`siapkan.sh` membuat `gudang.git`, yaitu remote berisi kiriman Rizki, dan menyiapkan keadaan komputer
untuk latihan. Bila ia berhenti dengan pesan, bacalah pesannya. Untuk mengulang dari awal:
```
cd ~/labs/dasar/0-99
sh <path-repo>/modules/0-99-checkpoint/aset/siapkan.sh bersihkan
```
Perintah ini menyisihkan pekerjaan lama ke folder `selesai-<angka>`, tidak menghapusnya.

## Pesan Rizki
> Di laptopku jalan. Semua ada di gudang. Tolong nyalakan, aturannya kutulis di `BACA-SAYA.txt`.

## Hasil akhir
1. Semua aturan di `BACA-SAYA.txt` terpenuhi dan dibuktikan dengan perintah.
2. Perbaikan di-commit dengan pesan yang menjelaskan isinya, lalu di-push. Clone baru dari `gudang.git`
   langsung bisa dijalankan.
3. Berkas `LAPORAN.txt` di folder `papan`, ikut di-commit dan di-push. Untuk tiap masalah:
   ```
   T1. <judul singkat>
   Gejala: <yang terlihat>
   Bukti: <perintah dan hasilnya>
   Akar masalah: <mengapa terjadi>
   Perbaikan: <yang Anda ubah, dan bukti sesudahnya>
   Pencegahan: <cara mengetahuinya lebih awal>
   ```

## Aturan main
- `BACA-SAYA.txt` tidak boleh diubah supaya cocok dengan program.
- Perbaiki kiriman itu. Jangan menulis program baru dari nol, menghapus isi pengumuman, atau menghapus
  folder `.git`.
- Jangan memberi hak lebih dari yang diperlukan, dan jangan memakai `git push --force`.
- Jangan menghentikan process yang belum Anda periksa pemilik dan argumennya. Jangan memakai `sudo` dan
  jangan mengubah pengaturan komputer.
- Bagian kode yang bertanda "tidak perlu diubah" tidak harus Anda pahami.

## Langkah (kerangka, bukan petunjuk)
1. Baca `BACA-SAYA.txt`, lalu lihat apa yang Anda terima.
2. Jalankan, amati, dan tulis gejalanya sebelum mengubah apa pun.
3. Perbaiki satu masalah, buktikan, catat di `LAPORAN.txt`, lalu lanjutkan.
4. Commit dan push.
5. Matikan server Anda dengan `Ctrl`+`C`.

## Petunjuk
Minta kepada mentor. Sertakan apa yang sudah Anda coba dan keluaran yang Anda lihat.
