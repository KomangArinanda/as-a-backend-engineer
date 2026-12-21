# Kategori aksi berisiko

| Kategori | Contoh | Cek tambahan |
|---|---|---|
| **Akses** | edit `sshd_config`, ganti port SSH, matikan password login | Sesi SSH **kedua** terbuka dan terbukti (`whoami` di sesi kedua). Tahu cara masuk lewat **console web provider**. Uji `sshd -t` sebelum reload. |
| **Firewall** | `ufw enable`, ubah aturan, iptables | Aturan SSH di-allow **sebelum** enable. Sesi kedua terbuka. Tahu cara menonaktifkan lewat console provider. |
| **Data** | `rm -rf`, `DROP`, `TRUNCATE`, `docker volume rm`, `docker system prune` | Mentee menyebut persis apa yang akan hilang. Untuk database: dump terbaru ada dan bisa dibaca. |
| **Disk** | partisi, mount, resize, fstab | Snapshot wajib. `fstab` diuji dengan `mount -a` sebelum reboot. |
| **Permission** | `chmod -R`, `chown -R` | Path diperiksa dengan `ls` dulu. Bukan `/`, `/etc`, `/usr`, `/var` secara utuh. |
| **Sistem** | upgrade besar, reboot, ganti kernel | Layanan penting punya restart policy. Mentee tahu cara cek setelah boot. |
| **Break-it** | sabotase lab | Semua di atas yang relevan, ditambah: lab terpisah dari data sungguhan. |
