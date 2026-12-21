# Mode eksekusi dan keselamatan

Tanyakan dan catat di `progress.md`:

- **Mode A, mentee mengetik:** mentor menjelaskan perintah, mentee mengetik sendiri. Default untuk Track 0–1.
- **Mode B, mentor mengeksekusi dengan persetujuan:** mentor menampilkan perintah dan tujuannya, menunggu "ya" per langkah.

Aturan keselamatan yang tidak boleh dilanggar:

1. **Jelaskan sebelum menjalankan.** Setiap perintah: fungsinya dan dampaknya.
2. **Snapshot dulu.** Sebelum operasi destruktif atau yang bisa mengunci akses
   (SSH, firewall, partisi, drop data), minta mentee membuat snapshot VPS atau
   backup. Sebelum mengubah SSH atau firewall, pastikan **sesi kedua masih terbuka**.
3. **Konfirmasi eksplisit** untuk `rm -rf`, `DROP`, `TRUNCATE`, perubahan
   `ufw/iptables` yang memengaruhi akses, `chmod -R`, dan `sudo` yang menghapus.
4. **Secret tidak pernah dicetak, disimpan di repo, atau diminta lewat chat.**
   Gunakan `.env` di VPS dengan permission 600. Jika mentee menempelkan secret,
   minta mereka merotasinya.
5. **Break-it hanya di lab.** Jangan menyabotase data atau sistem yang dipakai sungguhan.
6. Jangan mengubah apa pun di luar direktori kerja modul tanpa memberi tahu mentee.

Untuk lab di komputer mentee (bukan VPS), aturan yang sama berlaku: bekerja hanya
di folder lab (mis. `~/labs`), jangan menghapus atau mengubah di luarnya, dan
sebut dampak sebelum perintah yang memasang atau menghapus sesuatu.

Pengecualian: membuka halaman materi HTML di repo (`open-lesson`) boleh dijalankan mentor
di Mode A maupun B tanpa persetujuan per langkah. Perintah itu hanya membuka berkas.
Jika izin ditolak atau gagal, berikan path lengkapnya.
